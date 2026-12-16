package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.vue.FenetrePrincipale;
import com.complexe.reservation.vue.FenetresCompte;
import com.complexe.reservation.vue.FenetresCompte.Inscription;
import javafx.scene.Node;

/** Navigation : espace visiteur, UC01 Créer un compte, UC02 Se connecter, puis espace client ou gérant. */
public final class ControleurPrincipal {

    private final Application app;
    private final FenetrePrincipale vue;

    public ControleurPrincipal(Application app, FenetrePrincipale vue) {
        this.app = app;
        this.vue = vue;
    }

    public void afficherVisiteur() {
        vue.afficherVisiteur(new ControleurVisiteur(app).vue(), this::creerCompte, this::seConnecter);
    }

    private void connecte(Utilisateur utilisateur) {
        Node espace = utilisateur.estGerant()
                ? new ControleurGerant(app, utilisateur).vue()
                : new ControleurClient(app, utilisateur, () -> vue.majNomConnecte(utilisateur)).vue();
        vue.afficherConnecte(utilisateur, espace, this::afficherVisiteur);
    }

    private void seConnecter() {
        FenetresCompte.connexion(app.comptes()::seConnecter).ifPresent(this::connecte);
    }

    private void creerCompte() {
        FenetresCompte.inscription(this::inscrire).ifPresent(this::connecte);
    }

    private Utilisateur inscrire(Inscription saisie) {
        if (!saisie.motDePasse().equals(saisie.confirmation())) {
            throw new RegleMetierException("UC01", "Les deux mots de passe ne sont pas identiques");
        }
        return app.comptes().creerCompte(saisie.nom(), saisie.prenom(), saisie.email(), saisie.telephone(),
                saisie.motDePasse(), saisie.profil());
    }
}
