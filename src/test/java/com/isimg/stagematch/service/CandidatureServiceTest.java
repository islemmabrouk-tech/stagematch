package com.isimg.stagematch.service;

import com.isimg.stagematch.dto.MatchingResult;
import com.isimg.stagematch.exception.ConflitException;
import com.isimg.stagematch.exception.MetierException;
import com.isimg.stagematch.exception.RessourceIntrouvableException;
import com.isimg.stagematch.model.Candidature;
import com.isimg.stagematch.model.Offre;
import com.isimg.stagematch.model.StatutCandidature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ⭐ Tests de toutes les règles métier des candidatures.
 * Données initiales : étudiants 1 = Islem, 2 = Amira, 3 = Youssef ;
 *                     offres 1 = Backend (2 places), 2 = Flutter (1 place), 3 = Data.
 */
class CandidatureServiceTest {

    private final OffreService offres = new OffreService();
    private final EtudiantService etudiants = new EtudiantService();
    private final CandidatureService service =
            new CandidatureService(offres, etudiants, new MatchingService());

    private Candidature postuler(long etudiantId, long offreId) {
        return service.postuler(new Candidature(etudiantId, offreId, "  Très motivé  "));
    }

    private void verifierCode(String codeAttendu, Executable action) {
        MetierException e = assertThrows(MetierException.class, action);
        assertEquals(codeAttendu, e.getCode());
    }

    @Test
    @DisplayName("Postuler : score calculé (75 %), statut EN_ATTENTE, date du jour")
    void postulerCalculeLeScore() {
        Candidature c = postuler(1, 1);
        assertEquals(1L, c.getId());
        assertEquals(75, c.getScore());
        assertEquals(StatutCandidature.EN_ATTENTE, c.getStatut());
        assertEquals(LocalDate.now(), c.getDateCandidature());
        assertEquals("Très motivé", c.getMotivation());
    }

    @Test
    @DisplayName("Postuler deux fois à la même offre → E-409-DOUBLON")
    void doublon() {
        postuler(1, 1);
        verifierCode("E-409-DOUBLON", () -> postuler(1, 1));
    }

    @Test
    @DisplayName("Étudiant ou offre inexistants → 404")
    void ressourcesInexistantes() {
        assertThrows(RessourceIntrouvableException.class, () -> postuler(99, 1));
        assertThrows(RessourceIntrouvableException.class, () -> postuler(1, 99));
    }

    @Test
    @DisplayName("Offre expirée → E-409-OFFRE-EXPIREE")
    void offreExpiree() {
        Offre expiree = offres.creer(new Offre("Stage ancien", "X", "Gabès", null,
                List.of("Java"), 1, LocalDate.now().minusDays(1)));
        verifierCode("E-409-OFFRE-EXPIREE", () -> postuler(1, expiree.getId()));
    }

    @Test
    @DisplayName("Offre complète (1 place déjà prise) → E-409-OFFRE-COMPLETE")
    void offreComplete() {
        Candidature islem = postuler(1, 2);
        service.changerStatut(islem.getId(), StatutCandidature.ACCEPTEE);
        verifierCode("E-409-OFFRE-COMPLETE", () -> postuler(3, 2));
    }

    @Test
    @DisplayName("Accepter alors que les places sont prises → E-409-OFFRE-COMPLETE")
    void accepterSansPlace() {
        Candidature islem = postuler(1, 2);
        Candidature youssef = postuler(3, 2);
        service.changerStatut(islem.getId(), StatutCandidature.ACCEPTEE);
        verifierCode("E-409-OFFRE-COMPLETE",
                () -> service.changerStatut(youssef.getId(), StatutCandidature.ACCEPTEE));
    }

    @Test
    @DisplayName("Décision définitive : ACCEPTEE → REFUSEE interdit (E-409-TRANSITION)")
    void transitionInterdite() {
        Candidature c = postuler(1, 1);
        service.changerStatut(c.getId(), StatutCandidature.ACCEPTEE);
        verifierCode("E-409-TRANSITION",
                () -> service.changerStatut(c.getId(), StatutCandidature.REFUSEE));
    }

    @Test
    @DisplayName("Matching de l'offre Backend : Islem en premier avec 75 %")
    void matchingClasse() {
        List<MatchingResult> resultats = service.matchingPourOffre(1L);
        assertEquals(3, resultats.size());
        assertEquals("Islem Mabrouk", resultats.get(0).etudiantNom());
        assertEquals(75, resultats.get(0).score());
    }

    @Test
    @DisplayName("Recommandations pour Youssef : l'offre Flutter en premier")
    void recommandations() {
        List<MatchingResult> reco = service.recommandationsPourEtudiant(3L);
        assertEquals("Développeur Mobile Flutter", reco.get(0).offreTitre());
        assertEquals(75, reco.get(0).score());
    }

    @Test
    @DisplayName("Réduire nbPlaces sous le nombre d'acceptés → E-409-PLACES")
    void reductionDesPlaces() {
        service.changerStatut(postuler(1, 1).getId(), StatutCandidature.ACCEPTEE);
        service.changerStatut(postuler(3, 1).getId(), StatutCandidature.ACCEPTEE);
        verifierCode("E-409-PLACES", () -> service.verifierNbPlaces(1L, 1));
    }

    @Test
    @DisplayName("Suppression en cascade des candidatures d'une offre")
    void cascade() {
        postuler(1, 1);
        postuler(2, 1);
        assertEquals(2, service.supprimerCandidaturesDeLOffre(1L));
        assertTrue(service.lister(1L, null, null).isEmpty());
    }
}
