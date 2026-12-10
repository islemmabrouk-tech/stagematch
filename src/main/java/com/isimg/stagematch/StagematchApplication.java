package com.isimg.stagematch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;


@SpringBootApplication
public class StagematchApplication {

    private static final Logger log = LoggerFactory.getLogger(StagematchApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(StagematchApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void afficherUrlsAuDemarrage() {
        log.info("==================================================");
        log.info("  StageMatch est démarré avec succès !");
        log.info("  API Offres : http://localhost:8080/api/offres");
        log.info("==================================================");
    }
}