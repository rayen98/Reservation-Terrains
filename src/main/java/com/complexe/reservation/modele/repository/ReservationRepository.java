package com.complexe.reservation.modele.repository;

import com.complexe.reservation.modele.Reservation;
import java.time.LocalDate;
import java.util.List;

/** Les données d'une réservation sont immuables : une mise à jour ne change que son état. */
public interface ReservationRepository extends Repository<Reservation> {

    List<Reservation> trouverParClient(int clientId);

    List<Reservation> trouverParTerrainEtDate(int terrainId, LocalDate date);

    /** Réservations dont la date est comprise entre les deux bornes (incluses). */
    List<Reservation> trouverEntre(LocalDate debut, LocalDate fin);
}
