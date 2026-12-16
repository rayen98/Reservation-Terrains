package com.complexe.reservation.modele.service;

import java.time.LocalTime;

/** UC03 : une heure de début de match (90 min) sur un terrain, et si on peut encore la réserver. */
public record Creneau(LocalTime heure, Etat etat) {

    public enum Etat {
        /** Terrain libre pendant les 90 minutes du match. */
        LIBRE,
        /** Une réservation occupe déjà tout ou partie du match. */
        RESERVE,
        /** Heure déjà passée. */
        PASSE
    }

    public boolean estLibre() {
        return etat == Etat.LIBRE;
    }
}
