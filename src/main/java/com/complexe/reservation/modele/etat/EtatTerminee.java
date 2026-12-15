package com.complexe.reservation.modele.etat;

import com.complexe.reservation.modele.StatutReservation;

/** État final : le client est arrivé, toutes les actions sont refusées. */
public final class EtatTerminee implements EtatReservation {

    @Override
    public StatutReservation statut() {
        return StatutReservation.TERMINEE;
    }
}
