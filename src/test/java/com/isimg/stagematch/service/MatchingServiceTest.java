package com.isimg.stagematch.service;

import com.isimg.stagematch.dto.MatchingResult;
import com.isimg.stagematch.model.Etudiant;
import com.isimg.stagematch.model.Offre;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * ⭐ BONUS : tests unitaires automatiques de l'algorithme de matching.
 * Ils prouvent que le calcul est correct, sans lancer le serveur.
 */
class MatchingServiceTest {

    private final MatchingService service = new MatchingService();

    private Offre offre(String... competences) {
        return new Offre("Développeur Backend", "TechSud", "Gabès", "Stage PFE",
                List.of(competences), 2, LocalDate.now().plusDays(30));
    }

    private Etudiant etudiant(String... competences) {
        return new Etudiant("Islem", "islem@isimg.tn", "LSIM", List.of(competences));
    }

    @Test
    @DisplayName("3 compétences sur 4 → 75 %, REST manquante")
    void scorePartiel() {
        MatchingResult r = service.calculer(
                etudiant("Java", "Python", "Spring Boot", "Git"),
                offre("Java", "Spring Boot", "REST", "Git"));

        assertEquals(75, r.score());
        assertEquals(List.of("Java", "Spring Boot", "Git"), r.competencesCommunes());
        assertEquals(List.of("REST"), r.competencesManquantes());
    }

    @Test
    @DisplayName("Majuscules et espaces ignorés : ' JAVA ' = 'java'")
    void comparaisonInsensibleALaCasse() {
        MatchingResult r = service.calculer(
                etudiant(" JAVA ", "spring   boot"),
                offre("Java", "Spring Boot"));

        assertEquals(100, r.score());
    }

    @Test
    @DisplayName("Aucune compétence commune → 0 %")
    void aucuneCorrespondance() {
        MatchingResult r = service.calculer(
                etudiant("Photoshop", "Excel"),
                offre("Java", "Spring Boot"));

        assertEquals(0, r.score());
        assertEquals(2, r.competencesManquantes().size());
    }

    @Test
    @DisplayName("Doublons dans l'offre comptés une seule fois")
    void doublonsDansLOffre() {
        MatchingResult r = service.calculer(
                etudiant("Java"),
                offre("Java", "java", "Git"));

        // Requises uniques = [Java, Git] → 1 sur 2 = 50 %
        assertEquals(50, r.score());
    }

    @Test
    @DisplayName("Arrondi correct : 2 sur 3 → 67 %")
    void arrondi() {
        MatchingResult r = service.calculer(
                etudiant("Java", "Git"),
                offre("Java", "Git", "Docker"));

        assertEquals(67, r.score());
    }
}