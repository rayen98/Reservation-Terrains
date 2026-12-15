package com.complexe.reservation.modele;

/** Valeur stockée en base pour l'état d'une réservation (colonne reservation.etat). */
public enum StatutReservation {
    EN_ATTENTE_PAIEMENT("en attente de paiement"),
    PAYEE("payée"),
    TERMINEE("terminée"),
    ANNULEE("annulée"),
    NO_SHOW("en absence (no-show)");

    private final String libelle;

    StatutReservation(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
