package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.evenement.ObservateurReservation;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.Onglet;
import java.util.Map;
import java.util.stream.Collectors;
import javafx.scene.control.Button;

/**
 * Contrôleur d'un onglet : il reçoit les clics de sa vue, appelle le modèle,
 * puis donne à la vue les données à afficher. Les données sont rechargées chaque fois que l'onglet est affiché.
 */
abstract class ControleurOnglet {

    protected final Application app;
    protected final Utilisateur utilisateur;
    private final Onglet vue;
    private ObservateurReservation suivi;

    protected ControleurOnglet(Onglet vue, Application app, Utilisateur utilisateur) {
        this.app = app;
        this.utilisateur = utilisateur;
        this.vue = vue;
        vue.surAffichage(this::rafraichir);
    }

    /** Recharge les données depuis le modèle et les donne à la vue. */
    protected abstract void rafraichir();

    /**
     * Observer : l'onglet, quand il est affiché, se recharge à chaque événement publié (voir {@link EcranObservateur}).
     * Seulement pour les onglets qui affichent des données : un formulaire en cours de saisie ne doit pas être effacé.
     */
    protected final void suivreLesEvenements() {
        suivi = new EcranObservateur(vue, this::rafraichir);
        app.publicateur().abonner(suivi);
    }

    /** À la déconnexion : l'onglet n'écoute plus les événements. */
    final void fermer() {
        if (suivi != null) {
            app.publicateur().desabonner(suivi);
        }
    }

    /** Relie un bouton de la vue à une action ; une erreur s'affiche sans planter. */
    protected static void lier(Button bouton, Runnable action) {
        bouton.setOnAction(e -> Dialogues.executer(action));
    }

    protected Map<Integer, String> nomsTerrains() {
        return app.terrains().lister().stream().collect(Collectors.toMap(Terrain::getId, Terrain::getNom));
    }
}
