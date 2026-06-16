package com.kjm.regassistant.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Déclenche l'ingestion au démarrage (idempotente), sans jamais bloquer le boot. */
@Component
public class StartupIngestionRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupIngestionRunner.class);

    private final IngestionService ingestionService;
    private final boolean enabled;

    public StartupIngestionRunner(IngestionService ingestionService,
                                  @Value("${app.rag.ingest-on-startup:true}") boolean enabled) {
        this.ingestionService = ingestionService;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            log.info("Ingestion au démarrage désactivée (app.rag.ingest-on-startup=false).");
            return;
        }
        try {
            ingestionService.ingestIfEmpty();
        } catch (Exception e) {
            log.warn("Ingestion au démarrage échouée (Ollama/Redis indisponible ?) — l'application démarre quand même.", e);
        }
    }
}
