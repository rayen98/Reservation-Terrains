package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Profil;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.exception.RegleMetierException;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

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

    /** Fenêtre modale qui exécute l'action au clic sur OK et reste ouverte tant qu'elle échoue (ENF07). */
    private static Optional<Utilisateur> fenetre(String titre, String libelleOk, GridPane contenu,
                                                 Supplier<Utilisateur> action) {
        Dialog<Utilisateur> dialogue = new Dialog<>();
        dialogue.setTitle(titre);
        ButtonType ok = new ButtonType(libelleOk, ButtonBar.ButtonData.OK_DONE);
        dialogue.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);

        Label erreur = new Label();
        erreur.getStyleClass().add("erreur");
        erreur.setWrapText(true);
        erreur.setMaxWidth(380);
        VBox corps = new VBox(12, contenu, erreur);
        dialogue.getDialogPane().setContent(corps);

        Utilisateur[] resultat = new Utilisateur[1];
        Button boutonOk = (Button) dialogue.getDialogPane().lookupButton(ok);
        boutonOk.addEventFilter(ActionEvent.ACTION, e -> {
            try {
                resultat[0] = action.get();
            } catch (RegleMetierException ex) {
                erreur.setText(ex.getMessage());
                e.consume();
            } catch (RuntimeException ex) {
                erreur.setText("Erreur : " + ex.getMessage());
                e.consume();
            }
        });
        dialogue.setResultConverter(bouton -> bouton == ok ? resultat[0] : null);
        return dialogue.showAndWait();
    }
}
