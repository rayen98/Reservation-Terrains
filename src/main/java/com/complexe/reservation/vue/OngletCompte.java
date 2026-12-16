package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Profil;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.util.Format;
import java.time.LocalDate;
import java.util.List;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/**
 * Vue Mon compte : le client modifie ses informations (nom, prénom, e-mail, téléphone, profil) et son mot
 * de passe ; UC11 Souscrire un abonnement ; suivi des absences.
 */
public final class OngletCompte extends Onglet {

    private final TextField nom = new TextField();
    private final TextField prenom = new TextField();
    private final TextField email = new TextField();
    private final TextField telephone = new TextField();
    private final ComboBox<Profil> profil = Saisie.liste(List.of(Profil.NORMAL, Profil.ETUDIANT), Profil::getLibelle,
            Profil.NORMAL);
    private final Label abonnement = new Label();
    private final Button enregistrer = Composants.boutonPrincipal("Enregistrer mes informations");

    private final PasswordField ancien = new PasswordField();
    private final PasswordField nouveau = new PasswordField();
    private final PasswordField confirmation = new PasswordField();
    private final Button changerMotDePasse = Composants.bouton("Changer le mot de passe");

    private final Label absences = new Label();
    private final Spinner<Integer> mois = new Spinner<>(1, 12, 1);
    private final Button souscrire = Composants.boutonPrincipal("Souscrire un abonnement");

    public OngletCompte() {
        super("Mon compte");
        for (TextField champ : List.of(nom, prenom, email, telephone, ancien, nouveau, confirmation)) {
            champ.setPrefColumnCount(22);
        }

        GridPane infos = Composants.formulaire();
        infos.addRow(0, new Label("Nom"), nom);
        infos.addRow(1, new Label("Prénom"), prenom);
        infos.addRow(2, new Label("E-mail"), email);
        infos.addRow(3, new Label("Téléphone"), telephone);
        infos.addRow(4, new Label("Profil tarifaire"), profil, abonnement);
        infos.add(enregistrer, 1, 5);

        GridPane motDePasse = Composants.formulaire();
        motDePasse.addRow(0, new Label("Mot de passe actuel"), ancien);
        motDePasse.addRow(1, new Label("Nouveau mot de passe"), nouveau);
        motDePasse.addRow(2, new Label("Confirmer le nouveau"), confirmation);
        motDePasse.add(changerMotDePasse, 1, 3);

        ScrollPane defilement = new ScrollPane(Composants.page(
                Composants.titre("Mes informations"),
                Composants.aide("Modifiez vos informations puis cliquez sur « Enregistrer mes informations ». "
                        + "Le profil étudiant donne -10 % en heures creuses."),
                infos,
                Composants.titre("Mot de passe"),
                Composants.aide("Au moins 6 caractères."),
                motDePasse,
                Composants.titre("Abonnement"),
                Composants.aide("L'abonnement donne -20 % sur le prix des terrains, à toute heure. Il remplace votre "
                        + "profil actuel (un seul profil à la fois). S'il est encore actif, il est prolongé."),
                Composants.ligne(new Label("Durée (mois)"), mois, souscrire),
                Composants.titre("Absences"),
                absences));
        defilement.setFitToWidth(true);
        setContent(defilement);
    }

    public TextField champNom() {
        return nom;
    }

    public TextField champPrenom() {
        return prenom;
    }

    public TextField champEmail() {
        return email;
    }

    public TextField champTelephone() {
        return telephone;
    }

    public ComboBox<Profil> champProfil() {
        return profil;
    }

    public Button boutonEnregistrer() {
        return enregistrer;
    }

    public PasswordField champAncienMotDePasse() {
        return ancien;
    }

    public PasswordField champNouveauMotDePasse() {
        return nouveau;
    }

    public PasswordField champConfirmation() {
        return confirmation;
    }

    public Button boutonMotDePasse() {
        return changerMotDePasse;
    }

    public Spinner<Integer> champMois() {
        return mois;
    }

    public Button boutonSouscrire() {
        return souscrire;
    }

    public void afficher(Utilisateur compte) {
        nom.setText(compte.getNom());
        prenom.setText(compte.getPrenom());
        email.setText(compte.getEmail());
        telephone.setText(compte.getTelephone() == null ? "" : compte.getTelephone());
        boolean abonne = compte.getProfil() == Profil.ABONNE;
        if (abonne) {
            profil.getItems().setAll(Profil.ABONNE);
        } else {
            profil.getItems().setAll(Profil.NORMAL, Profil.ETUDIANT);
        }
        profil.setValue(compte.getProfil());
        profil.setDisable(abonne);
        abonnement.setText(!abonne ? "" : compte.abonnementActif(LocalDate.now())
                ? "jusqu'au " + Format.date(compte.getDateFinAbonnement())
                : "expiré le " + Format.date(compte.getDateFinAbonnement()) + " : tarif normal");
        absences.setText(compte.getNbAbsences() + " / " + Utilisateur.ABSENCES_AVANT_SUSPENSION
                + (compte.isSuspendu() ? " - compte suspendu, adressez-vous au gérant" : ""));
    }

    public void viderMotsDePasse() {
        ancien.clear();
        nouveau.clear();
        confirmation.clear();
    }
}
