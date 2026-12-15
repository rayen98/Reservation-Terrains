package com.complexe.reservation.vue;

import com.complexe.reservation.modele.TarifSaisonnier;
import com.complexe.reservation.modele.util.Format;
import java.util.List;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/** Vue UC19 Gérer les tarifs saisonniers. */
public final class OngletTarifsSaisonniers extends Onglet {

    private final TableView<TarifSaisonnier> table = Composants.table("Aucun tarif saisonnier");
    private final TextField nom = new TextField();
    private final DatePicker debut = Saisie.date(null);
    private final DatePicker fin = Saisie.date(null);
    private final TextField pourcentage = new TextField();
    private final Button supprimer = Composants.bouton("Supprimer le tarif sélectionné");
    private final Button ajouter = Composants.boutonPrincipal("Ajouter");

    public OngletTarifsSaisonniers() {
        super("Tarifs saisonniers");

        table.getColumns().add(Composants.colonne("Nom", TarifSaisonnier::getNom));
        table.getColumns().add(Composants.colonne("Du", t -> Format.date(t.getDateDebut())));
        table.getColumns().add(Composants.colonne("Au", t -> Format.date(t.getDateFin())));
        table.getColumns().add(Composants.colonne("Variation", t -> Format.pourcentage(t.getPourcentage())));

        pourcentage.setPromptText("ex. 10 ou -15");
        GridPane formulaire = Composants.formulaire();
        formulaire.addRow(0, new Label("Nom"), nom, new Label("Variation (%)"), pourcentage);
        formulaire.addRow(1, new Label("Du"), debut, new Label("Au"), fin);

        setContent(Composants.page(
                Composants.titre("Tarifs saisonniers"),
                table,
                Composants.ligne(supprimer),
                Composants.titre("Nouveau tarif saisonnier"),
                formulaire,
                Composants.aide("Le pourcentage augmente (valeur positive) ou baisse (valeur négative) le prix "
                        + "du terrain pendant la période. Deux périodes ne peuvent pas se chevaucher."),
                ajouter));
    }

    public TextField champNom() {
        return nom;
    }

    public DatePicker champDebut() {
        return debut;
    }

    public DatePicker champFin() {
        return fin;
    }

    public TextField champPourcentage() {
        return pourcentage;
    }

    public Button boutonSupprimer() {
        return supprimer;
    }

    public Button boutonAjouter() {
        return ajouter;
    }

    public void afficher(List<TarifSaisonnier> tarifs) {
        Composants.remplir(table, tarifs);
    }

    /** Tarif sélectionné, ou null. */
    public TarifSaisonnier selection() {
        return table.getSelectionModel().getSelectedItem();
    }

    public void viderFormulaire() {
        nom.clear();
        pourcentage.clear();
    }
}
