package com.complexe.reservation.vue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.complexe.reservation.controleur.ControleurClient;
import com.complexe.reservation.controleur.ControleurGerant;
import com.complexe.reservation.controleur.ControleurVisiteur;
import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Profil;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.service.DemandeReservation;
import com.complexe.reservation.modele.util.Format;
import com.complexe.reservation.support.EnvoyeurEmailMemoire;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Construit les vrais écrans JavaFX (sans les afficher), ouvre chaque onglet et appuie sur les boutons
 * d'une réservation complète. Vérifie qu'aucun écran ne provoque d'erreur.
 */
class InterfaceTest {

    private static boolean javafxDisponible;

    private final List<String> erreurs = new ArrayList<>();
    private final List<String> infos = new ArrayList<>();
    private Application app;
    private Utilisateur gerant;
    private Utilisateur client;

    @BeforeAll
    static void demarrerJavaFx() {
        try {
            Platform.startup(() -> {
            });
            javafxDisponible = true;
        } catch (IllegalStateException dejaDemarre) {
            javafxDisponible = true;
        } catch (RuntimeException | UnsatisfiedLinkError e) {
            javafxDisponible = false;
        }
    }

    @BeforeEach
    void preparer() {
        assumeTrue(javafxDisponible, "JavaFX indisponible sur cette machine");
        Dialogues.afficheurErreur = erreurs::add;
        Dialogues.afficheurInfo = infos::add;
        Dialogues.confirmation = question -> true;

        app = Application.enMemoire(new EnvoyeurEmailMemoire(), Clock.systemDefaultZone());
        gerant = app.comptes().creerGerantSiAbsent("Admin", "Gérant", "gerant@gmail.com", "admin123");
        client = app.comptes().creerCompte("Ben Ali", "Sami", "sami@test.tn", null, "secret", Profil.NORMAL);
        app.terrains().ajouter(gerant, "Terrain Padel A", TypeTerrain.PADEL, LocalTime.of(8, 0), LocalTime.of(23, 0),
                new BigDecimal("40"), new BigDecimal("5"));
        app.terrains().ajouter(gerant, "Foot 5 A", TypeTerrain.FOOT5, LocalTime.of(8, 0), LocalTime.of(23, 0),
                new BigDecimal("80"), new BigDecimal("20"));
    }

    @Test
    @DisplayName("Espace visiteur : disponibilités et tarifs s'affichent")
    void espaceVisiteur() throws Exception {
        surFx(() -> new ControleurVisiteur(app).vue());
        assertEquals(List.of(), erreurs);
    }

    @Test
    @DisplayName("Espace client : réserver via les boutons, puis voir la réservation dans ses onglets")
    void espaceClient() throws Exception {
        surFx(() -> {
            TabPane onglets = (TabPane) new ControleurClient(app, client, () -> { }).vue();
            ouvrirTous(onglets);
            Tab reserver = onglets.getTabs().getFirst();
            noeud(reserver, DatePicker.class).setValue(LocalDate.now().plusDays(1));
            creneau(reserver, TypeTerrain.PADEL, LocalTime.of(18, 0)).fire();
            bouton(reserver, "Confirmer la réservation").fire();
            ouvrirTous(onglets);
        });

        assertEquals(List.of(), erreurs);
        assertTrue(infos.getFirst().startsWith("Réservation n°1 enregistrée"), infos.toString());
        assertEquals(1, app.reservations().reservationsDuClient(client).size());
    }

    @Test
    @DisplayName("Espace gérant : tous les onglets s'ouvrent sans erreur")
    void espaceGerant() throws Exception {
        surFx(() -> ouvrirTous((TabPane) new ControleurGerant(app, gerant).vue()));
        assertEquals(List.of(), erreurs);
    }

