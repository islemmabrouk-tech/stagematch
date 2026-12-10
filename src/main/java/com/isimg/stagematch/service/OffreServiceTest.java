package com.isimg.stagematch.service;

import com.isimg.stagematch.exception.RessourceIntrouvableException;
import com.isimg.stagematch.model.Offre;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** ⭐ Tests unitaires de la logique métier des offres. */
class OffreServiceTest {

    private final OffreService service = new OffreService();

    private Offre nouvelleOffre(String... competences) {
        return new Offre("Stage Test", "  ISIMG  ", "Gabès", "Description",
                List.of(competences), 2, LocalDate.now().plusDays(10));
    }

    @Test
    @DisplayName("3 offres sont chargées au démarrage")
    void donneesInitiales() {
        assertEquals(3, service.lister(null, null).size());
    }

    @Test
    @DisplayName("Le serveur attribue l'identifiant suivant (4)")
    void creerAttribueIdentifiant() {
        Offre creee = service.creer(nouvelleOffre("Java"));
        assertEquals(4L, creee.getId());
    }

    @Test
    @DisplayName("Offre inexistante → exception avec le code E-404-OFFRE")
    void trouverInexistante() {
        RessourceIntrouvableException e =
                assertThrows(RessourceIntrouvableException.class, () -> service.trouver(99L));
        assertEquals("E-404-OFFRE", e.getCode());
    }

    @Test
    @DisplayName("Filtre par ville insensible à la casse")
    void filtreVille() {
        assertEquals(1, service.lister("GABÈS", null).size());
    }

    @Test
    @DisplayName("Filtre par compétence insensible à la casse et aux espaces")
    void filtreCompetence() {
        assertEquals(1, service.lister(null, "  python ").size());
    }

    @Test
    @DisplayName("Nettoyage : espaces supprimés et compétences en double fusionnées")
    void nettoyageDesDonnees() {
        Offre creee = service.creer(nouvelleOffre("Java", " java ", "JAVA", "Git"));
        assertEquals("ISIMG", creee.getEntreprise());
        assertEquals(List.of("Java", "Git"), creee.getCompetencesRequises());
    }

    @Test
    @DisplayName("Suppression d'une offre inexistante → 404 (corrige le défaut du TP 4)")
    void supprimerInexistante() {
        assertThrows(RessourceIntrouvableException.class, () -> service.supprimer(99L));
    }
}