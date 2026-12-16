package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Utilisateur;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;

/** Fenêtre principale : bandeau du haut (connexion) et espace visiteur, client ou gérant au centre. */
public final class FenetrePrincipale {

    private final BorderPane racine = new BorderPane();
    private final Label nomConnecte = new Label();

    public Parent racine() {
        return racine;
    }

    /** Bandeau du visiteur ; les actions des boutons sont fournies par le contrôleur. */
    public void afficherVisiteur(Node contenu, Runnable creerCompte, Runnable seConnecter) {
        racine.setTop(bandeau(Composants.bouton("Créer un compte", creerCompte),
                Composants.boutonPrincipal("Se connecter", seConnecter)));
        racine.setCenter(contenu);
    }

    public void afficherConnecte(Utilisateur utilisateur, Node contenu, Runnable deconnexion) {
        majNomConnecte(utilisateur);
        racine.setTop(bandeau(nomConnecte, Composants.bouton("Déconnexion", deconnexion)));
        racine.setCenter(contenu);
    }

    /** Nom affiché dans le bandeau, mis à jour quand le client modifie son compte. */
    public void majNomConnecte(Utilisateur utilisateur) {
        String role = utilisateur.estGerant() ? "Gérant" : "Client";
        nomConnecte.setText(role + " : " + utilisateur.nomComplet());
    }

    private static HBox bandeau(Node gauche, Node droite) {
        Label titre = new Label("Complexe Padel & Foot 5");
        titre.getStyleClass().add("titre-appli");
        HBox bandeau = Composants.ligne(titre, Composants.espace(), gauche, droite);
        bandeau.getStyleClass().add("bandeau");
        bandeau.setPadding(new Insets(10, 16, 10, 16));
        return bandeau;
    }
}
