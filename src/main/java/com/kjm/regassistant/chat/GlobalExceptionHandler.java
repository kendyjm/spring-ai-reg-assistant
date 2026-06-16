package com.kjm.regassistant.chat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

import redis.clients.jedis.exceptions.JedisException;

/**
 * Gestion centralisée des erreurs, avec un corps de réponse uniforme {@link ErrorResponse}.
 * Les messages renvoyés au client sont volontairement génériques (pas de fuite d'URL/host interne) ;
 * le détail est journalisé côté serveur.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    public record ErrorResponse(String error) {
    }

    /** Validation échouée (message vide / trop long) ou JSON malformé -> 400. */
    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleBadRequest(Exception ex) {
        log.debug("Requête invalide : {}", ex.getMessage());
        return new ErrorResponse("Requête invalide : le champ requis est obligatoire, non vide et de taille raisonnable.");
    }

    /** Ollama injoignable (connexion refusée / DNS / hôte éteint) -> 503. */
    @ExceptionHandler(ResourceAccessException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ErrorResponse handleLlmUnreachable(ResourceAccessException ex) {
        log.warn("LLM (Ollama) injoignable", ex);
        return new ErrorResponse("Service LLM momentanément indisponible.");
    }

    /** Base vectorielle (Redis) injoignable -> 503. */
    @ExceptionHandler(JedisException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ErrorResponse handleVectorStoreUnavailable(JedisException ex) {
        log.warn("Base vectorielle (Redis) injoignable", ex);
        return new ErrorResponse("Base de connaissances momentanément indisponible.");
    }

    /** Ollama joignable mais renvoie une 5xx (modèle en chargement, OOM...) -> 503. */
    @ExceptionHandler(TransientAiException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ErrorResponse handleLlmTransient(TransientAiException ex) {
        log.warn("Erreur transitoire du LLM", ex);
        return new ErrorResponse("Service LLM momentanément indisponible.");
    }

    /** Ollama renvoie une 4xx (modèle non « pull », requête refusée...) -> 502. */
    @ExceptionHandler(NonTransientAiException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public ErrorResponse handleLlmNonTransient(NonTransientAiException ex) {
        log.error("Erreur LLM non transitoire (modèle absent ?)", ex);
        return new ErrorResponse("Le modèle LLM est indisponible ou mal configuré (le modèle est-il bien « pull » ?).");
    }

    /** Réponse vide/inexploitable du modèle -> 502. */
    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public ErrorResponse handleEmptyReply(IllegalStateException ex) {
        log.warn("Réponse LLM inexploitable : {}", ex.getMessage());
        return new ErrorResponse("Réponse vide du modèle LLM.");
    }
}
