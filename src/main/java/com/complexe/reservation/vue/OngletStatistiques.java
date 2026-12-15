package com.complexe.reservation.vue;

import com.complexe.reservation.modele.evenement.TypeEvenement;
import com.complexe.reservation.modele.observateur.StatistiquesObservateur;
import com.complexe.reservation.modele.service.StatistiquesService.Statistiques;
import com.complexe.reservation.modele.util.Format;
import java.time.LocalDate;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

/** Vue UC16 Consulter les statistiques : occupation, annulations, absences, chiffre d'affaires. */
public final class OngletStatistiques extends Onglet {

    private final DatePicker debut = Saisie.date(LocalDate.now().withDayOfMonth(1));
    private final DatePicker fin = Saisie.date(LocalDate.now());
    private final Button calculer = Composants.boutonPrincipal("Calculer");
    private final FlowPane cartes = new FlowPane(12, 12);
    private final Label enDirect = Composants.aide("");

    public OngletStatistiques() {
        super("Statistiques");
        setContent(Composants.page(
                Composants.titre("Statistiques"),
                Composants.ligne(new Label("Du"), debut, new Label("au"), fin, calculer),
                cartes,
                Composants.titre("Depuis le démarrage de l'application"),
                enDirect));
    }

    public DatePicker champDebut() {
        return debut;
    }

    public DatePicker champFin() {
        return fin;
    }

    public Button boutonCalculer() {
        return calculer;
    }

    public void afficher(Statistiques s, StatistiquesObservateur compteurs) {
        cartes.getChildren().setAll(
                carte("Réservations", String.valueOf(s.nbReservations())),
                carte("Taux d'occupation", s.tauxOccupation() + " %"),
                carte("Annulations", String.valueOf(s.nbAnnulations())),
                carte("Absences", String.valueOf(s.nbAbsences())),
                carte("Chiffre d'affaires", Format.montant(s.chiffreAffaires())));

        enDirect.setText(compteurs.nombre(TypeEvenement.RESERVATION_CREEE) + " réservation(s), "
                + compteurs.nombre(TypeEvenement.PAIEMENT_ENCAISSE) + " paiement(s), "
                + compteurs.nombre(TypeEvenement.RESERVATION_ANNULEE) + " annulation(s), "
                + compteurs.nombre(TypeEvenement.ABSENCE_DECLAREE) + " absence(s).");
    }

    private static VBox carte(String libelle, String valeur) {
        Label chiffre = new Label(valeur);
        chiffre.getStyleClass().add("chiffre");
        VBox carte = new VBox(4, new Label(libelle), chiffre);
        carte.getStyleClass().add("carte");
        carte.setMinWidth(170);
        return carte;
    }
}
