package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.OngletComptes;

/** UC20 Réactiver un compte suspendu (RG09 : le compteur d'absences repart à zéro). */
public final class ControleurComptes extends ControleurOnglet {

    private final OngletComptes vue;

    public ControleurComptes(OngletComptes vue, Application app, Utilisateur gerant) {
        super(vue, app, gerant);
        this.vue = vue;
        lier(vue.boutonReactiver(), this::reactiver);
        lier(vue.boutonActualiser(), this::rafraichir);
    }

    @Override
    protected void rafraichir() {
        vue.afficher(app.comptes().comptesSuspendus(utilisateur));
    }

    private void reactiver() {
        Utilisateur client = vue.selection();
        if (client == null) {
            Dialogues.info("Sélectionnez d'abord un compte.");
            return;
        }
        if (Dialogues.confirmer("Réactiver le compte de " + client.nomComplet()
                + " ? Son compteur d'absences sera remis à zéro.")) {
            app.comptes().reactiverCompte(utilisateur, client.getId());
            rafraichir();
        }
    }
}
