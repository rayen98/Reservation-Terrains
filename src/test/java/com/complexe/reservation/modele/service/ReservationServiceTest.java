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
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** UC04, UC08, UC09, UC12, UC13, UC18 : règles RG03, RG07, RG08, RG09, RG13, RG15. */
class ReservationServiceTest {

    private final Contexte ctx = new Contexte();
    private final ReservationService service = ctx.app.reservations();

    private static String refus(Executable action) {
        return assertThrows(RegleMetierException.class, action).getRegle();
    }

    @Test
    @DisplayName("Planning du gérant : aujourd'hui et après ; les jours passés vont dans l'historique")
    void planningEtHistorique() {
        LocalDate apresDemain = DEMAIN.plusDays(1);
        Reservation hier = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(18, 0), 90);
        Reservation hierMatin = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 90);
        Reservation aujourdhuiSoir = ctx.reserverPadel(ctx.client, apresDemain, LocalTime.of(20, 0), 90);
        Reservation aujourdhuiMatin = ctx.reserverPadel(ctx.client, apresDemain, LocalTime.of(8, 0), 90);
        Reservation plusTard = ctx.reserverPadel(ctx.client, apresDemain.plusDays(5), LocalTime.of(12, 0), 90);
        Reservation avantHier = ctx.reserverPadel(ctx.client, Contexte.MAINTENANT.toLocalDate(), LocalTime.of(20, 0),
                90);

        ctx.horloge.regler(apresDemain.atTime(12, 0)); // le match de 8 h est déjà joué, mais reste au planning du jour

        assertEquals(List.of(aujourdhuiMatin.getId(), aujourdhuiSoir.getId(), plusTard.getId()),
                service.planning(ctx.gerant).stream().map(Reservation::getId).toList());
        assertEquals(List.of(hierMatin.getId(), hier.getId(), avantHier.getId()),
                service.historique(ctx.gerant).stream().map(Reservation::getId).toList(),
                "le jour le plus récent en premier, puis par heure");
        assertEquals("UC02", refus(() -> service.historique(ctx.client)));
    }

    @Test
    @DisplayName("UC04 : la réservation est enregistrée en attente de paiement, au prix calculé")
    void reserverEnregistreLaReservation() {
        Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(19, 0), 90);

        assertNotNull(r.getId());
        assertEquals(StatutReservation.EN_ATTENTE_PAIEMENT, r.getStatut());
        assertMontant("75.00", r.getPrixTotal()); // 40 DT/h x 1,5 h x 1,25 (mardi 19 h : heures pleines)
        assertEquals(List.of(r), service.reservationsDuClient(ctx.client));
    }

    @Test
    @DisplayName("RG03 : pas deux réservations actives qui se chevauchent sur un terrain")
    void rg03PasDeChevauchement() {
        Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 90);
        Utilisateur autre = ctx.nouveauClient("Omar");

        assertEquals("RG03", refus(() -> ctx.reserverPadel(autre, DEMAIN, LocalTime.of(11, 0), 90)));
        assertEquals("RG03", refus(() -> ctx.reserverPadel(autre, DEMAIN, LocalTime.of(9, 30), 90)));
        assertDoesNotThrow(() -> ctx.reserverPadel(autre, DEMAIN, LocalTime.of(11, 30), 90));

        service.annuler(ctx.client, r.getId());
        assertDoesNotThrow(() -> ctx.reserverPadel(autre, DEMAIN, LocalTime.of(10, 0), 90));
    }

    @Test
    @DisplayName("UC03 : chaque heure de début est libre (vert), déjà réservée (rouge) ou passée")
    void disponibilites() {
        ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 90); // 10 h - 11 h 30

        Map<LocalTime, Creneau.Etat> etats = service.creneaux(ctx.padel.getId(), DEMAIN).stream()
                .collect(Collectors.toMap(Creneau::heure, Creneau::etat));
        assertEquals(Creneau.Etat.LIBRE, etats.get(LocalTime.of(8, 30)));   // 8 h 30 - 10 h
        assertEquals(Creneau.Etat.RESERVE, etats.get(LocalTime.of(9, 0)));  // 9 h - 10 h 30 chevauche
        assertEquals(Creneau.Etat.RESERVE, etats.get(LocalTime.of(10, 0)));
        assertEquals(Creneau.Etat.RESERVE, etats.get(LocalTime.of(11, 0)));
        assertEquals(Creneau.Etat.LIBRE, etats.get(LocalTime.of(11, 30)));
        assertEquals(LocalTime.of(21, 30), service.creneaux(ctx.padel.getId(), DEMAIN).getLast().heure(),
                "dernier match : 21 h 30 - 23 h");
        assertEquals(Creneau.Etat.PASSE, service.creneaux(ctx.padel.getId(), Contexte.MAINTENANT.toLocalDate())
                .getFirst().etat());

        assertFalse(service.terrainLibre(ctx.padel.getId(), DEMAIN, LocalTime.of(10, 0)));
        assertTrue(service.terrainLibre(ctx.padel.getId(), DEMAIN, LocalTime.of(11, 30)));
        assertTrue(service.terrainLibre(ctx.foot.getId(), DEMAIN, LocalTime.of(10, 0)));
        assertTrue(service.terrainsDisponibles(TypeTerrain.PADEL, DEMAIN, LocalTime.of(10, 0), 90).isEmpty());
    }

    @Test
    @DisplayName("RG07 : seul le gérant encaisse, avant le match ; le paiement est enregistré")
    void rg07Encaissement() {
        Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 90);
        assertEquals("UC02", refus(() -> service.encaisser(ctx.client, r.getId())));

        Paiement p = service.encaisser(ctx.gerant, r.getId());
        assertEquals(TypePaiement.PAIEMENT, p.getType());
        assertMontant("60.00", p.getMontant());
        assertEquals(StatutReservation.PAYEE, service.trouver(r.getId()).getStatut());
    }

    @Test
    @DisplayName("UC12 : une réservation payée passe seule à « terminée » au début du match, pas une non payée")
    void finAutomatiqueDuMatch() {
        Reservation payee = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 90);
        Reservation nonPayee = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(12, 0), 90);
        Reservation plusTard = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(14, 0), 90);
        service.encaisser(ctx.gerant, payee.getId());
        service.encaisser(ctx.gerant, plusTard.getId());

        ctx.horloge.regler(DEMAIN.atTime(9, 59));
        assertTrue(service.terminerMatchsCommences().isEmpty());

        ctx.horloge.regler(DEMAIN.atTime(12, 30));
        assertEquals(List.of(payee.getId()),
                service.terminerMatchsCommences().stream().map(Reservation::getId).toList());
        assertEquals(StatutReservation.TERMINEE, service.trouver(payee.getId()).getStatut());
        assertEquals(StatutReservation.PAYEE, service.trouver(plusTard.getId()).getStatut());
        assertEquals(StatutReservation.EN_ATTENTE_PAIEMENT, service.trouver(nonPayee.getId()).getStatut());
        assertTrue(service.terminerMatchsCommences().isEmpty(), "déjà terminée : rien à refaire");

        // non payée et client absent : le gérant déclare l'absence ; une réservation terminée ne peut pas l'être
        assertDoesNotThrow(() -> service.declarerAbsence(ctx.gerant, nonPayee.getId()));
        assertEquals("ETAT", refus(() -> service.declarerAbsence(ctx.gerant, payee.getId())));
    }

    @Test
    @DisplayName("RG15 : le client modifie sa réservation non payée ; même numéro, prix recalculé, ancien créneau libéré")
    void rg15Modification() {
        Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 90);
        DemandeReservation nouvelle = new DemandeReservation(ctx.padel.getId(), DEMAIN, LocalTime.of(10, 30), 90, 2,
                2, false);

        // 10 h 30 chevauche l'ancien créneau 10 h - 11 h 30 : la réservation ne se gêne pas elle-même (RG03)
        Reservation m = service.modifier(ctx.client, r.getId(), nouvelle);

        assertEquals(r.getId(), m.getId());
        assertEquals(LocalTime.of(10, 30), m.getHeureDebut());
        assertEquals(90, m.getDuree());
        assertEquals(2, m.getNbJoueurs());
        assertTrue(m.isAvecRaquettes());
        assertEquals(2, m.getNbRaquettes());
        assertEquals(StatutReservation.EN_ATTENTE_PAIEMENT, m.getStatut());
        assertEquals(0, service.devis(ctx.client, nouvelle).prix().compareTo(m.getPrixTotal()));
        assertTrue(m.getPrixTotal().compareTo(r.getPrixTotal()) > 0, "2 raquettes à 5 DT en plus");
        assertEquals(List.of(m), service.reservationsDuClient(ctx.client));
        assertTrue(ctx.emails.pour("sami@test.tn").getLast().corps().contains("modifiée"));

        // l'ancien créneau est libéré : 9 h - 10 h 30 chevauchait 10 h - 11 h 30, pas 10 h 30 - 12 h
        assertDoesNotThrow(() -> ctx.reserverPadel(ctx.etudiant, DEMAIN, LocalTime.of(9, 0), 90));
    }

    @Test
    @DisplayName("RG15 : modification refusée si payée, commencée, d'un autre client, d'un autre sport ou créneau pris")
    void rg15ModificationRefusee() {
        Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 90);
        Reservation autre = ctx.reserverPadel(ctx.etudiant, DEMAIN, LocalTime.of(14, 0), 90);
        DemandeReservation a16h = ctx.padel(DEMAIN, LocalTime.of(16, 0), 90);

        assertEquals("RG15", refus(() -> service.modifier(ctx.etudiant, r.getId(), a16h)));
        assertEquals("RG03", refus(() -> service.modifier(ctx.client, r.getId(),
                ctx.padel(DEMAIN, LocalTime.of(14, 30), 90))));
        assertEquals("RG15", refus(() -> service.modifier(ctx.client, r.getId(),
                new DemandeReservation(ctx.foot.getId(), DEMAIN, LocalTime.of(16, 0), 90, 10, 0, false))));
        assertEquals("RG06", refus(() -> service.modifier(ctx.client, r.getId(),
                ctx.padel(DEMAIN.plusDays(20), LocalTime.of(10, 0), 90))));
        assertEquals(LocalTime.of(10, 0), service.trouver(r.getId()).getHeureDebut(), "refus : rien n'a changé");

        service.encaisser(ctx.gerant, autre.getId());
        assertEquals("RG15", refus(() -> service.modifier(ctx.etudiant, autre.getId(), a16h)));

        ctx.horloge.regler(DEMAIN.atTime(10, 0));
        assertEquals("RG15", refus(() -> service.modifier(ctx.client, r.getId(), a16h)));
    }

    @Test
    @DisplayName("RG08 : annulation sans frais si non payée, remboursement de 100 % si payée")
    void rg08Annulation() {
        Reservation nonPayee = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 90);
        assertTrue(service.annuler(ctx.client, nonPayee.getId()).isEmpty());

        Reservation payee = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(14, 0), 90);
        service.encaisser(ctx.gerant, payee.getId());
        Optional<Paiement> remboursement = service.annuler(ctx.client, payee.getId());

        assertTrue(remboursement.isPresent());
        assertEquals(TypePaiement.REMBOURSEMENT, remboursement.get().getType());
        assertMontant("60.00", remboursement.get().getMontant());
        assertFalse(remboursement.get().isRemis());
        assertEquals(1, service.remboursementsARemettre(ctx.gerant).size());

        service.marquerRemboursementRemis(ctx.gerant, remboursement.get().getId());
        assertTrue(service.remboursementsARemettre(ctx.gerant).isEmpty());
    }

    @Test
    @DisplayName("RG08 : plus d'annulation une fois le match commencé ; on n'annule que ses réservations")
    void rg08AnnulationRefusee() {
        Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 90);
        assertEquals("UC09", refus(() -> service.annuler(ctx.etudiant, r.getId())));

        ctx.horloge.regler(DEMAIN.atTime(10, 5));
        assertEquals("RG08", refus(() -> service.annuler(ctx.client, r.getId())));
    }

    @Test
    @DisplayName("RG09 : 3 absences suspendent le compte, la réactivation remet le compteur à zéro")
    void rg09SuspensionEtReactivation() {
        for (int i = 0; i < 3; i++) {
            Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10 + 2 * i, 0), 90);
            assertEquals("RG09", refus(() -> service.declarerAbsence(ctx.gerant, r.getId())));
        }
        ctx.horloge.regler(DEMAIN.atTime(15, 0));
        service.reservationsDuClient(ctx.client).forEach(r -> service.declarerAbsence(ctx.gerant, r.getId()));

        assertEquals(3, ctx.client.getNbAbsences());
        assertTrue(ctx.client.isSuspendu());
        assertEquals("RG09", refus(() -> ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(20, 0), 90)));

        ctx.app.comptes().reactiverCompte(ctx.gerant, ctx.client.getId());
        assertFalse(ctx.client.isSuspendu());
        assertEquals(0, ctx.client.getNbAbsences());
        assertDoesNotThrow(() -> ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(20, 0), 90));
    }

    @Test
    @DisplayName("RG13 : une réservation par semaine, semaines déjà prises ignorées, 14 jours pour la 1re seulement")
    void rg13Recurrence() {
        LocalDate mardi = DEMAIN;
        Utilisateur autre = ctx.nouveauClient("Omar");
        ctx.reserverPadel(autre, mardi.plusWeeks(1), LocalTime.of(20, 0), 90);

        ResultatRecurrence resultat = service.reserverRecurrent(ctx.client, ctx.padel(mardi, LocalTime.of(20, 0), 90),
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
                ctx.padel(DEMAIN, LocalTime.of(20, 0), 90), DEMAIN.plusMonths(3).plusDays(1))));
        assertEquals("RG06", refus(() -> service.reserverRecurrent(ctx.client,
                ctx.padel(DEMAIN.plusWeeks(3), LocalTime.of(20, 0), 90), DEMAIN.plusMonths(2))));
        assertTrue(ctx.app.depots().recurrences().trouverTous().isEmpty());
    }
}
