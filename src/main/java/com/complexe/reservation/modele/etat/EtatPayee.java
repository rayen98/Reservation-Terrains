package com.complexe.reservation.modele.etat;

import com.complexe.reservation.modele.exception.RegleMetierException;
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

    /**
     * UC12 automatisé : une réservation payée passe à Terminee dès le début du match, sans action du gérant.
     * L'absence ne concerne donc plus que les réservations non payées.
     */
    @Override
    public EtatReservation terminer(Reservation reservation, LocalDateTime maintenant) {
        if (maintenant.isBefore(reservation.debut())) {
            throw new RegleMetierException("RG07", "Le match n'a pas encore commencé");
        }
        return new EtatTerminee();
    }

    /** RG15 : une réservation payée n'est plus modifiable ; le client peut l'annuler (remboursement à 100 %). */
    @Override
    public void verifierModification(Reservation reservation, LocalDateTime maintenant) {
        throw new RegleMetierException("RG15", "Une réservation payée ne peut plus être modifiée : annulez-la "
                + "(remboursement à 100 %) puis réservez à nouveau");
    }
}
