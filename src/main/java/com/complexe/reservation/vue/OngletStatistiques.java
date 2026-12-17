package com.complexe.reservation.vue;

import com.complexe.reservation.modele.service.StatistiquesService.Statistiques;
import com.complexe.reservation.modele.util.Format;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

/**
 * Vue UC16 Consulter les statistiques : réservations, taux d'occupation, annulations, absences, chiffre
 * d'affaires. Trois choix : le mois en cours, une année au choix (avec le détail mois par mois) ou
 * depuis l'ouverture (avec le détail année par année). Les chiffres changent dès qu'on change de choix.
 */
public final class OngletStatistiques extends Onglet {

    /** Période des statistiques. */
    public enum Periode {
        MOIS("Ce mois-ci"),
        ANNEE("Année"),
        DEPUIS_OUVERTURE("Depuis l'ouverture");

        private final String libelle;

        Periode(String libelle) {
            this.libelle = libelle;
        }
    }

    private final BoutonsChoix<Periode> periodes = new BoutonsChoix<>(List.of(Periode.values()), p -> p.libelle);

    private final Spinner<Integer> annee = new Spinner<>(2000, 2100, LocalDate.now().getYear());
    private final Label titre = Composants.titre("");
    private final FlowPane cartes = new FlowPane(12, 12);
    private final Label titreDetail = Composants.titre("");
    private final TableView<Statistiques> detail = Composants.table("Aucune donnée");

    public OngletStatistiques() {
        super("Statistiques");
        for (Node n : List.of(annee, titreDetail, detail)) {
            n.managedProperty().bind(n.visibleProperty());
        }

        detail.getColumns().add(Composants.colonne("Période", this::libelleLigne));
        detail.getColumns().add(Composants.colonne("Réservations", Statistiques::nbReservations));
        detail.getColumns().add(Composants.colonne("Taux d'occupation", s -> s.tauxOccupation() + " %"));
        detail.getColumns().add(Composants.colonne("Annulations", Statistiques::nbAnnulations));
        detail.getColumns().add(Composants.colonne("Absences", Statistiques::nbAbsences));
        detail.getColumns().add(Composants.colonne("Chiffre d'affaires", s -> Format.montant(s.chiffreAffaires())));

        // L'année ne se choisit que pour « Année » ; « Ce mois-ci » est toujours le mois en cours.
        periodes.surChangement(this::adapterChamps);
        adapterChamps();

        setContent(Composants.page(
                Composants.ligne(periodes, Composants.espace(), annee),
                titre,
                cartes,
                titreDetail,
                detail,
                Composants.aide("Les réservations et le taux d'occupation comptent les matchs à leur date ; le "
                        + "chiffre d'affaires compte les paiements encaissés à leur date, moins les remboursements.")));
    }

    // ---- Champs lus par le contrôleur

    public Periode periode() {
        return periodes.valeur();
    }


    public int anneeChoisie() {
        return annee.getValue();
    }

    /** Le contrôleur recalcule dès que le gérant change la période ou l'année. */
    public void surChangement(Runnable action) {
        periodes.surChangement(action);
        annee.valueProperty().addListener((o, a, n) -> Dialogues.executer(action));
    }

    // ---- Affichage

    /**
     * @param total   les chiffres de toute la période choisie
     * @param lignes  le détail (mois par mois ou année par année), vide pour un mois
     */
    public void afficher(Statistiques total, List<Statistiques> lignes) {
        titre.setText(switch (periode()) {
            case MOIS -> "Ce mois-ci : " + Format.mois(YearMonth.from(total.debut()));
            case ANNEE -> "Année " + total.debut().getYear();
            case DEPUIS_OUVERTURE -> "Depuis l'ouverture : du " + Format.date(total.debut()) + " au "
                    + Format.date(total.fin());
        });
        cartes.getChildren().setAll(
                carte("Réservations", String.valueOf(total.nbReservations())),
                carte("Taux d'occupation", total.tauxOccupation() + " %"),
                carte("Annulations", String.valueOf(total.nbAnnulations())),
                carte("Absences", String.valueOf(total.nbAbsences())),
                carte("Chiffre d'affaires", Format.montant(total.chiffreAffaires())));
        titreDetail.setText(periode() == Periode.ANNEE ? "Mois par mois" : "Année par année");
        Composants.remplir(detail, lignes);
    }

    private void adapterChamps() {
        Periode periode = periodes.valeur();
        annee.setVisible(periode == Periode.ANNEE);
        titreDetail.setVisible(periode != Periode.MOIS);
        detail.setVisible(periode != Periode.MOIS);
    }

    /** Une ligne du détail : le mois (vue Année) ou l'année (vue Depuis l'ouverture). */
    private String libelleLigne(Statistiques s) {
        return periode() == Periode.ANNEE ? Format.mois(s.debut().getMonth()) : String.valueOf(s.debut().getYear());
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
