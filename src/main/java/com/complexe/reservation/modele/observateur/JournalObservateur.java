package com.complexe.reservation.modele.observateur;

import com.complexe.reservation.modele.evenement.EvenementReservation;
import com.complexe.reservation.modele.evenement.ObservateurReservation;
import com.complexe.reservation.modele.Notification;
import com.complexe.reservation.modele.repository.NotificationRepository;

/** UC17 : écrit les messages destinés au client et aux gérants dans le journal de l'application. */
public class JournalObservateur implements ObservateurReservation {

    private final NotificationRepository notifications;

    public JournalObservateur(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Override
    public void surEvenement(EvenementReservation e) {
        if (e.client() != null) {
            Messages.pourClient(e).ifPresent(message ->
                    notifications.sauvegarder(new Notification(null, e.client().getId(), message, e.date())));
        }
        Messages.pourGerants(e).ifPresent(message ->
                notifications.sauvegarder(new Notification(null, null, message, e.date())));
    }
}
