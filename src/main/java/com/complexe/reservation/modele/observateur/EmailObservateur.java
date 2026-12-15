package com.complexe.reservation.modele.observateur;

import com.complexe.reservation.modele.email.EnvoyeurEmail;
import com.complexe.reservation.modele.evenement.EvenementReservation;
import com.complexe.reservation.modele.evenement.ObservateurReservation;

/** UC17 : envoie au client un e-mail reprenant le message de l'événement. */
public class EmailObservateur implements ObservateurReservation {

    private final EnvoyeurEmail envoyeur;

    public EmailObservateur(EnvoyeurEmail envoyeur) {
        this.envoyeur = envoyeur;
    }

    @Override
    public void surEvenement(EvenementReservation e) {
        if (e.client() == null || e.client().getEmail() == null) {
            return;
        }
        Messages.pourClient(e).ifPresent(message -> envoyeur.envoyer(e.client().getEmail(),
                "Complexe Padel & Foot 5 - " + e.type().getLibelle(),
                "Bonjour " + e.client().getPrenom() + ",\n\n" + message + "\n\nL'équipe du complexe"));
    }
}