    @Test
    @DisplayName("Statistiques : ce mois-ci, une année au choix (mois par mois) ou depuis l'ouverture ; plus par jours")
    void statistiquesParMoisAnneeEtDepuisOuverture() throws Exception {
        int padel = app.terrains().lister().getFirst().getId();
        app.reservations().reserver(client, new DemandeReservation(padel, LocalDate.now().plusDays(1),
                LocalTime.of(10, 0), 90, 4, 0, false));

        surFx(() -> {
            TabPane onglets = (TabPane) new ControleurGerant(app, gerant).vue();
            Tab stats = onglets.getTabs().stream().filter(t -> t.getText().equals("Statistiques")).findFirst()
                    .orElseThrow();
            onglets.getSelectionModel().select(stats);
            assertTrue(noeuds(stats.getContent()).noneMatch(n -> n instanceof DatePicker), "plus de choix par jours");
            assertTrue(noeuds(stats.getContent()).noneMatch(n -> n instanceof ComboBox), "pas de choix du mois");
            Spinner<?> annee = noeud(stats, Spinner.class);
            TableView<?> detail = noeud(stats, TableView.class);
            assertFalse(annee.isVisible(), "ce mois-ci : ni mois ni année à choisir");
            assertFalse(detail.isVisible(), "pas de détail pour un mois");
            assertTrue(noeuds(stats.getContent()).anyMatch(n -> n instanceof Label l
                    && l.getText().equals("Ce mois-ci : " + Format.mois(YearMonth.now()))));

            bouton(stats, ToggleButton.class, "Année").fire();
            assertTrue(annee.isVisible(), "l'année se choisit");
            assertEquals(12, detail.getItems().size(), "une ligne par mois");

            bouton(stats, ToggleButton.class, "Depuis l'ouverture").fire();
            assertFalse(annee.isVisible());
            assertTrue(detail.isVisible());
            assertTrue(noeuds(stats.getContent()).anyMatch(n -> n instanceof Label l
                    && l.getText().startsWith("Depuis l'ouverture : du ")));
        });
        assertEquals(List.of(), erreurs);
    }

    @Test
    @DisplayName("Observer : les statistiques à l'écran se mettent à jour seules après un paiement, plus après la déconnexion")
    void statistiquesSuiventLesEvenements() throws Exception {
        int padel = app.terrains().lister().getFirst().getId();
        Reservation premier = app.reservations().reserver(client, new DemandeReservation(padel,
                LocalDate.now().plusDays(1), LocalTime.of(10, 0), 90, 4, 0, false));
        Reservation second = app.reservations().reserver(client, new DemandeReservation(padel,
                LocalDate.now().plusDays(1), LocalTime.of(14, 0), 90, 4, 0, false));
        AtomicReference<ControleurGerant> espace = new AtomicReference<>();
        AtomicReference<Tab> stats = new AtomicReference<>();
        surFx(() -> {
            espace.set(new ControleurGerant(app, gerant));
            TabPane onglets = (TabPane) espace.get().vue();
            stats.set(onglets.getTabs().stream().filter(t -> t.getText().equals("Statistiques")).findFirst()
                    .orElseThrow());
            onglets.getSelectionModel().select(stats.get());
        });
        assertEquals(Format.montant(BigDecimal.ZERO), chiffreAffaires(stats.get()));

        surFx(() -> app.reservations().encaisser(gerant, premier.getId()));
        surFx(() -> { }); // laisse passer la mise à jour demandée par l'observateur
        assertEquals(Format.montant(premier.getPrixTotal()), chiffreAffaires(stats.get()),
                "le chiffre d'affaires change sans rouvrir l'onglet");

        surFx(() -> espace.get().fermer()); // déconnexion
        surFx(() -> app.reservations().encaisser(gerant, second.getId()));
        surFx(() -> { });
        assertEquals(Format.montant(premier.getPrixTotal()), chiffreAffaires(stats.get()),
                "après la déconnexion, l'écran n'écoute plus");
        assertEquals(List.of(), erreurs);
    }

