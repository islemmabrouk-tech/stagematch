package com.isimg.stagematch.exception;

/**
 * Levée quand une opération est contraire à une règle métier
 * (doublon, offre complète, décision déjà prise...).
 * Sera transformée en réponse HTTP 409 Conflict.
 */
public class ConflitException extends MetierException {

    private static final long serialVersionUID = 1L;

    public ConflitException(String code, String message) {
        super(code, message);
    }
}