package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.service.ReservationService;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.OngletCompte;
import java.util.List;

/** Mon compte : modifier ses informations et son mot de passe, voir son abonnement (UC11). */
public final class ControleurCompte extends ControleurOnglet {

    private final OngletCompte vue;
    private final Runnable apresModification;

    /** @param apresModification appelé quand le nom a pu changer (bandeau du haut à mettre à jour) */
    public ControleurCompte(OngletCompte vue, Application app, Utilisateur client, Runnable apresModification) {
        super(vue, app, client);
        this.vue = vue;
        this.apresModification = apresModification;
        lier(vue.boutonEnregistrer(), this::enregistrer);
        lier(vue.boutonMotDePasse(), this::changerMotDePasse);
    }

    @Override
    protected void rafraichir() {
        List<Reservation> aPayer = app.reservations().abonnementAPayer(utilisateur);
        vue.afficher(app.comptes().trouver(utilisateur.getId()),
                aPayer.isEmpty() ? null : ReservationService.resumeAbonnement(aPayer));
    }

    private void enregistrer() {
        app.comptes().modifierInformations(utilisateur, vue.champNom().getText(), vue.champPrenom().getText(),
                vue.champEmail().getText(), vue.champTelephone().getText(), vue.champProfil().getValue());
        apresModification.run();
        rafraichir();
        Dialogues.info("Vos informations ont été enregistrées.");
    }

    private void changerMotDePasse() {
        app.comptes().changerMotDePasse(utilisateur, vue.champAncienMotDePasse().getText(),
                vue.champNouveauMotDePasse().getText(), vue.champConfirmation().getText());
        vue.viderMotsDePasse();
        Dialogues.info("Votre mot de passe a été changé.");
    }
}
