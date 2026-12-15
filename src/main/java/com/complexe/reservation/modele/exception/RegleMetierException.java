package com.complexe.reservation.modele.exception;

/**
 * Refus d'une action parce qu'une règle de gestion n'est pas respectée.
 * Le message est destiné à l'utilisateur (ENF06) : il explique en clair la règle en cause.
 */
public class RegleMetierException extends RuntimeException {

    private final String regle;

    public RegleMetierException(String regle, String message) {
        super(message);
        this.regle = regle;
    }

    /** Identifiant de la règle ou du cas d'utilisation concerné (ex. « RG04 », « UC01 »). */
    public String getRegle() {
        return regle;
    }
}
