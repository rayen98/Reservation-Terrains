package com.complexe.reservation.modele.service;

import static com.complexe.reservation.support.Contexte.assertMontant;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.service.StatistiquesService.Statistiques;
import com.complexe.reservation.support.Contexte;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Year;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * UC16 : statistiques d'un mois, d'une année (mois par mois) et depuis l'ouverture (année par année).
 * Jeu de données : en mars 2026, un match payé (60 DT) et un match annulé ; en avril, un match payé (60 DT) ;
 * en janvier 2027, un match non payé. Tous un mardi à 10 h (heure creuse).
 */
class StatistiquesServiceTest {

    private static final LocalTime DIX_HEURES = LocalTime.of(10, 0); // heure creuse : 60 DT
    private final Contexte ctx = new Contexte();
    private final StatistiquesService statistiques = ctx.app.statistiques();

    StatistiquesServiceTest() {
        Reservation mars = ctx.reserverPadel(ctx.client, LocalDate.of(2026, 3, 3), DIX_HEURES, 90);
        ctx.app.reservations().encaisser(ctx.gerant, mars.getId()); // payé le 2 mars
        Reservation annulee = ctx.reserverPadel(ctx.client, LocalDate.of(2026, 3, 10), DIX_HEURES, 90);
        ctx.app.reservations().annuler(ctx.client, annulee.getId());

        ctx.horloge.regler(LocalDate.of(2026, 4, 1).atTime(9, 0));
        Reservation avril = ctx.reserverPadel(ctx.client, LocalDate.of(2026, 4, 7), DIX_HEURES, 90);
        ctx.app.reservations().encaisser(ctx.gerant, avril.getId());

        ctx.horloge.regler(LocalDate.of(2027, 1, 1).atTime(9, 0));
        ctx.reserverPadel(ctx.client, LocalDate.of(2027, 1, 5), DIX_HEURES, 90);
    }

    @Test
    @DisplayName("UC16 : un mois, du 1er au dernier jour")
    void unMois() {
        Statistiques mars = statistiques.mois(ctx.gerant, YearMonth.of(2026, 3));
        assertEquals(LocalDate.of(2026, 3, 1), mars.debut());
        assertEquals(LocalDate.of(2026, 3, 31), mars.fin());
        assertEquals(2, mars.nbReservations());
        assertEquals(1, mars.nbAnnulations());
        assertMontant("60.00", mars.chiffreAffaires());

        assertEquals(0, statistiques.mois(ctx.gerant, YearMonth.of(2026, 5)).nbReservations());
    }

    @Test
    @DisplayName("UC16 : « Ce mois-ci » suit l'horloge, sans choix du mois ni de l'année")
    void moisEnCours() {
        ctx.horloge.regler(LocalDate.of(2026, 3, 20).atTime(9, 0));
        Statistiques enCours = statistiques.moisEnCours(ctx.gerant);
        assertEquals(LocalDate.of(2026, 3, 1), enCours.debut());
        assertEquals(LocalDate.of(2026, 3, 31), enCours.fin());
        assertEquals(2, enCours.nbReservations());
    }

    @Test
    @DisplayName("UC16 : une année au choix, avec le détail mois par mois")
    void uneAnnee() {
        Statistiques annee = statistiques.annee(ctx.gerant, Year.of(2026));
        assertEquals(3, annee.nbReservations());
        assertMontant("120.00", annee.chiffreAffaires());

        List<Statistiques> mois = statistiques.moisParMois(ctx.gerant, Year.of(2026));
        assertEquals(12, mois.size());
        assertEquals(List.of(0, 0, 2, 1, 0, 0, 0, 0, 0, 0, 0, 0),
                mois.stream().map(Statistiques::nbReservations).toList());
    }

    @Test
    @DisplayName("UC16 : depuis l'ouverture, de la première activité à aujourd'hui, avec le détail par année")
    void depuisOuverture() {
        Statistiques total = statistiques.depuisOuverture(ctx.gerant);
        assertEquals(LocalDate.of(2026, 3, 2), total.debut(), "premier paiement, avant le premier match");
        assertEquals(LocalDate.of(2027, 1, 5), total.fin(), "dernière réservation, après aujourd'hui");
        assertEquals(4, total.nbReservations());
        assertMontant("120.00", total.chiffreAffaires());

        List<Statistiques> annees = statistiques.anneeParAnnee(ctx.gerant);
        assertEquals(List.of(2026, 2027), annees.stream().map(s -> s.debut().getYear()).toList());
        assertEquals(List.of(3, 1), annees.stream().map(Statistiques::nbReservations).toList());
        assertEquals(LocalDate.of(2026, 3, 2), annees.getFirst().debut(), "la première année commence à l'ouverture");
    }

    @Test
    @DisplayName("UC16 : réservé au gérant")
    void reserveAuGerant() {
        assertEquals("UC02", assertThrows(RegleMetierException.class,
                () -> statistiques.depuisOuverture(ctx.client)).getRegle());
        assertEquals("UC02", assertThrows(RegleMetierException.class,
                () -> statistiques.mois(ctx.client, YearMonth.of(2026, 3))).getRegle());
    }
}
