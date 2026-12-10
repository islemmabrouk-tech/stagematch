package com.isimg.stagematch.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Personnalisation de la documentation OpenAPI (titre, version, description, serveur).
 * Visible sur http://localhost:8080/swagger-ui.html
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI stageMatchApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("StageMatch API")
                        .version("1.0")
                        .description("""
                                Service Web RESTful de mise en relation entre étudiants et offres de stage.

                                **Fonctionnalités principales**
                                - CRUD complet des offres de stage (ressource principale)
                                - Gestion des étudiants et de leurs compétences
                                - Candidatures avec **score de compatibilité calculé automatiquement**
                                - Matching : classement des étudiants pour une offre, recommandations d'offres pour un étudiant

                                **Format des erreurs** : toutes les erreurs renvoient un objet `ErrorMessage`
                                (`status`, `code`, `detail`, `path`, `timestamp`, et `fieldErrors` pour la validation).

                                Projet du module SOA et Services Web — LSIM3, ISIM Gabès.
                                """)
                        .contact(new Contact().name("Islem Mabrouk").email("islem.mabrouk@isimg.tn")))
                .servers(List.of(new Server().url("http://localhost:8080").description("Serveur local")))
                .tags(List.of(
                        new Tag().name("Offres").description("Offres de stage publiées par les entreprises (CRUD complet)"),
                        new Tag().name("Étudiants").description("Étudiants inscrits et leurs compétences"),
                        new Tag().name("Candidatures").description("Candidatures, décisions et règles métier")));
    }
}
