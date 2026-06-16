package com.kjm.regassistant.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/** Ingestion du corpus réglementaire dans le vector store. Idempotent. */
@Service
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);
    // classpath*:/**  -> robuste y compris en fat-jar (vs classpath:/corpus/*).
    private static final String CORPUS_LOCATION = "classpath*:/corpus/**";

    private final VectorStore vectorStore;
    private final TokenTextSplitter splitter = new TokenTextSplitter();

    public IngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    /** Ingère le corpus uniquement si l'index est vide (évite les doublons au redémarrage). */
    public void ingestIfEmpty() {
        if (hasDocuments()) {
            log.info("Corpus déjà indexé, ingestion ignorée.");
            return;
        }
        List<Document> chunks = loadAndSplitCorpus();
        if (chunks.isEmpty()) {
            log.warn("Aucun document exploitable trouvé dans {}", CORPUS_LOCATION);
            return;
        }
        vectorStore.add(chunks);
        log.info("Corpus ingéré : {} chunks indexés.", chunks.size());
    }

    private boolean hasDocuments() {
        return !vectorStore.similaritySearch(
                SearchRequest.builder().query("réglementation").topK(1).build()).isEmpty();
    }

    private List<Document> loadAndSplitCorpus() {
        List<Document> chunks = new ArrayList<>();
        try {
            Resource[] resources = new PathMatchingResourcePatternResolver().getResources(CORPUS_LOCATION);
            for (Resource resource : resources) {
                String name = resource.getFilename();
                // Ne traiter que des fichiers texte lisibles (ignore dossiers / binaires).
                if (!resource.isReadable() || name == null
                        || !(name.endsWith(".md") || name.endsWith(".txt"))) {
                    continue;
                }
                TextReader reader = new TextReader(resource);
                reader.getCustomMetadata().put("source", name);
                chunks.addAll(splitter.apply(reader.read()));
            }
        } catch (Exception e) {
            throw new IllegalStateException("Échec du chargement du corpus", e);
        }
        return chunks;
    }
}
