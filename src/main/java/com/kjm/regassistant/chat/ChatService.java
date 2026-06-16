package com.kjm.regassistant.chat;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * Couche d'accès au LLM, volontairement isolée.
 *
 * <p>En G2, le swap de provider (Ollama &harr; Azure OpenAI) se fera ici via
 * configuration, sans toucher au {@link ChatController}.
 */
@Service
public class ChatService {

    private final ChatClient chatClient;

    public ChatService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public String reply(String message) {
        String content = chatClient.prompt()
                .user(message)
                .call()
                .content();
        if (content == null || content.isBlank()) {
            throw new IllegalStateException("réponse vide du modèle");
        }
        return content;
    }
}
