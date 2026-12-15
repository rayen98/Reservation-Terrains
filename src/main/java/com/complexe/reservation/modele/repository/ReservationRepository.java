package com.complexe.reservation.modele.repository;

import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutReservation;
import java.time.LocalDate;
import java.util.List;

/**
 * Une réservation déjà enregistrée est mise à jour en entier : son état (pattern State) ou, après une
 * modification par le client (RG15), son créneau, son terrain, ses joueurs, ses options et son prix.
 */
public interface ReservationRepository extends Repository<Reservation> {

    List<Reservation> trouverParClient(int clientId);

    /** Réservations dans un état donné (ex. les réservations payées à terminer au début du match). */
    List<Reservation> trouverParStatut(StatutReservation statut);

    List<Reservation> trouverParTerrainEtDate(int terrainId, LocalDate date);

    /** Réservations dont la date est comprise entre les deux bornes (incluses). */
    List<Reservation> trouverEntre(LocalDate debut, LocalDate fin);
}
