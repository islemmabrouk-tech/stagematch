package com.isimg.stagematch.service;

import com.isimg.stagematch.dto.MatchingResult;
import com.isimg.stagematch.exception.ConflitException;
import com.isimg.stagematch.exception.RessourceIntrouvableException;
import com.isimg.stagematch.model.Candidature;
import com.isimg.stagematch.model.Etudiant;
import com.isimg.stagematch.model.Offre;
import com.isimg.stagematch.model.StatutCandidature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Logique métier des candidatures : c'est ici que se trouvent
 * les règles qui relient les étudiants, les offres et le matching.
 *
 * Règles métier (→ 409 Conflict) :
 *  - E-409-DOUBLON        : un étudiant ne postule qu'une seule fois à une offre ;
 *  - E-409-OFFRE-EXPIREE  : impossible de postuler après la date limite ;
 *  - E-409-OFFRE-COMPLETE : impossible de postuler / d'accepter si toutes les places sont prises ;
 *  - E-409-TRANSITION     : une décision (ACCEPTEE / REFUSEE) est définitive ;
 *  - E-409-PLACES         : nbPlaces d'une offre ne peut pas descendre sous le nombre d'acceptés.
 *
 * ⭐ Injection de dépendances par constructeur (bonne pratique Spring, comme dans le TP 4).
 */
@Service
public class CandidatureService {

    private static final Logger log = LoggerFactory.getLogger(CandidatureService.class);

    private final OffreService offreService;
    private final EtudiantService etudiantService;
    private final MatchingService matchingService;

    private final Map<Long, Candidature> candidatures = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    public CandidatureService(OffreService offreService,
                              EtudiantService etudiantService,
                              MatchingService matchingService) {
        this.offreService = offreService;
        this.etudiantService = etudiantService;
        this.matchingService = matchingService;
    }

    // ==================== Consultation ====================

    /** Liste les candidatures, avec filtres facultatifs (null = pas de filtre). */
    public List<Candidature> lister(Long offreId, Long etudiantId, StatutCandidature statut) {
        return candidatures.values().stream()
                .filter(c -> offreId == null || c.getOffreId().equals(offreId))
                .filter(c -> etudiantId == null || c.getEtudiantId().equals(etudiantId))
                .filter(c -> statut == null || c.getStatut() == statut)
                .sorted(Comparator.comparing(Candidature::getId))
                .toList();
    }

    public Candidature trouver(Long id) {
        Candidature c = candidatures.get(id);
        if (c == null) {
            throw new RessourceIntrouvableException("Candidature", id);
        }
        return c;
    }

    // ==================== Postuler ====================

    /**
     * Un étudiant postule à une offre.
     * Le score de compatibilité est calculé AUTOMATIQUEMENT par l'algorithme de matching.
     */
    public synchronized Candidature postuler(Candidature demande) {
        Etudiant etudiant = etudiantService.trouver(demande.getEtudiantId()); // 404 si inexistant
        Offre offre = offreService.trouver(demande.getOffreId());             // 404 si inexistante

        boolean dejaPostule = candidatures.values().stream()
                .anyMatch(c -> c.getEtudiantId().equals(etudiant.getId())
                            && c.getOffreId().equals(offre.getId()));
        if (dejaPostule) {
            throw new ConflitException("E-409-DOUBLON",
                    etudiant.getNom() + " a déjà postulé à l'offre « " + offre.getTitre() + " »");
        }

        if (offre.getDateLimite().isBefore(LocalDate.now())) {
            throw new ConflitException("E-409-OFFRE-EXPIREE",
                    "La date limite de l'offre « " + offre.getTitre() + " » est dépassée ("
                            + offre.getDateLimite() + ")");
        }

        verifierPlaceDisponible(offre);

        int score = matchingService.calculer(etudiant, offre).score();

        Candidature c = new Candidature(etudiant.getId(), offre.getId(),
                demande.getMotivation() == null ? null : demande.getMotivation().trim());
        c.setId(sequence.incrementAndGet());
        c.setScore(score);
        c.setStatut(StatutCandidature.EN_ATTENTE);
        c.setDateCandidature(LocalDate.now());
        candidatures.put(c.getId(), c);

        log.info("Candidature #{} : {} → « {} » (score {} %)",
                c.getId(), etudiant.getNom(), offre.getTitre(), score);
        return c;
    }

