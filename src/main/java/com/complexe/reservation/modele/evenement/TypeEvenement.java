package com.complexe.reservation.modele.evenement;

public enum TypeEvenement {
    RESERVATION_CREEE("Réservation confirmée"),
    RECURRENCE_CREEE("Réservation récurrente"),
    ABONNEMENT_RESERVE("Abonnement réservé"),
    ABONNEMENT_PAYE("Abonnement activé"),
    PAIEMENT_ENCAISSE("Paiement reçu"),
    RESERVATION_ANNULEE("Réservation annulée"),
    RESERVATION_MODIFIEE("Réservation modifiée"),
    RESERVATION_TERMINEE("Réservation terminée"),
    ABSENCE_DECLAREE("Absence enregistrée"),
    PLACE_LIBEREE("Une place s'est libérée");

    private final String libelle;

    TypeEvenement(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
