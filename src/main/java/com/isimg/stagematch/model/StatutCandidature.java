package com.isimg.stagematch.model;

/**
 * Statuts possibles d'une candidature.
 *
 * Cycle de vie (machine à états) :
 *
 *     EN_ATTENTE ──► ACCEPTEE   (décision finale)
 *          │
 *          └───────► REFUSEE    (décision finale)
 *
 * ⭐ BONUS : la règle des transitions est centralisée ICI, dans l'enum,
 * au lieu d'être dispersée dans le service ou le contrôleur.
 */
public enum StatutCandidature {

    EN_ATTENTE("En attente de décision"),
    ACCEPTEE("Candidature acceptée"),
    REFUSEE("Candidature refusée");

    private final String libelle;

    StatutCandidature(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    /** Une décision est finale si la candidature a déjà été acceptée ou refusée. */
    public boolean estFinal() {
        return this == ACCEPTEE || this == REFUSEE;
    }

    /**
     * Vérifie si on peut passer du statut actuel vers le nouveau statut.
     * Seule une candidature EN_ATTENTE peut être acceptée ou refusée.
     */
    public boolean peutPasserA(StatutCandidature nouveau) {
        return this == EN_ATTENTE && nouveau != null && nouveau.estFinal();
    }
}