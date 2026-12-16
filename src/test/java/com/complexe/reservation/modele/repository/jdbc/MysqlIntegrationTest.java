package com.complexe.reservation.modele.repository.jdbc;

import static com.complexe.reservation.support.Contexte.assertMontant;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.InscriptionAttente;
import com.complexe.reservation.modele.Profil;
import com.complexe.reservation.modele.Recurrence;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutAttente;
import com.complexe.reservation.modele.StatutReservation;
import com.complexe.reservation.modele.TarifSaisonnier;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.repository.ListeAttenteRepository;
import com.complexe.reservation.modele.service.DemandeReservation;
import com.complexe.reservation.modele.service.ResultatRecurrence;
import com.complexe.reservation.support.EnvoyeurEmailMemoire;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * ENF09 : vérifie les repositories JDBC sur la vraie base MySQL de XAMPP (padel_foot5).
 * Ignoré si la base n'est pas joignable. Les données créées sont supprimées à la fin.
 */
class MysqlIntegrationTest {

    private final ConnexionBD bd = ConnexionBD.depuisConfiguration();
    private final String jeton = "it" + System.nanoTime();
    private Application app;
    private Terrain terrain;

    @BeforeEach
    void preparer() {
        assumeTrue(bd.estDisponible(), "Base MySQL indisponible : démarrer MySQL dans XAMPP et importer schema.sql");
        new MiseAJourBase(bd).appliquer(); // comme au démarrage de l'application
        app = new Application(Application.Depots.mysql(bd), new EnvoyeurEmailMemoire(), Clock.systemDefaultZone());
    }

    @Test
    @DisplayName("Cycle complet en base : compte, réservation, paiement, annulation, récurrence, journal")
    void cycleCompletEnBase() {
        Utilisateur gerant = app.comptes().creerGerantSiAbsent(jeton, "Gérant", jeton + "-g@test.tn", "secret");
        Utilisateur client = app.comptes().creerCompte(jeton, "Client", jeton + "@test.tn", "0", "secret",
                Profil.ETUDIANT);
        terrain = app.terrains().ajouter(gerant, "Terrain " + jeton, TypeTerrain.PADEL, LocalTime.of(8, 0),
                LocalTime.of(23, 0), new BigDecimal("40"), new BigDecimal("5"));

        Utilisateur connecte = app.comptes().seConnecter(jeton + "@test.tn", "secret");
        assertEquals(Profil.ETUDIANT, connecte.getProfil());

        LocalDate demain = LocalDate.now().plusDays(1);
        Reservation r = app.reservations().reserver(connecte,
                new DemandeReservation(terrain.getId(), demain, LocalTime.of(10, 0), 90, 4, 3, false));

        Reservation relue = app.reservations().trouver(r.getId());
        assertEquals(StatutReservation.EN_ATTENTE_PAIEMENT, relue.getStatut());
        assertEquals(demain, relue.getDate());
        assertEquals(LocalTime.of(10, 0), relue.getHeureDebut());
        assertTrue(relue.isAvecRaquettes());
        assertEquals(3, relue.getNbRaquettes());
        assertEquals(TypeTerrain.PADEL, relue.getTypeTerrain());
        assertEquals(0, r.getPrixTotal().compareTo(relue.getPrixTotal()));

        app.reservations().encaisser(gerant, r.getId());
        assertEquals(StatutReservation.PAYEE, app.reservations().trouver(r.getId()).getStatut());

        assertTrue(app.reservations().annuler(connecte, r.getId()).isPresent());
        assertEquals(StatutReservation.ANNULEE, app.reservations().trouver(r.getId()).getStatut());
        assertTrue(app.reservations().remboursementsARemettre(gerant).stream()
                .anyMatch(p -> p.getReservationId() == r.getId()));

        ResultatRecurrence recurrence = app.reservations().reserverRecurrent(connecte,
                new DemandeReservation(terrain.getId(), demain, LocalTime.of(12, 0), 90, 2, 0, false),
                demain.plusWeeks(2));
        assertEquals(3, recurrence.creees().size());
        Recurrence relueRecurrence = app.depots().recurrences().trouverParId(recurrence.recurrence().getId()).orElseThrow();
        assertEquals(demain.getDayOfWeek(), relueRecurrence.getJourSemaine());
        assertFalse(relueRecurrence.isAbonnement());

        List<Reservation> abonnement = app.reservations().souscrireAbonnement(connecte,
                new DemandeReservation(terrain.getId(), demain, LocalTime.of(16, 0), 90, 2, 0, false));
        assertTrue(app.depots().recurrences().trouverParId(abonnement.getFirst().getRecurrenceId()).orElseThrow()
                .isAbonnement());
        assertEquals(4, app.reservations().encaisser(gerant, abonnement.getLast().getId()).size());
        assertEquals(demain.plusWeeks(4).minusDays(1), app.comptes().trouver(client.getId()).getDateFinAbonnement());

        assertFalse(app.depots().notifications().trouverParDestinataire(connecte.getId()).isEmpty());
        assertTrue(app.depots().notifications().trouverPourGerants().stream()
                .anyMatch(n -> n.getMessage().contains(jeton)));
    }

