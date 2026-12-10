package com.isimg.stagematch.dto;

import java.util.List;

/**
 * Résultat du calcul de compatibilité entre un étudiant et une offre.
 *
 * ⭐ BONUS : "record" (Java 16+) = classe de données immuable.
 * Java génère automatiquement le constructeur, les accesseurs,
 * equals(), hashCode() et toString().
 *
 * @param score                 pourcentage de compatibilité (0 à 100)
 * @param competencesCommunes   compétences requises que l'étudiant possède
 * @param competencesManquantes compétences requises que l'étudiant n'a pas encore
 */
public record MatchingResult(
        Long etudiantId,
        String etudiantNom,
        Long offreId,
        String offreTitre,
        int score,
        List<String> competencesCommunes,
        List<String> competencesManquantes
) {
}