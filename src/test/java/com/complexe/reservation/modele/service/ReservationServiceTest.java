package com.complexe.reservation.modele.service;

import static com.complexe.reservation.support.Contexte.DEMAIN;
import static com.complexe.reservation.support.Contexte.assertMontant;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.Paiement;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutReservation;
import com.complexe.reservation.modele.TypePaiement;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.support.Contexte;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** UC04, UC08, UC09, UC12, UC13, UC18 : règles RG03, RG07, RG08, RG09, RG13. */
class ReservationServiceTest {

    private final Contexte ctx = new Contexte();
    private final ReservationService service = ctx.app.reservations();

    private static String refus(Executable action) {
        return assertThrows(RegleMetierException.class, action).getRegle();
    }

    @Test
    @DisplayName("UC04 : la réservation est enregistrée en attente de paiement, au prix calculé")
    void reserverEnregistreLaReservation() {
        Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(19, 0), 60);

        assertNotNull(r.getId());
        assertEquals(StatutReservation.EN_ATTENTE_PAIEMENT, r.getStatut());
        assertMontant("50.00", r.getPrixTotal());
        assertEquals(List.of(r), service.reservationsDuClient(ctx.client));
    }

    @Test
    @DisplayName("RG03 : pas deux réservations actives qui se chevauchent sur un terrain")
    void rg03PasDeChevauchement() {
        Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 90);
        Utilisateur autre = ctx.nouveauClient("Omar");

        assertEquals("RG03", refus(() -> ctx.reserverPadel(autre, DEMAIN, LocalTime.of(11, 0), 60)));
        assertEquals("RG03", refus(() -> ctx.reserverPadel(autre, DEMAIN, LocalTime.of(9, 30), 60)));
        assertDoesNotThrow(() -> ctx.reserverPadel(autre, DEMAIN, LocalTime.of(11, 30), 60));

        service.annuler(ctx.client, r.getId());
        assertDoesNotThrow(() -> ctx.reserverPadel(autre, DEMAIN, LocalTime.of(10, 0), 60));
    }

    @Test
    @DisplayName("UC03 : les créneaux pris n'apparaissent plus dans les disponibilités")
    void disponibilites() {
        ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 60);

        List<LocalTime> libres = service.creneauxLibres(ctx.padel.getId(), DEMAIN, 60);
        assertFalse(libres.contains(LocalTime.of(10, 0)));
        assertFalse(libres.contains(LocalTime.of(9, 30)));
        assertTrue(libres.contains(LocalTime.of(11, 0)));
        assertEquals(LocalTime.of(22, 0), libres.getLast());
        assertTrue(service.terrainsDisponibles(TypeTerrain.PADEL, DEMAIN, LocalTime.of(10, 0), 60).isEmpty());
    }

    @Test
    @DisplayName("RG07 : seul le gérant encaisse, avant le match ; le paiement est enregistré")
    void rg07Encaissement() {
        Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 60);
        assertEquals("UC02", refus(() -> service.encaisser(ctx.client, r.getId())));
        assertEquals("RG07", refus(() -> service.enregistrerArrivee(ctx.gerant, r.getId())));

        Paiement p = service.encaisser(ctx.gerant, r.getId());
        assertEquals(TypePaiement.PAIEMENT, p.getType());
        assertMontant("40.00", p.getMontant());
        assertEquals(StatutReservation.PAYEE, service.trouver(r.getId()).getStatut());

        service.enregistrerArrivee(ctx.gerant, r.getId());
        assertEquals(StatutReservation.TERMINEE, service.trouver(r.getId()).getStatut());
    }

    @Test
    @DisplayName("RG08 : annulation sans frais si non payée, remboursement de 100 % si payée")
    void rg08Annulation() {
        Reservation nonPayee = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 60);
        assertTrue(service.annuler(ctx.client, nonPayee.getId()).isEmpty());

        Reservation payee = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(14, 0), 60);
        service.encaisser(ctx.gerant, payee.getId());
        Optional<Paiement> remboursement = service.annuler(ctx.client, payee.getId());

        assertTrue(remboursement.isPresent());
        assertEquals(TypePaiement.REMBOURSEMENT, remboursement.get().getType());
        assertMontant("40.00", remboursement.get().getMontant());
        assertFalse(remboursement.get().isRemis());
        assertEquals(1, service.remboursementsARemettre(ctx.gerant).size());

        service.marquerRemboursementRemis(ctx.gerant, remboursement.get().getId());
        assertTrue(service.remboursementsARemettre(ctx.gerant).isEmpty());
    }

    @Test
    @DisplayName("RG08 : plus d'annulation une fois le match commencé ; on n'annule que ses réservations")
    void rg08AnnulationRefusee() {
        Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 60);
        assertEquals("UC09", refus(() -> service.annuler(ctx.etudiant, r.getId())));

        ctx.horloge.regler(DEMAIN.atTime(10, 5));
        assertEquals("RG08", refus(() -> service.annuler(ctx.client, r.getId())));
    }

    @Test
    @DisplayName("RG09 : 3 absences suspendent le compte, la réactivation remet le compteur à zéro")
    void rg09SuspensionEtReactivation() {
        for (int i = 0; i < 3; i++) {
            Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10 + 2 * i, 0), 60);
            assertEquals("RG09", refus(() -> service.declarerAbsence(ctx.gerant, r.getId())));
        }
        ctx.horloge.regler(DEMAIN.atTime(15, 0));
        service.reservationsDuClient(ctx.client).forEach(r -> service.declarerAbsence(ctx.gerant, r.getId()));

        assertEquals(3, ctx.client.getNbAbsences());
        assertTrue(ctx.client.isSuspendu());
        assertEquals("RG09", refus(() -> ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(20, 0), 60)));

        ctx.app.comptes().reactiverCompte(ctx.gerant, ctx.client.getId());
        assertFalse(ctx.client.isSuspendu());
        assertEquals(0, ctx.client.getNbAbsences());
        assertDoesNotThrow(() -> ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(20, 0), 60));
    }

    @Test
    @DisplayName("RG13 : une réservation par semaine, semaines déjà prises ignorées, 14 jours pour la 1re seulement")
    void rg13Recurrence() {
        LocalDate mardi = DEMAIN;
        Utilisateur autre = ctx.nouveauClient("Omar");
        ctx.reserverPadel(autre, mardi.plusWeeks(1), LocalTime.of(20, 0), 60);

        ResultatRecurrence resultat = service.reserverRecurrent(ctx.client, ctx.padel(mardi, LocalTime.of(20, 0), 60),
                mardi.plusWeeks(5));

        assertEquals(5, resultat.creees().size());
        assertEquals(List.of(mardi.plusWeeks(1)), resultat.semainesIgnorees());
        assertTrue(resultat.creees().stream().allMatch(r -> r.getRecurrenceId().equals(resultat.recurrence().getId())));
        assertTrue(resultat.creees().stream().anyMatch(r -> r.getDate().equals(mardi.plusWeeks(5))),
                "les occurrences au-delà de 14 jours sont créées");
        assertTrue(ctx.app.depots().notifications().trouverParDestinataire(ctx.client.getId()).getFirst()
                .getMessage().contains("terrain est déjà pris"));
    }

    @Test
    @DisplayName("RG13 : 3 mois au plus, et la première occurrence respecte la limite des 14 jours")
    void rg13Limites() {
        assertEquals("RG13", refus(() -> service.reserverRecurrent(ctx.client,
                ctx.padel(DEMAIN, LocalTime.of(20, 0), 60), DEMAIN.plusMonths(3).plusDays(1))));
        assertEquals("RG06", refus(() -> service.reserverRecurrent(ctx.client,
                ctx.padel(DEMAIN.plusWeeks(3), LocalTime.of(20, 0), 60), DEMAIN.plusMonths(2))));
        assertTrue(ctx.app.depots().recurrences().trouverTous().isEmpty());
    }
}
