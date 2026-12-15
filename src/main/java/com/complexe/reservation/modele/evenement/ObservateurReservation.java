package com.complexe.reservation.modele.evenement;

/** Pattern Observer : destinataire abonné aux événements des réservations. */
@FunctionalInterface
public interface ObservateurReservation {

    void surEvenement(EvenementReservation evenement);
}
