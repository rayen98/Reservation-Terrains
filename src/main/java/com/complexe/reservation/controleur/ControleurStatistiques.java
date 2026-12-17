package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.service.StatistiquesService;
import com.complexe.reservation.vue.OngletStatistiques;
import java.time.Year;
import java.util.List;

/**
 * UC16 Consulter les statistiques : le mois en cours, une année au choix (détail mois par mois) ou depuis
 * l'ouverture (détail année par année). Recalculées à chaque changement de période ou d'année, et dès qu'un
 * événement est publié pendant qu'elles sont à l'écran (Observer).
 */
public final class ControleurStatistiques extends ControleurOnglet {

    private final OngletStatistiques vue;

    public ControleurStatistiques(OngletStatistiques vue, Application app, Utilisateur gerant) {
        super(vue, app, gerant);
        this.vue = vue;
        vue.surChangement(this::rafraichir);
        suivreLesEvenements();
    }

    @Override
    protected void rafraichir() {
        StatistiquesService stats = app.statistiques();
        Year annee = Year.of(vue.anneeChoisie());
        switch (vue.periode()) {
            case MOIS -> vue.afficher(stats.moisEnCours(utilisateur), List.of());
            case ANNEE -> vue.afficher(stats.annee(utilisateur, annee), stats.moisParMois(utilisateur, annee));
            case DEPUIS_OUVERTURE -> vue.afficher(stats.depuisOuverture(utilisateur), stats.anneeParAnnee(utilisateur));
        }
    }
}
