package com.complexe.reservation.modele.service;

import com.complexe.reservation.modele.exception.RegleMetierException;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Saisie du client pour une réservation (UC04, étapes 1 à 4).
 * La durée d'un match est fixe (90 minutes) mais reste dans la demande pour le calcul du prix.
 */
public record DemandeReservation(int terrainId, LocalDate date, LocalTime heureDebut, int duree, int nbJoueurs,
                                 int nbRaquettes, boolean arbitre) {

    public DemandeReservation {
        if (date == null || heureDebut == null) {
            throw new RegleMetierException("UC04", "Choisissez une date et une heure de début");
        }
    }

    public DemandeReservation pourDate(LocalDate autreDate) {
        return new DemandeReservation(terrainId, autreDate, heureDebut, duree, nbJoueurs, nbRaquettes, arbitre);
    }
}
