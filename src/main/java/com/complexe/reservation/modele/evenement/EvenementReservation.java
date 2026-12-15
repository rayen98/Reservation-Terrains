package com.complexe.reservation.modele.evenement;

import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.Utilisateur;
import java.time.LocalDateTime;

/**
 * Événement publié par les services.
 *
 * @param reservation réservation concernée (nulle pour un événement de récurrence ou de liste d'attente)
 * @param client      client concerné, destinataire des notifications
 * @param detail      précision lisible ajoutée au message (peut être nulle)
 */
public record EvenementReservation(TypeEvenement type, Reservation reservation, Utilisateur client, String detail,
                                   LocalDateTime date) {
}
