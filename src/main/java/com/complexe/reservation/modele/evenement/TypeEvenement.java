package com.complexe.reservation.modele.evenement;

public enum TypeEvenement {
    RESERVATION_CREEE("Réservation confirmée"),
    RECURRENCE_CREEE("Réservation récurrente"),
    PAIEMENT_ENCAISSE("Paiement reçu"),
    RESERVATION_ANNULEE("Réservation annulée"),
    ARRIVEE_ENREGISTREE("Arrivée enregistrée"),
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
