package com.complexe.reservation.modele.service;

import com.complexe.reservation.modele.exception.RegleMetierException;
import java.time.LocalDate;
import java.time.LocalTime;

/** Saisie du client pour une réservation (UC04, étapes 1 à 4). */
public record DemandeReservation(int terrainId, LocalDate date, LocalTime heureDebut, int duree, int nbJoueurs,
                                 boolean raquettes, boolean arbitre) {

    public DemandeReservation {
        if (date == null || heureDebut == null) {
            throw new RegleMetierException("UC04", "Choisissez une date et une heure de début");
        }
    }

    public DemandeReservation pourDate(LocalDate autreDate) {
        return new DemandeReservation(terrainId, autreDate, heureDebut, duree, nbJoueurs, raquettes, arbitre);
    }
}
