package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Paiement;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.util.Format;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.OngletRemboursements;

/** UC09 étape 5 : remboursements en espèces à remettre aux clients. */
public final class ControleurRemboursements extends ControleurOnglet {

    private final OngletRemboursements vue;

    public ControleurRemboursements(OngletRemboursements vue, Application app, Utilisateur gerant) {
        super(vue, app, gerant);
        this.vue = vue;
        suivreLesEvenements(); // une annulation payée ajoute un remboursement à remettre
        lier(vue.boutonRemis(), this::remis);
        lier(vue.boutonActualiser(), this::rafraichir);
    }

    @Override
    protected void rafraichir() {
        vue.afficher(app.reservations().remboursementsARemettre(utilisateur), this::client);
    }

    private String client(Paiement p) {
        Reservation r = app.reservations().trouver(p.getReservationId());
        return app.comptes().trouver(r.getClientId()).nomComplet();
    }

    private void remis() {
        Paiement p = vue.selection();
        if (p == null) {
            Dialogues.info("Sélectionnez d'abord un remboursement.");
            return;
        }
        if (Dialogues.confirmer("Confirmer que " + Format.montant(p.getMontant()) + " ont été remis à "
                + client(p) + " ?")) {
            app.reservations().marquerRemboursementRemis(utilisateur, p.getId());
            rafraichir();
        }
    }
}
