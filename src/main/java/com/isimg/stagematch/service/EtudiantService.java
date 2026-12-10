package com.isimg.stagematch.service;

import com.isimg.stagematch.exception.ConflitException;
import com.isimg.stagematch.exception.RessourceIntrouvableException;
import com.isimg.stagematch.model.Etudiant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Logique métier des étudiants (stockage en mémoire, thread-safe).
 *
 * ⭐ Règle métier : l'email est UNIQUE (insensible à la casse).
 *    "Islem@ISIMG.tn" et "islem@isimg.tn" sont considérés comme le même email → 409.
 */
@Service
public class EtudiantService {

    private static final Logger log = LoggerFactory.getLogger(EtudiantService.class);

    private final Map<Long, Etudiant> etudiants = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    /** Jeu de données initial. */
    public EtudiantService() {
        creer(new Etudiant("Islem Mabrouk", "islem.mabrouk@isimg.tn", "LSIM",
                List.of("Java", "Python", "Spring Boot", "Git", "Flutter")));
        creer(new Etudiant("Amira Ben Salah", "amira.bensalah@isimg.tn", "LSIM",
                List.of("Python", "Pandas", "SQL", "Power BI", "Git")));
        creer(new Etudiant("Youssef Trabelsi", "youssef.trabelsi@isimg.tn", "LSI",
                List.of("Flutter", "Dart", "Firebase", "Java")));
    }

    public List<Etudiant> lister() {
        return etudiants.values().stream()
                .sorted(Comparator.comparing(Etudiant::getId))
                .toList();
    }

    /** Retourne l'étudiant ou lève une exception (→ 404). */
    public Etudiant trouver(Long id) {
        Etudiant etudiant = etudiants.get(id);
        if (etudiant == null) {
            throw new RessourceIntrouvableException("Etudiant", id);
        }
        return etudiant;
    }

    /**
     * Crée un étudiant.
     * ⭐ "synchronized" : la vérification de l'email et l'ajout se font en une seule étape,
     * pour que deux requêtes simultanées avec le même email ne passent pas toutes les deux.
     */
    public synchronized Etudiant creer(Etudiant etudiant) {
        nettoyer(etudiant);
        verifierEmailLibre(etudiant.getEmail(), null);
        etudiant.setId(sequence.incrementAndGet());
        etudiants.put(etudiant.getId(), etudiant);
        log.info("Étudiant créé : #{} {} <{}>", etudiant.getId(), etudiant.getNom(), etudiant.getEmail());
        return etudiant;
    }

    /** Met à jour un étudiant ; il peut garder son propre email. */
    public synchronized Etudiant modifier(Long id, Etudiant maj) {
        Etudiant existant = trouver(id);
        nettoyer(maj);
        verifierEmailLibre(maj.getEmail(), id);
        existant.setNom(maj.getNom());
        existant.setEmail(maj.getEmail());
        existant.setSpecialite(maj.getSpecialite());
        existant.setCompetences(maj.getCompetences());
        log.info("Étudiant modifié : #{}", id);
        return existant;
    }

    public void supprimer(Long id) {
        if (etudiants.remove(id) == null) {
            throw new RessourceIntrouvableException("Etudiant", id);
        }
        log.info("Étudiant supprimé : #{}", id);
    }

    // ---------- Règles et outils internes ----------

    /**
     * Lève une ConflitException (→ 409) si l'email appartient déjà à un AUTRE étudiant.
     * @param idExclu l'étudiant en cours de modification (null lors d'une création)
     */
    private void verifierEmailLibre(String email, Long idExclu) {
        boolean dejaPris = etudiants.values().stream()
                .anyMatch(e -> e.getEmail().equals(email) && !e.getId().equals(idExclu));
        if (dejaPris) {
            throw new ConflitException("E-409-EMAIL",
                    "L'email " + email + " est déjà utilisé par un autre étudiant");
        }
    }

    /** Espaces supprimés, email en minuscules, compétences sans doublons. */
    private void nettoyer(Etudiant e) {
        if (e.getNom() != null) e.setNom(e.getNom().trim());
        if (e.getEmail() != null) e.setEmail(e.getEmail().trim().toLowerCase(Locale.ROOT));
        if (e.getSpecialite() != null) e.setSpecialite(e.getSpecialite().trim());

        Map<String, String> uniques = new LinkedHashMap<>();
        for (String c : e.getCompetences()) {
            uniques.putIfAbsent(MatchingService.normaliser(c), c.trim().replaceAll("\\s+", " "));
        }
        e.setCompetences(new ArrayList<>(uniques.values()));
    }
}
