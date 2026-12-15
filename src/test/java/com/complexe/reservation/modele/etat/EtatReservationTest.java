package com.complexe.reservation.modele.etat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutReservation;
import com.complexe.reservation.support.Contexte;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** Pattern State : transitions autorisées et refusées selon l'état (RG07, RG08, RG09). */
class EtatReservationTest {

    private final Contexte ctx = new Contexte();
    /** Match demain de 10 h à 11 h. */
    private final Reservation reservation = Reservation.builder(ctx.horloge)
            .client(ctx.client).terrain(ctx.padel)
            .creneau(Contexte.DEMAIN, LocalTime.of(10, 0), 60)
            .prix(new BigDecimal("40")).build();
    private final LocalDateTime avantMatch = Contexte.DEMAIN.atTime(9, 30);
    private final LocalDateTime debutMatch = Contexte.DEMAIN.atTime(10, 0);

    private static String refus(Executable action) {
        return assertThrows(RegleMetierException.class, action).getRegle();
    }

    @Test
    @DisplayName("State : en attente -> payée -> terminée")
    void cycleNominal() {
        assertEquals(StatutReservation.EN_ATTENTE_PAIEMENT, reservation.getStatut());
        assertTrue(reservation.estActive());

        reservation.payer(avantMatch);
        assertEquals(StatutReservation.PAYEE, reservation.getStatut());
        assertTrue(reservation.estActive());

        reservation.enregistrerArrivee(avantMatch);
        assertEquals(StatutReservation.TERMINEE, reservation.getStatut());
        assertFalse(reservation.estActive());
    }

    @Test
    @DisplayName("State : un état final refuse les 4 actions et indique l'état actuel")
    void etatsFinauxRefusentTout() {
        reservation.annuler(avantMatch);
        assertEquals(StatutReservation.ANNULEE, reservation.getStatut());

        RegleMetierException e = assertThrows(RegleMetierException.class, () -> reservation.payer(avantMatch));
        assertTrue(e.getMessage().contains("annulée"), e.getMessage());
        assertEquals("ETAT", refus(() -> reservation.annuler(avantMatch)));
        assertEquals("ETAT", refus(() -> reservation.enregistrerArrivee(avantMatch)));
        assertEquals("ETAT", refus(() -> reservation.declarerAbsence(debutMatch.plusHours(1))));
    }

    @Test
    @DisplayName("State : une réservation déjà payée ne peut pas être payée deux fois")
    void doublePaiementRefuse() {
        reservation.payer(avantMatch);
        assertEquals("ETAT", refus(() -> reservation.payer(avantMatch)));
    }

    @Test
    @DisplayName("RG07 : paiement avant le début du match, arrivée seulement si payée")
    void rg07PaiementAvantMatchEtArriveeSiPayee() {
        assertEquals("RG07", refus(() -> reservation.enregistrerArrivee(avantMatch)));
        assertEquals("RG07", refus(() -> reservation.payer(debutMatch)));
        assertEquals(StatutReservation.EN_ATTENTE_PAIEMENT, reservation.getStatut());
    }

    @Test
    @DisplayName("RG08 : annulation impossible une fois le match commencé")
    void rg08AnnulationAvantLeMatch() {
        reservation.payer(avantMatch);
        assertEquals("RG08", refus(() -> reservation.annuler(debutMatch)));
        assertEquals(StatutReservation.PAYEE, reservation.getStatut());
    }

    @Test
    @DisplayName("RG09 : absence déclarable 15 min après le début, payée ou non")
    void rg09AbsenceApres15Minutes() {
        assertEquals("RG09", refus(() -> reservation.declarerAbsence(debutMatch.plusMinutes(14))));
        reservation.declarerAbsence(debutMatch.plusMinutes(15));
        assertEquals(StatutReservation.NO_SHOW, reservation.getStatut());

        Reservation payee = Reservation.reconstituer(99, ctx.client.getId(), ctx.padel.getId(),
                ctx.padel.getType(), Contexte.DEMAIN, LocalTime.of(10, 0), 60, 4, false, false,
                StatutReservation.PAYEE, new BigDecimal("40"), Contexte.MAINTENANT, null);
        payee.declarerAbsence(debutMatch.plusMinutes(20));
        assertEquals(StatutReservation.NO_SHOW, payee.getStatut());
    }
}
