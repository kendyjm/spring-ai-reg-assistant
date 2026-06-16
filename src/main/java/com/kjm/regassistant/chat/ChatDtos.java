package com.kjm.regassistant.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** DTOs de l'API de chat (incrément G1). */
public final class ChatDtos {

    /** Borne haute du message : garde-fou anti-abus (prompt géant). */
    public static final int MAX_MESSAGE_LENGTH = 8_000;

    private ChatDtos() {
    }

    /** Requête de chat. Message obligatoire, non vide (-> 400) et borné en taille (-> 400). */
    public record ChatRequest(@NotBlank @Size(max = MAX_MESSAGE_LENGTH) String message) {
    }

    /** Réponse de chat. */
    public record ChatResponse(String reply) {
    }
}
