package com.complexe.reservation.modele.service;

import com.complexe.reservation.modele.Recurrence;
import com.complexe.reservation.modele.Reservation;
import java.time.LocalDate;
import java.util.List;

/** RG13 : réservations créées et semaines ignorées parce que le terrain y était déjà pris. */
public record ResultatRecurrence(Recurrence recurrence, List<Reservation> creees, List<LocalDate> semainesIgnorees) {
}
