package com.complexe.reservation.modele.etat;

import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutReservation;
import java.time.LocalDateTime;

public final class EtatPayee implements EtatReservation {

    @Override
    public StatutReservation statut() {
        return StatutReservation.PAYEE;
    }

    @Override
    public boolean estActive() {
        return true;
    }

    /** RG08 : annulation possible avant le début, remboursement à 100 % (géré par le service). */
    @Override
    public EtatReservation annuler(Reservation reservation, LocalDateTime maintenant) {
        Delais.avantDebut(reservation, maintenant, "RG08",
                "Le match a commencé : la réservation ne peut plus être annulée");
        return new EtatAnnulee();
    }

    @Override
    public EtatReservation enregistrerArrivee(Reservation reservation, LocalDateTime maintenant) {
        return new EtatTerminee();
    }

    /** RG09 : absence sans remboursement. */
    @Override
    public EtatReservation declarerAbsence(Reservation reservation, LocalDateTime maintenant) {
        Delais.absenceDeclarable(reservation, maintenant);
        return new EtatNoShow();
    }
}
