package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Profil;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.util.Format;
import java.time.LocalDate;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.layout.GridPane;

/** Vue UC11 Souscrire un abonnement, et informations du compte (profil, absences). */
public final class OngletCompte extends Onglet {

    private final Label nom = new Label();
    private final Label email = new Label();
    private final Label profil = new Label();
    private final Label absences = new Label();
    private final Spinner<Integer> mois = new Spinner<>(1, 12, 1);
    private final Button souscrire = Composants.boutonPrincipal("Souscrire un abonnement");

    public OngletCompte() {
        super("Mon compte");

        GridPane infos = Composants.formulaire();
        infos.addRow(0, new Label("Nom"), nom);
        infos.addRow(1, new Label("E-mail"), email);
        infos.addRow(2, new Label("Profil tarifaire"), profil);
        infos.addRow(3, new Label("Absences"), absences);

        setContent(Composants.page(
                Composants.titre("Mon compte"),
                infos,
                Composants.titre("Abonnement"),
                Composants.aide("L'abonnement donne -20 % sur le prix des terrains, à toute heure. Il remplace votre "
                        + "profil actuel (un seul profil à la fois). S'il est encore actif, il est prolongé."),
                Composants.ligne(new Label("Durée (mois)"), mois, souscrire)));
    }

    public Spinner<Integer> champMois() {
        return mois;
    }

    public Button boutonSouscrire() {
        return souscrire;
    }

    public void afficher(Utilisateur compte) {
        nom.setText(compte.nomComplet());
        email.setText(compte.getEmail());
        String texteProfil = compte.getProfil().getLibelle();
        if (compte.getProfil() == Profil.ABONNE) {
            texteProfil += compte.abonnementActif(LocalDate.now())
                    ? " jusqu'au " + Format.date(compte.getDateFinAbonnement())
                    : " (expiré le " + Format.date(compte.getDateFinAbonnement()) + " : tarif normal)";
        }
        profil.setText(texteProfil);
        absences.setText(compte.getNbAbsences() + " / " + Utilisateur.ABSENCES_AVANT_SUSPENSION
                + (compte.isSuspendu() ? " - compte suspendu, adressez-vous au gérant" : ""));
    }
}
