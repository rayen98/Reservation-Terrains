package com.complexe.reservation.modele.etat;

import com.complexe.reservation.modele.StatutReservation;

/** État final : le créneau est libéré, toutes les actions sont refusées. */
public final class EtatAnnulee implements EtatReservation {

    @Override
    public StatutReservation statut() {
        return StatutReservation.ANNULEE;
    }
}
