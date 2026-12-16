package com.complexe.reservation.modele;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.support.Contexte;
import java.math.BigDecimal;
import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** Pattern Builder et règles vérifiées à la création : RG01, RG02, RG04, RG05, RG06. */
class ReservationBuilderTest {

    private final Contexte ctx = new Contexte();

    private Reservation.Builder padelDemain() {
        return Reservation.builder(ctx.horloge)
                .client(ctx.client)
                .terrain(ctx.padel)
                .creneau(Contexte.DEMAIN, LocalTime.of(10, 0), 90)
                .joueurs(4)
                .prix(new BigDecimal("40"));
    }

    private static void assertRefus(String regle, Executable action) {
        RegleMetierException e = assertThrows(RegleMetierException.class, action);
        assertEquals(regle, e.getRegle(), e.getMessage());
    }

    @Test
    @DisplayName("Builder : options ajoutées une par une, réservation créée en attente de paiement")
    void builderCreeUneReservationValide() {
        Reservation r = padelDemain().joueurs(4).raquettes(3).build();

        assertEquals(StatutReservation.EN_ATTENTE_PAIEMENT, r.getStatut());
        assertEquals(4, r.getNbJoueurs());
        assertTrue(r.isAvecRaquettes());
        assertEquals(3, r.getNbRaquettes());
        assertEquals(ctx.client.getId(), r.getClientId());
        assertEquals(Contexte.MAINTENANT, r.getDateCreation());
    }

    @Test
    @DisplayName("Builder : un champ obligatoire manquant empêche la création")
    void builderRefuseUneReservationIncomplete() {
        assertRefus("UC04", () -> Reservation.builder(ctx.horloge).terrain(ctx.padel)
                .creneau(Contexte.DEMAIN, LocalTime.of(10, 0), 90).prix(BigDecimal.TEN).build());
        assertRefus("UC04", () -> Reservation.builder(ctx.horloge).client(ctx.client).terrain(ctx.padel)
                .prix(BigDecimal.TEN).build());
    }

    @Test
    @DisplayName("RG01 : un match dure 90 min et commence à l'heure ou à la demi-heure")
    void rg01DureeEtHeureDeDebut() {
        assertRefus("RG01", () -> padelDemain().creneau(Contexte.DEMAIN, LocalTime.of(10, 0), 45).build());
        assertRefus("RG01", () -> padelDemain().creneau(Contexte.DEMAIN, LocalTime.of(10, 0), 60).build());
        assertRefus("RG01", () -> padelDemain().creneau(Contexte.DEMAIN, LocalTime.of(10, 15), 90).build());
        assertDoesNotThrow(() -> padelDemain().creneau(Contexte.DEMAIN, LocalTime.of(10, 30), 90).build());
    }

    @Test
    @DisplayName("RG02 : le créneau commence et finit dans les horaires d'ouverture")
    void rg02HorairesDOuverture() {
        assertRefus("RG02", () -> padelDemain().creneau(Contexte.DEMAIN, LocalTime.of(7, 30), 90).build());
        assertRefus("RG02", () -> padelDemain().creneau(Contexte.DEMAIN, LocalTime.of(22, 30), 90).build());
        assertDoesNotThrow(() -> padelDemain().creneau(Contexte.DEMAIN, LocalTime.of(21, 30), 90).build());

        ctx.padel.setActif(false);
        assertRefus("RG02", () -> padelDemain().build());
    }

    @Test
    @DisplayName("RG04 : padel de 2 à 4 joueurs, foot 5 exactement 10 joueurs")
    void rg04NombreDeJoueurs() {
        RegleMetierException e = assertThrows(RegleMetierException.class, () -> padelDemain().joueurs(5).build());
        assertEquals("RG04", e.getRegle());
        assertTrue(e.getMessage().contains("2 à 4 joueurs"), e.getMessage());
        assertRefus("RG04", () -> padelDemain().joueurs(1).build());
        assertDoesNotThrow(() -> padelDemain().joueurs(2).build());

        assertDoesNotThrow(() -> padelDemain().terrain(ctx.foot).joueurs(10).build());
        assertRefus("RG04", () -> padelDemain().terrain(ctx.foot).joueurs(9).build());
        assertRefus("RG04", () -> padelDemain().terrain(ctx.foot).joueurs(11).build());
    }

    @Test
    @DisplayName("RG05 : raquettes au padel seulement (une par joueur au plus), arbitre au foot 5 seulement")
    void rg05OptionsCompatibles() {
        assertRefus("RG05", () -> padelDemain().terrain(ctx.foot).joueurs(10).raquettes(2).build());
        assertRefus("RG05", () -> padelDemain().avecArbitre(true).build());
        assertRefus("RG05", () -> padelDemain().joueurs(2).raquettes(3).build());
        assertRefus("RG05", () -> padelDemain().raquettes(-1).build());
        assertDoesNotThrow(() -> padelDemain().joueurs(4).raquettes(4).build());
        assertDoesNotThrow(() -> padelDemain().terrain(ctx.foot).joueurs(10).avecArbitre(true).build());
    }

    @Test
    @DisplayName("RG06 : créneau futur, au plus 14 jours à l'avance")
    void rg06CreneauFuturEt14Jours() {
        assertRefus("RG06", () -> padelDemain().creneau(Contexte.MAINTENANT.toLocalDate(), LocalTime.of(8, 0), 90)
                .build());
        assertRefus("RG06", () -> padelDemain().creneau(Contexte.MAINTENANT.toLocalDate().plusDays(15),
                LocalTime.of(10, 0), 90).build());
        assertDoesNotThrow(() -> padelDemain().creneau(Contexte.MAINTENANT.toLocalDate().plusDays(14),
                LocalTime.of(10, 0), 90).build());
    }
}
