package com.complexe.reservation.modele.etat;

import com.complexe.reservation.modele.StatutReservation;

/** État final : le client ne s'est pas présenté, toutes les actions sont refusées. */
public final class EtatNoShow implements EtatReservation {

    @Override
    public StatutReservation statut() {
        return StatutReservation.NO_SHOW;
    }
}