    private static String chiffreAffaires(Tab stats) {
        return noeuds(stats.getContent())
                .filter(n -> n instanceof Label l && l.getStyleClass().contains("chiffre"))
                .map(n -> ((Label) n).getText())
                .reduce((premier, dernier) -> dernier) // la dernière carte est le chiffre d'affaires
                .orElseThrow();
    }

    @Test
    @DisplayName("Clients : le gérant a un bouton pour créer le compte d'un client")
    void gerantCreeUnClient() throws Exception {
        surFx(() -> {
            TabPane onglets = (TabPane) new ControleurGerant(app, gerant).vue();
            Tab clients = onglets.getTabs().stream().filter(t -> t.getText().equals("Clients")).findFirst()
                    .orElseThrow();
            onglets.getSelectionModel().select(clients);
            assertFalse(bouton(clients, "Créer un compte client").isDisabled());
            bouton(clients, ToggleButton.class, "Tous les clients (1)").fire(); // les filtres partagés marchent
        });
        assertEquals(List.of(), erreurs);
    }

    @Test
    @DisplayName("Planning : toutes les réservations dans un seul tableau, par date ; aller à une date tapée")
    void planningToutesLesReservations() throws Exception {
        LocalDate demain = LocalDate.now().plusDays(1);
        LocalDate dans3Jours = LocalDate.now().plusDays(3);
        int padel = app.terrains().lister().getFirst().getId();
        int foot = app.terrains().lister().getLast().getId();
        app.reservations().reserver(client, new DemandeReservation(padel, dans3Jours, LocalTime.of(10, 30), 90, 4, 0,
                false));
        app.reservations().reserver(client, new DemandeReservation(foot, demain, LocalTime.of(18, 0), 90, 10, 0,
                false));
        app.reservations().reserver(client, new DemandeReservation(padel, demain, LocalTime.of(14, 0), 90, 4, 0,
                false));

        surFx(() -> {
            TabPane onglets = (TabPane) new ControleurGerant(app, gerant).vue();
            new Scene(onglets, 1150, 740);
            onglets.applyCss(); // crée le champ texte du calendrier, comme dans la vraie fenêtre
            onglets.layout();
            Tab planning = onglets.getTabs().getFirst();
            DatePicker jour = noeud(planning, DatePicker.class);
            @SuppressWarnings("unchecked")
            TableView<Reservation> table = noeud(planning, TableView.class);

            // Un seul tableau, trié par date puis heure, sans flèches jour par jour.
            assertEquals(List.of(demain, demain, dans3Jours),
                    table.getItems().stream().map(Reservation::getDate).toList());
            assertEquals(LocalTime.of(14, 0), table.getItems().getFirst().getHeureDebut());
            assertTrue(noeuds(planning.getContent())
                    .noneMatch(n -> n instanceof Button b && (b.getText().equals("▶") || b.getText().equals("◀"))));

            // La date tapée au clavier puis « Aller » ; un jour sans réservation est signalé.
            jour.getEditor().setText(Saisie.date(dans3Jours).getConverter().toString(dans3Jours));
            bouton(planning, "Aller").fire();
            assertEquals(dans3Jours, jour.getValue());
            LocalDate apres = dans3Jours.plusDays(10);
            jour.getEditor().setText(Saisie.date(apres).getConverter().toString(apres));
            bouton(planning, "Aller").fire();
            bouton(planning, "Aujourd'hui").fire();
            assertEquals(LocalDate.now(), jour.getValue());

            // « À venir » / « Historique » : le nombre de réservations est écrit sur chaque bouton.
            bouton(planning, ToggleButton.class, "À venir (3)");
            bouton(planning, ToggleButton.class, "Historique (0)").fire();
            assertEquals(0, table.getItems().size());
            bouton(planning, ToggleButton.class, "À venir (3)").fire();
            assertEquals(3, table.getItems().size());
        });
        assertEquals(List.of(), erreurs);
        assertEquals(1, infos.size(), infos.toString());
        assertTrue(infos.getFirst().startsWith("Aucune réservation à partir du"), infos.toString());
    }

