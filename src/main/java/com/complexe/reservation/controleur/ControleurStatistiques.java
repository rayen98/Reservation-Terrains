package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.service.StatistiquesService.Statistiques;
import com.complexe.reservation.vue.OngletStatistiques;
import com.complexe.reservation.vue.Saisie;

/** UC16 Consulter les statistiques : occupation, annulations, absences, chiffre d'affaires. */
public final class ControleurStatistiques extends ControleurOnglet {

    private final OngletStatistiques vue;

    public ControleurStatistiques(OngletStatistiques vue, Application app, Utilisateur gerant) {
        super(vue, app, gerant);
        this.vue = vue;
        lier(vue.boutonCalculer(), this::rafraichir);
    }

    @Override
    protected void rafraichir() {
        Statistiques s = app.statistiques().calculer(utilisateur, Saisie.valeur(vue.champDebut(), "Du"),
                Saisie.valeur(vue.champFin(), "Au"));
        vue.afficher(s, app.statistiquesEnDirect());
    }
}
