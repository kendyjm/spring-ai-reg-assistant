package com.kjm.regassistant.rag;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/** DTOs de l'API RAG (incrément G2a). */
public final class RagDtos {

    /** Borne haute de la question : garde-fou anti-abus. */
    public static final int MAX_QUESTION_LENGTH = 4_000;

    private RagDtos() {
    }

    /** Question RAG : obligatoire, non vide (-> 400) et bornée (-> 400). */
    public record AskRequest(@NotBlank @Size(max = MAX_QUESTION_LENGTH) String question) {
    }

    /** Réponse RAG : texte ancré + sources citées. */
    public record AskResponse(String answer, List<Source> sources) {
    }

    /** Source citée : nom de fichier d'origine + extrait. */
    public record Source(String source, String snippet) {
    }
}
