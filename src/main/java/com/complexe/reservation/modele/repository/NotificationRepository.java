package com.complexe.reservation.modele.repository;

import com.complexe.reservation.modele.Notification;
import java.util.List;

public interface NotificationRepository extends Repository<Notification> {

    /** Messages d'un utilisateur, du plus récent au plus ancien. */
    List<Notification> trouverParDestinataire(int utilisateurId);

    /** Messages adressés aux gérants, du plus récent au plus ancien. */
    List<Notification> trouverPourGerants();
}
