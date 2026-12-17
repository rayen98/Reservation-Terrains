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
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/**
 * Vue Mon compte : le client modifie ses informations (nom, prénom, e-mail, téléphone, profil) et son mot
 * de passe ; état de l'abonnement (UC11, souscrit depuis « Réserver ») ; suivi des absences.
 */
public final class OngletCompte extends Onglet {

    private final TextField nom = new TextField();
    private final TextField prenom = new TextField();
    private final TextField email = new TextField();
    private final TextField telephone = new TextField();
    private final ComboBox<Profil> profil = Saisie.profil(null);
    private final Label abonnement = new Label();
    private final Button enregistrer = Composants.boutonPrincipal("Enregistrer mes informations");

    private final PasswordField ancien = new PasswordField();
    private final PasswordField nouveau = new PasswordField();
    private final PasswordField confirmation = new PasswordField();
    private final Button changerMotDePasse = Composants.bouton("Changer le mot de passe");

    private final Label absences = new Label();
    private final Label etatAbonnement = new Label();

    public OngletCompte() {
        super("Mon compte");
        etatAbonnement.setWrapText(true);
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
                Composants.aide("Un abonnement vous garantit un match par semaine pendant un mois : dans « Réserver », "
                        + "choisissez votre terrain et votre heure, puis cliquez sur « M'abonner ». Les 4 matchs se "
                        + "paient d'avance, en une fois, au comptoir, avec -20 %, et ne peuvent pas être annulés. "
                        + "Une fois payé, l'abonnement donne -20 % sur toutes vos réservations jusqu'à sa fin. "
                        + "Pour le renouveler, choisissez 4 nouveaux matchs à la fin du mois."),
                etatAbonnement,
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

    /**
     * @param abonnementAPayer résumé de l'abonnement réservé mais pas encore payé, ou null s'il n'y en a pas
     */
    public void afficher(Utilisateur compte, String abonnementAPayer) {
        nom.setText(compte.getNom());
        prenom.setText(compte.getPrenom());
        email.setText(compte.getEmail());
        telephone.setText(compte.getTelephone() == null ? "" : compte.getTelephone());
        Saisie.afficherProfil(profil, compte);
        boolean actif = compte.abonnementActif(LocalDate.now());
        boolean termine = !actif && compte.getProfil() == Profil.ABONNE;
        abonnement.setText(actif ? "jusqu'au " + Format.date(compte.getDateFinAbonnement())
                : termine ? "abonnement terminé le " + Format.date(compte.getDateFinAbonnement()) : "");

        String etat = actif ? "Abonné jusqu'au " + Format.date(compte.getDateFinAbonnement())
                + " : -20 % sur toutes vos réservations." : "Aucun abonnement en cours.";
        if (abonnementAPayer != null) {
            etat += "\n\nAbonnement réservé, en attente de paiement : " + abonnementAPayer;
        }
        etatAbonnement.setText(etat);
        absences.setText(compte.getNbAbsences() + " / " + Utilisateur.ABSENCES_AVANT_SUSPENSION
                + (compte.isSuspendu() ? " - compte suspendu, adressez-vous au gérant" : ""));
    }

    public void viderMotsDePasse() {
        ancien.clear();
        nouveau.clear();
        confirmation.clear();
    }
}
