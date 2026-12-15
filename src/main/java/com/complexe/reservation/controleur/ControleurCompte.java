package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.util.Format;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.OngletCompte;

/** UC11 Souscrire un abonnement, et informations du compte (profil, absences). */
public final class ControleurCompte extends ControleurOnglet {

    private final OngletCompte vue;

    public ControleurCompte(OngletCompte vue, Application app, Utilisateur client) {
        super(vue, app, client);
        this.vue = vue;
        lier(vue.boutonSouscrire(), this::souscrire);
    }

    @Override
    protected void rafraichir() {
        vue.afficher(app.comptes().trouver(utilisateur.getId()));
    }

    private void souscrire() {
        int nombre = vue.champMois().getValue();
        if (Dialogues.confirmer("Souscrire un abonnement de " + nombre + " mois ?")) {
            Utilisateur compte = app.comptes().souscrireAbonnement(utilisateur, nombre);
            Dialogues.info("Vous êtes abonné jusqu'au " + Format.date(compte.getDateFinAbonnement()) + ".");
            rafraichir();
        }
    }
}
