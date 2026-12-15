package com.complexe.reservation;

import com.complexe.reservation.controleur.ControleurPrincipal;
import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.repository.jdbc.ConnexionBD;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.FenetrePrincipale;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Démarrage de l'interface graphique : crée le modèle, la fenêtre principale (vue) et son contrôleur.
 * Le gérant par défaut et les comptes de démonstration sont créés au premier démarrage (voir README).
 */
public class AppliFX extends javafx.application.Application {

    static final String EMAIL_GERANT = "gerant@complexe.tn";
    static final String MOT_DE_PASSE_GERANT = "gerant123";
    static final String EMAIL_ADMIN = "admin@complexe.tn";
    static final String EMAIL_USER = "user@complexe.tn";
    static final String MOT_DE_PASSE_DEMO = "1234";

    @Override
    public void start(Stage fenetre) {
        Thread.setDefaultUncaughtExceptionHandler((thread, e) -> Platform.runLater(
                () -> Dialogues.erreur("Erreur inattendue : " + e.getMessage())));

        if (!ConnexionBD.depuisConfiguration().estDisponible()) {
            Dialogues.erreur("Impossible de se connecter à la base MySQL « padel_foot5 ».\n\n"
                    + "1. Démarrez MySQL dans le panneau XAMPP.\n"
                    + "2. Importez database/schema.sql puis database/donnees.sql.\n"
                    + "3. Relancez l'application.");
            Platform.exit();
            return;
        }

        // Modèle
        Application app = Application.mysql();
        app.comptes().creerGerantSiAbsent("Complexe", "Gérant", EMAIL_GERANT, MOT_DE_PASSE_GERANT);
        // Comptes de démonstration, présents sur chaque poste après le premier lancement
        app.comptes().creerGerantSiAbsent("Admin", "Complexe", EMAIL_ADMIN, MOT_DE_PASSE_DEMO);
        app.comptes().creerClientSiAbsent("User", "Démo", EMAIL_USER, MOT_DE_PASSE_DEMO);

        // Tâches automatiques, au démarrage puis chaque minute :
        // UC12 : une réservation payée passe à « terminée » dès le début du match (plus de bouton « arrivée ») ;
        // RG10 : les listes d'attente expirent et le suivant est prévenu.
        Runnable tachesAutomatiques = () -> {
            Dialogues.silencieux(() -> app.reservations().terminerMatchsCommences());
            Dialogues.silencieux(() -> app.listeAttente().traiterExpirations());
        };
        tachesAutomatiques.run();
        Timeline chaqueMinute = new Timeline(new KeyFrame(Duration.minutes(1), e -> tachesAutomatiques.run()));
        chaqueMinute.setCycleCount(Animation.INDEFINITE);
        chaqueMinute.play();

        // Vue
        FenetrePrincipale principale = new FenetrePrincipale();
        Scene scene = new Scene(principale.racine(), 1150, 740);
        scene.getStylesheets().add(getClass().getResource("/vue/style.css").toExternalForm());
        fenetre.setTitle("Complexe Padel & Foot 5 - Réservations");
        fenetre.setScene(scene);
        fenetre.setMinWidth(900);
        fenetre.setMinHeight(600);

        // Contrôleur
        new ControleurPrincipal(app, principale).afficherVisiteur();
        fenetre.show();
    }
}
