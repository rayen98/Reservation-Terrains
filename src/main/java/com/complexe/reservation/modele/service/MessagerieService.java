package com.complexe.reservation.modele.service;

import com.complexe.reservation.modele.Notification;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.repository.NotificationRepository;
import java.util.List;

/** UC17 : consultation du journal des messages de l'application. */
public class MessagerieService {

    private final NotificationRepository notifications;

    public MessagerieService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    /** Messages du client connecté, ou messages des gérants pour un gérant (du plus récent au plus ancien). */
    public List<Notification> messages(Utilisateur utilisateur) {
        Autorisation.exigerConnecte(utilisateur);
        return utilisateur.estGerant()
                ? notifications.trouverPourGerants()
                : notifications.trouverParDestinataire(utilisateur.getId());
    }
}
