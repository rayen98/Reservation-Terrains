package com.complexe.reservation.modele.etat;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutReservation;
import java.time.LocalDateTime;

public final class EtatEnAttentePaiement implements EtatReservation {

    @Override
    public StatutReservation statut() {
        return StatutReservation.EN_ATTENTE_PAIEMENT;
    }

    @Override
    public boolean estActive() {
        return true;
    }

    /** RG07 : paiement en espèces, encaissé avant le début du match. */
    @Override
    public EtatReservation payer(Reservation reservation, LocalDateTime maintenant) {
        Delais.avantDebut(reservation, maintenant, "RG07", "Le paiement doit être encaissé avant le début du match");
        return new EtatPayee();
    }

    /** RG08 : annulation sans frais tant que le match n'a pas commencé. */
    @Override
    public EtatReservation annuler(Reservation reservation, LocalDateTime maintenant) {
        Delais.avantDebut(reservation, maintenant, "RG08",
                "Le match a commencé : la réservation ne peut plus être annulée");
        return new EtatAnnulee();
    }

    /** RG07 : l'arrivée n'est enregistrée que pour une réservation payée. */
    @Override
    public EtatReservation enregistrerArrivee(Reservation reservation, LocalDateTime maintenant) {
        throw new RegleMetierException("RG07",
                "L'arrivée n'est enregistrée que pour une réservation payée : encaissez d'abord le paiement");
    }

    /** RG09 : absence déclarable 15 minutes après le début (UC08-A2). */
    @Override
    public EtatReservation declarerAbsence(Reservation reservation, LocalDateTime maintenant) {
        Delais.absenceDeclarable(reservation, maintenant);
        return new EtatNoShow();
    }
}
