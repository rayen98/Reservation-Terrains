package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.util.Format;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;

/**
 * Vue UC04 Réserver un créneau, UC05 prix, UC06 options, UC07 liste d'attente (scénario A1),
 * UC18 réservation récurrente. Suit les étapes du scénario nominal de UC04.
 */
public final class OngletReserver extends Onglet {

    private final ComboBox<TypeTerrain> type = Saisie.liste(List.of(TypeTerrain.values()), TypeTerrain::getLibelle,
            TypeTerrain.PADEL);
    private final DatePicker date = Saisie.date(LocalDate.now().plusDays(1));
    private final ComboBox<LocalTime> heure = Saisie.heures(LocalTime.of(6, 0), LocalTime.of(23, 30),
            LocalTime.of(18, 0));
    private final ComboBox<Integer> duree = Saisie.durees();
    private final Button chercher = Composants.boutonPrincipal("Voir les terrains libres");
    private final ListView<Terrain> terrains = new ListView<>();
    private final Label resultat = new Label();
    private final Button attente = Composants.bouton("M'inscrire en liste d'attente");
    private final Spinner<Integer> joueurs = new Spinner<>();
    private final CheckBox option = new CheckBox();
    private final CheckBox recurrente = new CheckBox("Réserver chaque semaine (même jour, même heure) jusqu'au");
    private final DatePicker fin = Saisie.date(null);
    private final TextArea recapitulatif = new TextArea();
    private final Button confirmer = Composants.boutonPrincipal("Confirmer la réservation");

    public OngletReserver() {
        super("Réserver");

        terrains.setPrefHeight(110);
        terrains.setCellFactory(liste -> new ListCell<>() {
            @Override
            protected void updateItem(Terrain t, boolean vide) {
                super.updateItem(t, vide);
                setText(vide || t == null ? null : t.getNom() + " (" + Format.montant(t.getPrixBase()) + " / heure)");
            }
        });
        terrains.setPlaceholder(new Label("Lancez la recherche pour voir les terrains libres"));
        recapitulatif.setEditable(false);
        recapitulatif.setPrefRowCount(6);
        attente.setVisible(false);
        attente.managedProperty().bind(attente.visibleProperty());
        fin.disableProperty().bind(recurrente.selectedProperty().not());
        confirmer.setDisable(true);

        // Réactions purement visuelles : changer le créneau efface la recherche précédente.
        type.valueProperty().addListener((o, a, n) -> adapterAuType());
        date.valueProperty().addListener((o, a, n) -> reinitialiser());
        heure.valueProperty().addListener((o, a, n) -> reinitialiser());
        duree.valueProperty().addListener((o, a, n) -> reinitialiser());
        adapterAuType();

        GridPane criteres = Composants.formulaire();
        criteres.addRow(0, new Label("Type de terrain"), type, new Label("Date"), date);
        criteres.addRow(1, new Label("Heure de début"), heure, new Label("Durée"), duree);

        GridPane details = Composants.formulaire();
        details.addRow(0, new Label("Nombre de joueurs"), joueurs);
        details.addRow(1, new Label("Option"), option);
        details.addRow(2, recurrente, fin);

        ScrollPane defilement = new ScrollPane(Composants.page(
                Composants.titre("1. Choisir le créneau"),
                criteres,
                Composants.ligne(chercher, resultat),
                attente,
                Composants.titre("2. Choisir le terrain"),
                terrains,
                Composants.titre("3. Joueurs et options"),
                details,
                Composants.titre("4. Récapitulatif"),
                recapitulatif,
                confirmer,
                Composants.aide("Le paiement se fait uniquement sur place, en espèces, auprès du gérant, "
                        + "avant le début du match. Annulation sans frais tant que la réservation n'est pas payée.")));
        defilement.setFitToWidth(true);
        setContent(defilement);
    }

    // ---- Champs lus par le contrôleur

    public ComboBox<TypeTerrain> champType() {
        return type;
    }

    public DatePicker champDate() {
        return date;
    }

    public ComboBox<LocalTime> champHeure() {
        return heure;
    }

    public ComboBox<Integer> champDuree() {
        return duree;
    }

    public ListView<Terrain> listeTerrains() {
        return terrains;
    }

    public Spinner<Integer> champJoueurs() {
        return joueurs;
    }

    public CheckBox caseOption() {
        return option;
    }

    public CheckBox caseRecurrente() {
        return recurrente;
    }

    public DatePicker champFin() {
        return fin;
    }

    public Button boutonChercher() {
        return chercher;
    }

    public Button boutonAttente() {
        return attente;
    }

    public Button boutonConfirmer() {
        return confirmer;
    }

    /** Terrain choisi dans la liste, ou null. */
    public Terrain terrainChoisi() {
        return terrains.getSelectionModel().getSelectedItem();
    }

    // ---- Affichage

    /** UC04 étapes 1-2 : terrains libres ; A1 : sinon, la liste d'attente est proposée. */
    public void afficherTerrainsLibres(List<Terrain> libres) {
        terrains.getItems().setAll(libres);
        if (libres.isEmpty()) {
            resultat.setText("Aucun terrain libre sur ce créneau : choisissez un autre horaire "
                    + "ou inscrivez-vous en liste d'attente.");
            attente.setVisible(true);
        } else {
            resultat.setText(libres.size() + " terrain(s) libre(s)");
            terrains.getSelectionModel().selectFirst();
        }
    }

    public void afficherRecapitulatif(String texte, boolean confirmable) {
        recapitulatif.setText(texte);
        confirmer.setDisable(!confirmable);
    }

    public void effacerRecapitulatif() {
        recapitulatif.clear();
        confirmer.setDisable(true);
    }

    public void masquerListeAttente() {
        attente.setVisible(false);
    }

    public void reinitialiser() {
        terrains.getItems().clear();
        recapitulatif.clear();
        resultat.setText("");
        attente.setVisible(false);
        confirmer.setDisable(true);
    }

    private void adapterAuType() {
        TypeTerrain choisi = type.getValue();
        int capacite = choisi.getCapaciteMax();
        joueurs.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, capacite, capacite));
        option.setText(choisi == TypeTerrain.PADEL ? "Location de raquettes" : "Arbitre");
        option.setSelected(false);
        reinitialiser();
    }
}
