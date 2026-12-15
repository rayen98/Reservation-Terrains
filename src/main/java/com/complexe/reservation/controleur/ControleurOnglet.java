package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.Utilisateur;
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

    protected ControleurOnglet(Onglet vue, Application app, Utilisateur utilisateur) {
        this.app = app;
        this.utilisateur = utilisateur;
        vue.surAffichage(this::rafraichir);
    }

    /** Recharge les données depuis le modèle et les donne à la vue. */
    protected abstract void rafraichir();

    /** Relie un bouton de la vue à une action ; une erreur s'affiche sans planter. */
    protected static void lier(Button bouton, Runnable action) {
        bouton.setOnAction(e -> Dialogues.executer(action));
    }

    protected Map<Integer, String> nomsTerrains() {
        return app.terrains().lister().stream().collect(Collectors.toMap(Terrain::getId, Terrain::getNom));
    }
}