    // ==================== Décision de l'entreprise ====================

    /** Accepte ou refuse une candidature (machine à états définie dans StatutCandidature). */
    public synchronized Candidature changerStatut(Long id, StatutCandidature nouveau) {
        Candidature c = trouver(id);

        if (!c.getStatut().peutPasserA(nouveau)) {
            throw new ConflitException("E-409-TRANSITION",
                    "Transition interdite : " + c.getStatut() + " → " + nouveau
                            + ". Seule une candidature EN_ATTENTE peut être ACCEPTEE ou REFUSEE.");
        }

        if (nouveau == StatutCandidature.ACCEPTEE) {
            verifierPlaceDisponible(offreService.trouver(c.getOffreId()));
        }

        c.setStatut(nouveau);
        log.info("Candidature #{} : {}", id, nouveau);
        return c;
    }

    // ==================== Matching ====================

    /** ⭐ Classement de TOUS les étudiants pour une offre (meilleur score en premier). */
    public List<MatchingResult> matchingPourOffre(Long offreId) {
        Offre offre = offreService.trouver(offreId);
        return etudiantService.lister().stream()
                .map(e -> matchingService.calculer(e, offre))
                .sorted(Comparator.comparingInt(MatchingResult::score).reversed()
                        .thenComparing(MatchingResult::etudiantNom))
                .toList();
    }

    /** ⭐ Recommandations : offres encore ouvertes, classées pour un étudiant. */
    public List<MatchingResult> recommandationsPourEtudiant(Long etudiantId) {
        Etudiant etudiant = etudiantService.trouver(etudiantId);
        return offreService.lister(null, null).stream()
                .filter(o -> !o.getDateLimite().isBefore(LocalDate.now()))
                .map(o -> matchingService.calculer(etudiant, o))
                .sorted(Comparator.comparingInt(MatchingResult::score).reversed()
                        .thenComparing(MatchingResult::offreTitre))
                .toList();
    }

    // ==================== Cohérence avec les offres ====================

    /** Nombre de candidatures acceptées pour une offre. */
    public long nbAcceptees(Long offreId) {
        return candidatures.values().stream()
                .filter(c -> c.getOffreId().equals(offreId)
                          && c.getStatut() == StatutCandidature.ACCEPTEE)
                .count();
    }

    /** Avant de modifier une offre : nbPlaces ne peut pas descendre sous le nombre d'acceptés. */
    public void verifierNbPlaces(Long offreId, int nouveauNbPlaces) {
        long acceptees = nbAcceptees(offreId);
        if (nouveauNbPlaces < acceptees) {
            throw new ConflitException("E-409-PLACES",
                    "Impossible de réduire à " + nouveauNbPlaces + " place(s) : "
                            + acceptees + " candidat(s) déjà accepté(s)");
        }
    }

    /** Suppression en cascade : quand une offre est supprimée, ses candidatures aussi. */
    public int supprimerCandidaturesDeLOffre(Long offreId) {
        List<Long> ids = candidatures.values().stream()
                .filter(c -> c.getOffreId().equals(offreId))
                .map(Candidature::getId)
                .toList();
        ids.forEach(candidatures::remove);
        if (!ids.isEmpty()) {
            log.info("{} candidature(s) supprimée(s) avec l'offre #{}", ids.size(), offreId);
        }
        return ids.size();
    }

    /** Suppression en cascade : quand un étudiant est supprimé, ses candidatures aussi. */
    public int supprimerCandidaturesDeLEtudiant(Long etudiantId) {
        List<Long> ids = candidatures.values().stream()
                .filter(c -> c.getEtudiantId().equals(etudiantId))
                .map(Candidature::getId)
                .toList();
        ids.forEach(candidatures::remove);
        if (!ids.isEmpty()) {
            log.info("{} candidature(s) supprimée(s) avec l'étudiant #{}", ids.size(), etudiantId);
        }
        return ids.size();
    }

    // ---------- Outils internes ----------

    private void verifierPlaceDisponible(Offre offre) {
        if (nbAcceptees(offre.getId()) >= offre.getNbPlaces()) {
            throw new ConflitException("E-409-OFFRE-COMPLETE",
                    "L'offre « " + offre.getTitre() + " » est complète ("
                            + offre.getNbPlaces() + " place(s) déjà attribuée(s))");
        }
    }
}