    @Test
    @DisplayName("Liste d'attente et tarif saisonnier : lecture et mise à jour en base")
    void listeAttenteEtTarifSaisonnier() {
        Utilisateur client = app.comptes().creerCompte(jeton, "Client", jeton + "@test.tn", null, "secret", null);
        ListeAttenteRepository attente = app.depots().listeAttente();
        LocalDateTime maintenant = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        LocalDate date = LocalDate.now().plusDays(2);

        InscriptionAttente inscription = attente.sauvegarder(new InscriptionAttente(null, client.getId(),
                TypeTerrain.FOOT5, date, LocalTime.of(18, 0), 90, maintenant, null, StatutAttente.EN_ATTENTE));
        inscription.prevenir(maintenant);
        attente.sauvegarder(inscription);

        InscriptionAttente relue = attente.trouverActivesParJour(TypeTerrain.FOOT5, date).stream()
                .filter(i -> i.getId().equals(inscription.getId())).findFirst().orElseThrow();
        assertEquals(StatutAttente.PREVENU, relue.getStatut());
        assertEquals(maintenant, relue.getDateNotification());

        TarifSaisonnier tarif = app.tarifs().ajouterTarifSaisonnier(app.comptes().creerGerantSiAbsent(jeton, "G",
                jeton + "-g@test.tn", "secret"), jeton, LocalDate.of(2099, 1, 1), LocalDate.of(2099, 1, 31),
                new BigDecimal("-12.5"));
        TarifSaisonnier actif = app.depots().tarifsSaisonniers().trouverActif(LocalDate.of(2099, 1, 15)).orElseThrow();
        assertEquals(tarif.getId(), actif.getId());
        assertMontant("-12.5", actif.getPourcentage());
    }

    @AfterEach
    void nettoyer() throws SQLException {
        if (app == null) {
            return;
        }
        try (Connection c = bd.ouvrir()) {
            String clients = "(SELECT id FROM (SELECT id FROM utilisateur WHERE email LIKE ?) AS u)";
            executer(c, "DELETE FROM notification WHERE utilisateur_id IN " + clients, jeton + "%");
            executer(c, "DELETE FROM notification WHERE utilisateur_id IS NULL AND message LIKE ?", "%" + jeton + "%");
            executer(c, "DELETE FROM paiement WHERE reservation_id IN (SELECT id FROM reservation WHERE client_id IN "
                    + clients + ")", jeton + "%");
            executer(c, "DELETE FROM reservation WHERE client_id IN " + clients, jeton + "%");
            executer(c, "DELETE FROM recurrence WHERE client_id IN " + clients, jeton + "%");
            executer(c, "DELETE FROM liste_attente WHERE client_id IN " + clients, jeton + "%");
            executer(c, "DELETE FROM utilisateur WHERE email LIKE ?", jeton + "%");
            executer(c, "DELETE FROM terrain WHERE nom = ?", "Terrain " + jeton);
            executer(c, "DELETE FROM tarif_saisonnier WHERE nom = ?", jeton);
        }
    }

    private static void executer(Connection c, String sql, String parametre) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, parametre);
            ps.executeUpdate();
        }
    }
}