    @Test
    @DisplayName("RG15 : « Modifier » demande une sélection et refuse une réservation payée sans ouvrir la fenêtre")
    void modifierReservationPayeeRefusee() throws Exception {
        int terrainId = app.terrains().lister().getFirst().getId();
        int id = app.reservations().reserver(client, new DemandeReservation(terrainId, LocalDate.now().plusDays(1),
                LocalTime.of(18, 0), 90, 4, 0, false)).getId();
        app.reservations().encaisser(gerant, id);

        surFx(() -> {
            TabPane onglets = (TabPane) new ControleurClient(app, client, () -> { }).vue();
            Tab mesReservations = onglets.getTabs().stream().filter(t -> t.getText().equals("Mes réservations"))
                    .findFirst().orElseThrow();
            onglets.getSelectionModel().select(mesReservations);
            bouton(mesReservations, "Modifier la réservation sélectionnée").fire();
            noeud(mesReservations, TableView.class).getSelectionModel().select(0);
            bouton(mesReservations, "Modifier la réservation sélectionnée").fire();
        });

        assertTrue(infos.getFirst().startsWith("Sélectionnez d'abord"), infos.toString());
        assertEquals(1, erreurs.size(), erreurs.toString());
        assertTrue(erreurs.getFirst().startsWith("Une réservation payée ne peut plus être modifiée"), erreurs.toString());
    }

    @Test
    @DisplayName("UC12 automatisé : le planning n'a plus de bouton « Enregistrer l'arrivée »")
    void planningSansBoutonArrivee() throws Exception {
        surFx(() -> {
            Tab planning = ((TabPane) new ControleurGerant(app, gerant).vue()).getTabs().getFirst();
            bouton(planning, "Encaisser (espèces)");
            assertTrue(noeuds(planning.getContent())
                    .noneMatch(n -> n instanceof Button b && b.getText().contains("arrivée")));
        });
        assertEquals(List.of(), erreurs);
    }

    @Test
    @DisplayName("ENF07 : une saisie invalide est refusée avec un message, sans planter")
    void saisieInvalide() throws Exception {
        surFx(() -> {
            TabPane onglets = (TabPane) new ControleurGerant(app, gerant).vue();
            Tab terrains = onglets.getTabs().stream().filter(t -> t.getText().startsWith("Terrains")).findFirst()
                    .orElseThrow();
            bouton(terrains, "Ajouter comme nouveau terrain").fire(); // champs vides
        });
        assertEquals(1, erreurs.size());
        assertTrue(erreurs.getFirst().startsWith("Nombre invalide"), erreurs.toString());
    }

    @Test
    @DisplayName("Accueil : un bloc par terrain (sans case vide), ni type ni durée à choisir, bouton des tarifs")
    void accueilDynamique() throws Exception {
        surFx(() -> {
            Node accueil = new ControleurVisiteur(app).vue();
            assertEquals(2, noeuds(accueil).filter(n -> n.getStyleClass().contains("carte-terrain")).count());
            assertTrue(noeuds(accueil).noneMatch(n -> n instanceof ComboBox), "plus de liste Type ni Durée");
            assertTrue(noeuds(accueil).anyMatch(n -> n instanceof Button b && b.getText().equals("Découvrir nos tarifs")));
            assertTrue(noeuds(accueil).anyMatch(n -> n.getStyleClass().contains("pastille-libre")));
        });
        assertEquals(List.of(), erreurs);
    }

