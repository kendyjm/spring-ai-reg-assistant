package com.kjm.regassistant.rag;

import com.kjm.regassistant.rag.RagDtos.AskResponse;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RagServiceTest {

    @Test
    void emptyRetrieval_shortCircuits_withoutCallingLlm() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient chatClient = mock(ChatClient.class);
        when(builder.build()).thenReturn(chatClient);
        VectorStore vectorStore = mock(VectorStore.class);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        RagService service = new RagService(builder, vectorStore);
        AskResponse response = service.ask("question totalement hors corpus");

        assertThat(response.sources()).isEmpty();
        assertThat(response.answer()).contains("Aucun passage");
        verifyNoInteractions(chatClient);
    }
}
