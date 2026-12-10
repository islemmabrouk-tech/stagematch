package com.isimg.stagematch.service;

import com.isimg.stagematch.exception.ConflitException;
import com.isimg.stagematch.exception.RessourceIntrouvableException;
import com.isimg.stagematch.model.Etudiant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** ⭐ Tests unitaires de la logique métier des étudiants. */
class EtudiantServiceTest {

    private final EtudiantService service = new EtudiantService();

    private Etudiant etudiant(String email) {
        return new Etudiant("Test Étudiant", email, "LSIM", List.of("Java", " java ", "Git"));
    }

    @Test
    @DisplayName("3 étudiants sont chargés au démarrage")
    void donneesInitiales() {
        assertEquals(3, service.lister().size());
    }

    @Test
    @DisplayName("Création : id 4, email en minuscules, compétences sans doublons")
    void creerEtNettoyer() {
        Etudiant cree = service.creer(etudiant("  Nouveau@ISIMG.tn "));
        assertEquals(4L, cree.getId());
        assertEquals("nouveau@isimg.tn", cree.getEmail());
        assertEquals(List.of("Java", "Git"), cree.getCompetences());
    }

    @Test
    @DisplayName("Email déjà utilisé (casse différente) → 409 E-409-EMAIL")
    void emailDuplique() {
        ConflitException e = assertThrows(ConflitException.class,
                () -> service.creer(etudiant("ISLEM.MABROUK@isimg.tn")));
        assertEquals("E-409-EMAIL", e.getCode());
    }

    @Test
    @DisplayName("Modification : un étudiant peut garder son propre email")
    void modifierAvecSonPropreEmail() {
        assertDoesNotThrow(() -> service.modifier(1L, etudiant("islem.mabrouk@isimg.tn")));
    }

    @Test
    @DisplayName("Modification : prendre l'email d'un autre étudiant → 409")
    void modifierAvecEmailDUnAutre() {
        assertThrows(ConflitException.class,
                () -> service.modifier(1L, etudiant("amira.bensalah@isimg.tn")));
    }

    @Test
    @DisplayName("Étudiant inexistant → E-404-ETUDIANT")
    void trouverInexistant() {
        RessourceIntrouvableException e =
                assertThrows(RessourceIntrouvableException.class, () -> service.trouver(99L));
        assertEquals("E-404-ETUDIANT", e.getCode());
    }

    @Test
    @DisplayName("Suppression d'un étudiant inexistant → 404")
    void supprimerInexistant() {
        assertThrows(RessourceIntrouvableException.class, () -> service.supprimer(99L));
    }
}