    @Test
    @DisplayName("Accueil : ◀ / ▶ changent le jour affiché ; pas avant aujourd'hui")
    void accueilJourPrecedentSuivant() throws Exception {
        LocalDate aujourdhui = LocalDate.now();
        surFx(() -> {
            Node accueil = new ControleurVisiteur(app).vue();
            DatePicker date = noeuds(accueil).filter(DatePicker.class::isInstance).map(DatePicker.class::cast)
                    .findFirst().orElseThrow();
            Button precedent = boutonDans(accueil, "◀");
            assertTrue(precedent.isDisabled(), "on ne recule pas avant aujourd'hui");

            boutonDans(accueil, "▶").fire();
            assertEquals(aujourdhui.plusDays(1), date.getValue());
            assertTrue(noeuds(accueil).anyMatch(n -> n instanceof Label l
                    && l.getText().equals("Le " + Format.date(aujourdhui.plusDays(1)))),
                    "les disponibilités du lendemain s'affichent");
            precedent.fire();
            assertEquals(aujourdhui, date.getValue());
        });
        assertEquals(List.of(), erreurs);
    }

    private static Button boutonDans(Node racine, String texte) {
        return noeuds(racine).filter(n -> n instanceof Button b && texte.equals(b.getText())).map(Button.class::cast)
                .findFirst().orElseThrow(() -> new AssertionError("Bouton introuvable : " + texte));
    }

    @Test
    @DisplayName("Réserver : seulement la date ; chaque terrain montre ses heures en vert / rouge, un clic choisit")
    void reserverParDateSeulement() throws Exception {
        LocalDate demain = LocalDate.now().plusDays(1);
        int padelId = app.terrains().lister().getFirst().getId();
        app.reservations().reserver(client, new DemandeReservation(padelId, demain, LocalTime.of(18, 0), 90, 4, 0,
                false));

        surFx(() -> {
            TabPane onglets = (TabPane) new ControleurClient(app, client, () -> { }).vue();
            Tab reserver = onglets.getTabs().getFirst();
            assertTrue(noeuds(reserver.getContent()).noneMatch(n -> n instanceof ComboBox), "plus de liste Heure");
            noeud(reserver, DatePicker.class).setValue(demain); // changer la date suffit

            ToggleButton padel18h = creneau(reserver, TypeTerrain.PADEL, LocalTime.of(18, 0));
            ToggleButton foot18h = creneau(reserver, TypeTerrain.FOOT5, LocalTime.of(18, 0));
            assertTrue(padel18h.getStyleClass().contains("creneau-reserve"), "padel déjà réservé : rouge");
            assertTrue(foot18h.getStyleClass().contains("creneau-libre"), "foot libre : vert");
            assertTrue(creneau(reserver, TypeTerrain.PADEL, LocalTime.of(20, 0)).getStyleClass()
                    .contains("creneau-libre"));

            // Heure rouge : pas de confirmation ; c'est le seul padel, la liste d'attente est proposée.
            padel18h.fire();
            assertTrue(bouton(reserver, "Confirmer la réservation").isDisabled());
            assertTrue(bouton(reserver, "M'inscrire en liste d'attente (Padel, 18:00)").isVisible());

            foot18h.fire();
            bouton(reserver, "Confirmer la réservation").fire();
            assertTrue(creneau(reserver, TypeTerrain.FOOT5, LocalTime.of(18, 0)).getStyleClass()
                    .contains("creneau-reserve"), "l'heure réservée passe en rouge");
        });

        assertEquals(List.of(), erreurs);
        Reservation derniere = app.reservations().reservationsDuClient(client).getLast();
        assertEquals(10, derniere.getNbJoueurs());
        assertEquals(LocalTime.of(18, 0), derniere.getHeureDebut());
        assertEquals(demain, derniere.getDate());
    }

