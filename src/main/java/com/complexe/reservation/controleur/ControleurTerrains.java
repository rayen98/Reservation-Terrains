package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.OngletTerrains;
import com.complexe.reservation.vue.Saisie;
import java.time.LocalTime;

/** UC14 Gérer les terrains et UC15 Gérer les tarifs et les options (prix de l'heure et de l'option). */
public final class ControleurTerrains extends ControleurOnglet {

    private final OngletTerrains vue;

    public ControleurTerrains(OngletTerrains vue, Application app, Utilisateur gerant) {
        super(vue, app, gerant);
        this.vue = vue;
        lier(vue.boutonModifier(), this::modifier);
        lier(vue.boutonAjouter(), this::ajouter);
        lier(vue.boutonBasculer(), this::basculer);
    }

    @Override
    protected void rafraichir() {
        vue.afficher(app.terrains().lister());
    }

    private Terrain selection() {
        Terrain t = vue.selection();
        if (t == null) {
            throw new RegleMetierException("SAISIE", "Sélectionnez d'abord un terrain dans la liste");
        }
        return t;
    }

    private void ajouter() {
        Terrain t = app.terrains().ajouter(utilisateur, vue.champNom().getText(),
                Saisie.valeur(vue.champType(), "Type"),
                Saisie.valeur(vue.champOuverture(), "Ouverture"), Saisie.valeur(vue.champFermeture(), "Fermeture"),
                Saisie.montant(vue.champPrixBase(), "Prix de l'heure"),
                Saisie.montant(vue.champPrixOption(), "Prix option"));
        Dialogues.info("Terrain « " + t.getNom() + " » ajouté.");
        rafraichir();
    }

    private void modifier() {
        Terrain t = selection();
        String nom = vue.champNom().getText();
        if (Saisie.valeur(vue.champType(), "Type") != t.getType()) {
            throw new RegleMetierException("UC14", "Le type d'un terrain existant ne peut pas être modifié");
        }
        // Toutes les saisies sont vérifiées avant la première modification, pour ne rien enregistrer à moitié.
        var prix = Saisie.montant(vue.champPrixBase(), "Prix de l'heure");
        var option = Saisie.montant(vue.champPrixOption(), "Prix option");
        LocalTime debut = Saisie.valeur(vue.champOuverture(), "Ouverture");
        LocalTime finJournee = Saisie.valeur(vue.champFermeture(), "Fermeture");
        new Terrain(t.getId(), nom, t.getType(), debut, finJournee, prix, option, t.isActif());

        app.terrains().renommer(utilisateur, t.getId(), nom);
        app.terrains().modifierHoraires(utilisateur, t.getId(), debut, finJournee);
        app.tarifs().modifierPrix(utilisateur, t.getId(), prix, option);
        Dialogues.info("Terrain « " + nom.trim() + " » modifié.");
        rafraichir();
    }

    private void basculer() {
        Terrain t = selection();
        String action = t.isActif() ? "Fermer" : "Ouvrir";
        if (Dialogues.confirmer(action + " le terrain « " + t.getNom() + " » ?"
                + (t.isActif() ? "\nIl ne pourra plus être réservé ; les réservations existantes sont conservées." : ""))) {
            app.terrains().changerActivation(utilisateur, t.getId(), !t.isActif());
            rafraichir();
        }
    }
}
