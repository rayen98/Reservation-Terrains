package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.vue.OngletMessages;

/** UC17 : journal des messages (client : les siens ; gérant : ceux des gérants). */
public final class ControleurMessages extends ControleurOnglet {

    private final OngletMessages vue;

    public ControleurMessages(OngletMessages vue, Application app, Utilisateur utilisateur) {
        super(vue, app, utilisateur);
        this.vue = vue;
        suivreLesEvenements(); // une nouvelle notification apparaît tout de suite
        lier(vue.boutonActualiser(), this::rafraichir);
    }

    @Override
    protected void rafraichir() {
        vue.afficher(app.messagerie().messages(utilisateur));
    }
}