    @Test
    @DisplayName("Réserver : ◀ / ▶ changent la date d'un jour ; pas avant aujourd'hui ni après la limite de 14 jours")
    void reserverJourPrecedentSuivant() throws Exception {
        surFx(() -> {
            TabPane onglets = (TabPane) new ControleurClient(app, client, () -> { }).vue();
            Tab reserver = onglets.getTabs().getFirst();
            onglets.getSelectionModel().select(reserver);
            DatePicker date = noeud(reserver, DatePicker.class);
            Button precedent = bouton(reserver, "◀");
            Button suivant = bouton(reserver, "▶");
            LocalDate aujourdhui = LocalDate.now();

            date.setValue(aujourdhui);
            assertTrue(precedent.isDisabled(), "on ne recule pas avant aujourd'hui");
            suivant.fire();
            assertEquals(aujourdhui.plusDays(1), date.getValue());
            suivant.fire();
            assertEquals(aujourdhui.plusDays(2), date.getValue());
            precedent.fire();
            assertEquals(aujourdhui.plusDays(1), date.getValue());
            assertTrue(noeuds(reserver.getContent()).anyMatch(n -> n.getStyleClass().contains("creneau-libre")),
                    "les heures du nouveau jour s'affichent");

            date.setValue(aujourdhui.plusDays(Reservation.JOURS_RESERVATION_MAX));
            assertTrue(suivant.isDisabled(), "pas au-delà de la limite de réservation");
            assertTrue(!precedent.isDisabled());
        });
        assertEquals(List.of(), erreurs);
    }

    @Test
    @DisplayName("Réserver : « M'abonner » réserve l'heure choisie 4 semaines ; « Mon compte » montre le mois à payer")
    void abonnementDepuisReserver() throws Exception {
        surFx(() -> {
            TabPane onglets = (TabPane) new ControleurClient(app, client, () -> { }).vue();
            Tab reserver = onglets.getTabs().getFirst();
            noeud(reserver, DatePicker.class).setValue(LocalDate.now().plusDays(1));
            Button abonner = bouton(reserver, "M'abonner : ce créneau chaque semaine pendant 4 semaines (-20 %)");
            assertTrue(abonner.isDisabled(), "il faut d'abord choisir une heure libre");

            creneau(reserver, TypeTerrain.PADEL, LocalTime.of(10, 0)).fire();
            abonner.fire();
            ouvrirTous(onglets);
            Tab compte = onglets.getTabs().stream().filter(t -> t.getText().equals("Mon compte")).findFirst()
                    .orElseThrow();
            assertTrue(noeuds(compte.getContent()).anyMatch(n -> n instanceof Label l
                    && l.getText().contains("en attente de paiement")), "le mois à payer est affiché");
        });

        assertEquals(List.of(), erreurs);
        assertTrue(infos.getFirst().startsWith("Abonnement réservé"), infos.toString());
        assertEquals(4, app.reservations().abonnementAPayer(client).size());
    }

    /** Bouton d'une heure de début sur le terrain du type donné, dans l'onglet Réserver. */
    private static ToggleButton creneau(Tab reserver, TypeTerrain type, LocalTime heure) {
        return noeuds(reserver.getContent())
                .filter(n -> n instanceof ToggleButton b && b.getUserData() instanceof OngletReserver.CreneauChoisi c
                        && c.terrain().getType() == type && c.heure().equals(heure))
                .map(ToggleButton.class::cast)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Heure introuvable : " + type + " " + heure));
    }

    @Test
    @DisplayName("Client : onglet « Notifications », et « Mon compte » enregistre les nouvelles informations")
    void notificationsEtMonCompte() throws Exception {
        surFx(() -> {
            TabPane onglets = (TabPane) new ControleurClient(app, client, () -> { }).vue();
            assertTrue(onglets.getTabs().stream().anyMatch(t -> t.getText().equals("Notifications")));
            assertTrue(onglets.getTabs().stream().noneMatch(t -> t.getText().equals("Messages")));
            Tab compte = onglets.getTabs().stream().filter(t -> t.getText().equals("Mon compte")).findFirst()
                    .orElseThrow();
            onglets.getSelectionModel().select(compte);
            TextField nom = noeud(compte, TextField.class);
            nom.setText("Ben Salah");
            bouton(compte, "Enregistrer mes informations").fire();
        });

        assertEquals(List.of(), erreurs);
        assertEquals("Ben Salah", app.comptes().trouver(client.getId()).getNom());
        assertEquals("Ben Salah", client.getNom(), "la session voit le nouveau nom");
    }

