package com.isimg.stagematch.exception;

/**
 * Levée quand une ressource demandée n'existe pas.
 * Sera transformée en réponse HTTP 404 Not Found.
 */
public class RessourceIntrouvableException extends MetierException {

    private static final long serialVersionUID = 1L;

    public RessourceIntrouvableException(String ressource, Long id) {
        super("E-404-" + ressource.toUpperCase(),
              ressource + " avec l'identifiant " + id + " introuvable");
    }
}