package com.isimg.stagematch.service;

import com.isimg.stagematch.exception.RessourceIntrouvableException;
import com.isimg.stagematch.model.Offre;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Logique métier des offres de stage (stockage en mémoire).
 *
 * ⭐ BONUS par rapport au TP 4 :
 *  - ConcurrentHashMap + AtomicLong : stockage THREAD-SAFE
 *    (le TP utilisait ArrayList + int, non sûr si plusieurs requêtes arrivent en même temps) ;
 *  - recherche par identifiant en O(1) au lieu de parcourir toute la liste ;
 *  - filtres par ville et par compétence ;
 *  - nettoyage automatique des données (espaces, doublons de compétences).
 */
@Service
public class OffreService {

    private static final Logger log = LoggerFactory.getLogger(OffreService.class);

    private final Map<Long, Offre> offres = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    /** Jeu de données initial, pour que l'API ne soit pas vide au démarrage. */
    public OffreService() {
        creer(new Offre("Développeur Backend Spring Boot", "TechSud Gabès", "Gabès",
                "Développement d'API REST pour une plateforme logistique.",
                List.of("Java", "Spring Boot", "REST", "Git"),
                2, LocalDate.now().plusMonths(2)));

        creer(new Offre("Développeur Mobile Flutter", "Digital Oasis", "Sfax",
                "Création d'une application mobile de réservation.",
                List.of("Flutter", "Dart", "Firebase", "Git"),
                1, LocalDate.now().plusMonths(1)));

        creer(new Offre("Data Analyst Python", "DataMed", "Tunis",
                "Analyse de données de ventes et tableaux de bord.",
                List.of("Python", "Pandas", "SQL", "Power BI"),
                3, LocalDate.now().plusWeeks(6)));
    }

    /**
     * Liste les offres, avec filtres facultatifs.
     * ⭐ BONUS : filtres insensibles à la casse et aux espaces.
     *
     * @param ville      ex : "gabès" (null ou vide = pas de filtre)
     * @param competence ex : " java " (null ou vide = pas de filtre)
     */
    public List<Offre> lister(String ville, String competence) {
        return offres.values().stream()
                .filter(o -> estVide(ville)
                        || o.getVille().equalsIgnoreCase(ville.trim()))
                .filter(o -> estVide(competence)
                        || o.getCompetencesRequises().stream()
                               .map(MatchingService::normaliser)
                               .anyMatch(c -> c.equals(MatchingService.normaliser(competence))))
                .sorted(Comparator.comparing(Offre::getId))
                .toList();
    }

    /** Retourne l'offre ou lève une exception (→ 404). */
    public Offre trouver(Long id) {
        Offre offre = offres.get(id);
        if (offre == null) {
            throw new RessourceIntrouvableException("Offre", id);
        }
        return offre;
    }

    /** Crée une offre : l'identifiant est TOUJOURS attribué par le serveur. */
    public Offre creer(Offre offre) {
        offre.setId(sequence.incrementAndGet());
        nettoyer(offre);
        offres.put(offre.getId(), offre);
        log.info("Offre créée : #{} « {} » ({})", offre.getId(), offre.getTitre(), offre.getEntreprise());
        return offre;
    }

    /** Met à jour une offre existante (l'identifiant ne change jamais). */
    public Offre modifier(Long id, Offre maj) {
        Offre existante = trouver(id);
        existante.setTitre(maj.getTitre());
        existante.setEntreprise(maj.getEntreprise());
        existante.setVille(maj.getVille());
        existante.setDescription(maj.getDescription());
        existante.setCompetencesRequises(maj.getCompetencesRequises());
        existante.setNbPlaces(maj.getNbPlaces());
        existante.setDateLimite(maj.getDateLimite());
        nettoyer(existante);
        log.info("Offre modifiée : #{}", id);
        return existante;
    }

    /**
     * Supprime une offre.
     * ⭐ Corrige le défaut du TP 4 : un DELETE sur un id inexistant → 404 (et non 204).
     */
    public void supprimer(Long id) {
        if (offres.remove(id) == null) {
            throw new RessourceIntrouvableException("Offre", id);
        }
        log.info("Offre supprimée : #{}", id);
    }

    // ---------- Outils internes ----------

    /** Supprime les espaces inutiles et les compétences en double ("Java", " java " → "Java"). */
    private void nettoyer(Offre offre) {
        offre.setTitre(propre(offre.getTitre()));
        offre.setEntreprise(propre(offre.getEntreprise()));
        offre.setVille(propre(offre.getVille()));
        offre.setDescription(propre(offre.getDescription()));

        Map<String, String> uniques = new LinkedHashMap<>();
        for (String c : offre.getCompetencesRequises()) {
            uniques.putIfAbsent(MatchingService.normaliser(c), propre(c).replaceAll("\\s+", " "));
        }
        offre.setCompetencesRequises(new ArrayList<>(uniques.values()));
    }

    private static String propre(String s) {
        return s == null ? null : s.trim();
    }

    private static boolean estVide(String s) {
        return s == null || s.isBlank();
    }
}