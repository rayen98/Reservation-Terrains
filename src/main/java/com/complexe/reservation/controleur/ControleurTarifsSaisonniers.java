package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.TarifSaisonnier;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.OngletTarifsSaisonniers;
import com.complexe.reservation.vue.Saisie;

/** UC19 Gérer les tarifs saisonniers (RG14 : pas de chevauchement). */
public final class ControleurTarifsSaisonniers extends ControleurOnglet {

    private final OngletTarifsSaisonniers vue;

    public ControleurTarifsSaisonniers(OngletTarifsSaisonniers vue, Application app, Utilisateur gerant) {
        super(vue, app, gerant);
        this.vue = vue;
        lier(vue.boutonSupprimer(), this::supprimer);
        lier(vue.boutonAjouter(), this::ajouter);
    }

    @Override
    protected void rafraichir() {
        vue.afficher(app.tarifs().listerTarifsSaisonniers());
    }

    private void ajouter() {
        app.tarifs().ajouterTarifSaisonnier(utilisateur, vue.champNom().getText(),
                Saisie.valeur(vue.champDebut(), "Du"), Saisie.valeur(vue.champFin(), "Au"),
                Saisie.montant(vue.champPourcentage(), "Variation"));
        vue.viderFormulaire();
        rafraichir();
    }

    private void supprimer() {
        TarifSaisonnier t = vue.selection();
        if (t == null) {
            Dialogues.info("Sélectionnez d'abord un tarif saisonnier.");
            return;
        }
        if (Dialogues.confirmer("Supprimer le tarif « " + t.getNom() + " » ?")) {
            app.tarifs().supprimerTarifSaisonnier(utilisateur, t.getId());
            rafraichir();
        }
    }
}