    @Test
    @DisplayName("Gérant : onglet « Clients » avec filtres actifs / suspendus, suspendre puis réactiver")
    void gerantListeDesClients() throws Exception {
        app.comptes().creerCompte("Trabelsi", "Lina", "lina@test.tn", null, "secret", Profil.ETUDIANT);
        surFx(() -> {
            TabPane onglets = (TabPane) new ControleurGerant(app, gerant).vue();
            Tab clients = onglets.getTabs().stream().filter(t -> t.getText().equals("Clients")).findFirst()
                    .orElseThrow();
            onglets.getSelectionModel().select(clients);
            @SuppressWarnings("unchecked")
            TableView<Utilisateur> table = noeud(clients, TableView.class);
            assertEquals(2, table.getItems().size());
            assertEquals("Comptes suspendus (0)", bouton(clients, ToggleButton.class, "Comptes suspendus (0)")
                    .getText());

            table.getSelectionModel().select(0);
            bouton(clients, "Suspendre").fire();
            bouton(clients, ToggleButton.class, "Comptes suspendus (1)").fire();
            assertEquals(1, table.getItems().size());
            assertEquals("Sami Ben Ali", table.getItems().getFirst().nomComplet());

            table.getSelectionModel().select(0);
            bouton(clients, "Réactiver").fire();
            assertEquals(0, table.getItems().size());
            bouton(clients, ToggleButton.class, "Gérants (1)").fire();
            assertEquals(List.of(gerant.getId()), table.getItems().stream().map(Utilisateur::getId).toList());
            table.getSelectionModel().select(0);
            assertTrue(bouton(clients, "Modifier le compte").isDisabled(), "un gérant ne se modifie pas ici");
        });

        assertEquals(List.of(), erreurs);
        assertTrue(app.comptes().comptesSuspendus(gerant).isEmpty());
    }

    private static <B extends javafx.scene.control.ButtonBase> B bouton(Tab tab, Class<B> type, String texte) {
        return noeuds(tab.getContent())
                .filter(n -> type.isInstance(n) && texte.equals(type.cast(n).getText()))
                .map(type::cast)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Bouton introuvable : " + texte));
    }

    private static void ouvrirTous(TabPane onglets) {
        for (Tab tab : onglets.getTabs()) {
            onglets.getSelectionModel().select(tab);
        }
    }

    private static <T extends Node> T noeud(Tab tab, Class<T> type) {
        return noeuds(tab.getContent()).filter(type::isInstance).map(type::cast).findFirst()
                .orElseThrow(() -> new AssertionError("Élément introuvable : " + type.getSimpleName()));
    }

    private static Button bouton(Tab tab, String texte) {
        return noeuds(tab.getContent())
                .filter(n -> n instanceof Button b && texte.equals(b.getText()))
                .map(Button.class::cast)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Bouton introuvable : " + texte));
    }

    private static Stream<Node> noeuds(Node racine) {
        Stream<Node> enfants = Stream.empty();
        if (racine instanceof ScrollPane defilement && defilement.getContent() != null) {
            enfants = noeuds(defilement.getContent());
        } else if (racine instanceof Parent parent) {
            enfants = parent.getChildrenUnmodifiable().stream().flatMap(InterfaceTest::noeuds);
        }
        return Stream.concat(Stream.of(racine), enfants);
    }

    private static void surFx(Runnable action) throws Exception {
        CountDownLatch fini = new CountDownLatch(1);
        AtomicReference<Throwable> echec = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable t) {
                echec.set(t);
            } finally {
                fini.countDown();
            }
        });
        assertTrue(fini.await(30, TimeUnit.SECONDS), "délai dépassé sur le thread JavaFX");
        if (echec.get() != null) {
            throw new AssertionError(echec.get());
        }
    }
}
