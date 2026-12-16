package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Profil;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.util.Format;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/**
 * Vues UC02 S'authentifier et UC01 Créer un compte. L'action à exécuter au clic sur OK est fournie
 * par le contrôleur ; en cas d'erreur, la fenêtre reste ouverte avec le motif.
 */
public final class FenetresCompte {

    /** Champs saisis dans la fenêtre de création de compte. */
    public record Inscription(String nom, String prenom, String email, String telephone, String motDePasse,
                              String confirmation, Profil profil) {
    }

    private FenetresCompte() {
    }

    /** @param seConnecter reçoit l'e-mail et le mot de passe, renvoie l'utilisateur connecté */
    public static Optional<Utilisateur> connexion(BiFunction<String, String, Utilisateur> seConnecter) {
        TextField email = new TextField();
        PasswordField motDePasse = new PasswordField();
        GridPane grille = Composants.formulaire();
        grille.addRow(0, new Label("E-mail"), email);
        grille.addRow(1, new Label("Mot de passe"), motDePasse);
        return fenetre("Connexion", "Se connecter", grille,
                () -> seConnecter.apply(email.getText(), motDePasse.getText()));
    }

    /** @param creerCompte reçoit les champs saisis, renvoie le compte créé */
    public static Optional<Utilisateur> inscription(Function<Inscription, Utilisateur> creerCompte) {
        TextField nom = new TextField();
        TextField prenom = new TextField();
        TextField email = new TextField();
        TextField telephone = new TextField();
        PasswordField motDePasse = new PasswordField();
        PasswordField confirmation = new PasswordField();
        ComboBox<Profil> profil = Saisie.liste(List.of(Profil.NORMAL, Profil.ETUDIANT), Profil::getLibelle,
                Profil.NORMAL);

        GridPane grille = Composants.formulaire();
        grille.addRow(0, new Label("Nom"), nom);
        grille.addRow(1, new Label("Prénom"), prenom);
        grille.addRow(2, new Label("E-mail"), email);
        grille.addRow(3, new Label("Téléphone"), telephone);
        grille.addRow(4, new Label("Mot de passe"), motDePasse);
        grille.addRow(5, new Label("Confirmation"), confirmation);
        grille.addRow(6, new Label("Profil"), profil);
        grille.add(Composants.aide("Le profil étudiant donne -10 % en heures creuses. Pour devenir abonné (-20 %), "
                + "souscrivez un abonnement depuis votre compte."), 0, 7, 2, 1);

        return fenetre("Créer un compte", "Créer mon compte", grille, () -> creerCompte.apply(
                new Inscription(nom.getText(), prenom.getText(), email.getText(), telephone.getText(),
                        motDePasse.getText(), confirmation.getText(), profil.getValue())));
    }

    /** Champs de la fiche d'un client modifiée par le gérant ; un mot de passe vide garde l'ancien. */
    public record FicheClient(String nom, String prenom, String email, String telephone, Profil profil,
                              String nouveauMotDePasse) {
    }

    /** Le gérant modifie un client : les champs sont pré-remplis avec ses informations actuelles. */
    public static Optional<Utilisateur> modificationClient(Utilisateur client,
                                                           Function<FicheClient, Utilisateur> enregistrer) {
        TextField nom = new TextField(client.getNom());
        TextField prenom = new TextField(client.getPrenom());
        TextField email = new TextField(client.getEmail());
        TextField telephone = new TextField(client.getTelephone() == null ? "" : client.getTelephone());
        boolean abonne = client.getProfil() == Profil.ABONNE;
        ComboBox<Profil> profil = Saisie.liste(abonne ? List.of(Profil.ABONNE) : List.of(Profil.NORMAL,
                Profil.ETUDIANT), Profil::getLibelle, client.getProfil());
        profil.setDisable(abonne);
        PasswordField motDePasse = new PasswordField();
        motDePasse.setPromptText("Laisser vide pour ne pas le changer");

        GridPane grille = Composants.formulaire();
        grille.addRow(0, new Label("Nom"), nom);
        grille.addRow(1, new Label("Prénom"), prenom);
        grille.addRow(2, new Label("E-mail"), email);
        grille.addRow(3, new Label("Téléphone"), telephone);
        grille.addRow(4, new Label("Profil"), profil);
        grille.addRow(5, new Label("Nouveau mot de passe"), motDePasse);
        grille.add(Composants.aide(abonne
                ? "Ce client est abonné jusqu'au " + Format.date(client.getDateFinAbonnement())
                        + " : son profil ne change pas avant la fin de l'abonnement."
                : "Nouveau mot de passe : seulement si le client a oublié le sien (6 caractères minimum)."),
                0, 6, 2, 1);

        return fenetre("Modifier le compte de " + client.nomComplet(), "Enregistrer", grille,
                () -> enregistrer.apply(new FicheClient(nom.getText(), prenom.getText(), email.getText(),
                        telephone.getText(), profil.getValue(), motDePasse.getText())));
    }

    /** Le gérant crée le compte d'un nouveau gérant (un employé du complexe). */
    public static Optional<Utilisateur> creationGerant(Function<Inscription, Utilisateur> creer) {
        TextField nom = new TextField();
        TextField prenom = new TextField();
        TextField email = new TextField();
        TextField telephone = new TextField();
        PasswordField motDePasse = new PasswordField();
        PasswordField confirmation = new PasswordField();

        GridPane grille = Composants.formulaire();
        grille.addRow(0, new Label("Nom"), nom);
        grille.addRow(1, new Label("Prénom"), prenom);
        grille.addRow(2, new Label("E-mail"), email);
        grille.addRow(3, new Label("Téléphone"), telephone);
        grille.addRow(4, new Label("Mot de passe"), motDePasse);
        grille.addRow(5, new Label("Confirmation"), confirmation);
        grille.add(Composants.aide("Ce compte aura accès à tout l'espace gérant (planning, encaissements, terrains, "
                + "tarifs, clients). Donnez le mot de passe à l'employé en main propre."), 0, 6, 2, 1);

        return fenetre("Créer un compte gérant", "Créer le compte gérant", grille, () -> creer.apply(
                new Inscription(nom.getText(), prenom.getText(), email.getText(), telephone.getText(),
                        motDePasse.getText(), confirmation.getText(), null)));
    }

    private static Optional<Utilisateur> fenetre(String titre, String libelleOk, GridPane contenu,
                                                 Supplier<Utilisateur> action) {
        return Dialogues.fenetre(titre, libelleOk, contenu, action);
    }
}
