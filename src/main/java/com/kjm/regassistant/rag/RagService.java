package com.kjm.regassistant.rag;

import com.kjm.regassistant.rag.RagDtos.AskResponse;
import com.kjm.regassistant.rag.RagDtos.Source;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * RAG : récupération explicite dans le {@link VectorStore} (pour retourner les sources),
 * puis réponse ancrée sur le contexte via le {@link ChatClient}.
 */
@Service
public class RagService {

    private static final int TOP_K = 4;
    private static final String SYSTEM = """
            Tu es un assistant réglementaire. Réponds UNIQUEMENT à partir du contexte fourni.
            Cite les sources utilisées. Si l'information n'est pas présente dans le contexte,
            dis-le explicitement, sans inventer.""";
    private static final String NO_CONTEXT_ANSWER =
            "Aucun passage pertinent n'a été trouvé dans le corpus pour répondre à cette question.";

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    public RagService(ChatClient.Builder chatClientBuilder, VectorStore vectorStore) {
        this.chatClient = chatClientBuilder.build();
        this.vectorStore = vectorStore;
    }

    public AskResponse ask(String question) {
        List<Document> docs = vectorStore.similaritySearch(
                SearchRequest.builder().query(question).topK(TOP_K).build());

        // Court-circuit : aucun passage pertinent -> réponse déterministe, pas d'appel LLM.
        if (docs.isEmpty()) {
            return new AskResponse(NO_CONTEXT_ANSWER, List.of());
        }

        String context = docs.stream()
                .map(RagService::textOf)
                .collect(Collectors.joining("\n\n---\n\n"));

        // Contexte (non fiable) concaténé en clair : jamais passé au moteur de template
        // (le texte réglementaire peut contenir des accolades { } qui casseraient le rendu).
        String userMessage = "Contexte :\n" + context + "\n\nQuestion : " + question;

        String answer = chatClient.prompt()
                .system(SYSTEM)
                .user(userMessage)
                .call()
                .content();

        if (answer == null || answer.isBlank()) {
            throw new IllegalStateException("réponse vide du modèle");
        }

        return new AskResponse(answer, citedSources(docs));
    }

    /** Une citation par fichier source (déduplication par nom de fichier). */
    private static List<Source> citedSources(List<Document> docs) {
        Map<String, String> bySource = new LinkedHashMap<>();
        for (Document d : docs) {
            String src = String.valueOf(d.getMetadata().getOrDefault("source", "inconnu"));
            bySource.putIfAbsent(src, snippet(textOf(d)));
        }
        return bySource.entrySet().stream()
                .map(e -> new Source(e.getKey(), e.getValue()))
                .toList();
    }

    private static String textOf(Document d) {
        String t = d.getText();
        return t == null ? "" : t;
    }

    private static String snippet(String text) {
        String compact = text.strip().replaceAll("\\s+", " ");
        return compact.length() <= 160 ? compact : compact.substring(0, 160) + "…";
    }
}
