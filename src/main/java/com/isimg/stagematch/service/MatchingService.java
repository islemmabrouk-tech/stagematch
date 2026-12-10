package com.isimg.stagematch.service;

import com.isimg.stagematch.dto.MatchingResult;
import com.isimg.stagematch.model.Etudiant;
import com.isimg.stagematch.model.Offre;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * ⭐ Cœur de StageMatch : algorithme de compatibilité étudiant ↔ offre.
 *
 *   score = (compétences communes / compétences requises) × 100
 *
 * Exemple : l'offre demande [Java, Spring Boot, REST, Git]
 *           l'étudiant possède [Java, Python, Spring Boot, Git]
 *           → 3 communes sur 4 → score = 75 %, manquante = [REST]
 *
 * Principe de responsabilité unique : cette classe ne fait QUE le calcul,
 * elle ne stocke rien. Elle est donc facile à tester seule (voir MatchingServiceTest).
 */
@Service
public class MatchingService {

    private static final Logger log = LoggerFactory.getLogger(MatchingService.class);

    /**
     * Calcule la compatibilité entre un étudiant et une offre.
     */
    public MatchingResult calculer(Etudiant etudiant, Offre offre) {

        // 1) Compétences requises, normalisées et SANS doublons.
        //    LinkedHashMap : clé = forme normalisée ("spring boot"),
        //                    valeur = libellé d'origine ("Spring Boot") pour l'affichage.
        Map<String, String> requises = new LinkedHashMap<>();
        for (String c : offre.getCompetencesRequises()) {
            requises.putIfAbsent(normaliser(c), c.trim());
        }

        // 2) Compétences de l'étudiant, normalisées (Set = recherche rapide).
        Set<String> possedees = etudiant.getCompetences().stream()
                .map(MatchingService::normaliser)
                .collect(Collectors.toSet());

        // 3) Séparer les compétences communes et manquantes.
        List<String> communes = new ArrayList<>();
        List<String> manquantes = new ArrayList<>();
        requises.forEach((cle, libelle) -> {
            if (possedees.contains(cle)) {
                communes.add(libelle);
            } else {
                manquantes.add(libelle);
            }
        });

        // 4) Score en pourcentage, arrondi (ex : 2/3 = 66.67 → 67).
        int score = requises.isEmpty() ? 0
                : (int) Math.round(communes.size() * 100.0 / requises.size());

        log.debug("Matching {} ↔ {} : {} % (manquantes : {})",
                etudiant.getNom(), offre.getTitre(), score, manquantes);

        return new MatchingResult(
                etudiant.getId(), etudiant.getNom(),
                offre.getId(), offre.getTitre(),
                score, communes, manquantes);
    }

    /**
     * ⭐ BONUS : normalisation pour une comparaison robuste.
     * " JAVA ", "java" et "Java" sont considérés comme identiques ;
     * "Spring   Boot" (espaces multiples) = "spring boot".
     */
    static String normaliser(String competence) {
        return competence == null ? ""
                : competence.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}