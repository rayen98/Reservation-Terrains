package com.complexe.reservation.modele.repository;

/** Erreur technique d'accès aux données (base indisponible, requête invalide…). */
public class AccesDonneesException extends RuntimeException {

    public AccesDonneesException(String message, Throwable cause) {
        super(message, cause);
    }
}
