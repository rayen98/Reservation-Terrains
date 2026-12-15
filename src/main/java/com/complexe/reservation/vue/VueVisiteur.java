package com.complexe.reservation.vue;

import com.complexe.reservation.modele.TarifSaisonnier;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.tarif.CalculateurPrix;
import com.complexe.reservation.modele.util.Format;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

/** Vue UC03 Consulter les disponibilités et les tarifs, sans être connecté (visiteur). */
public final class VueVisiteur {

    /** Heures libres d'un terrain, à afficher. */
    public record CreneauxLibres(String terrain, List<LocalTime> heures) {
    }

    private final ComboBox<TypeTerrain> type = Saisie.liste(List.of(TypeTerrain.values()), TypeTerrain::getLibelle,
            TypeTerrain.PADEL);
    private final DatePicker date = Saisie.date(LocalDate.now());
    private final ComboBox<Integer> duree = Saisie.durees();
    private final Button chercher = Composants.boutonPrincipal("Afficher les créneaux libres");
    private final VBox resultats = new VBox(10);
    private final TableView<Terrain> tarifs = Composants.table("Aucun terrain");
    private final Label saisons = Composants.aide("");
    private final ScrollPane racine;

    public VueVisiteur() {
        tarifs.getColumns().add(Composants.colonne("Terrain", Terrain::getNom));
        tarifs.getColumns().add(Composants.colonne("Type", t -> t.getType().getLibelle()));
        tarifs.getColumns().add(Composants.colonne("Horaires", t -> Format.heure(t.getHeureOuverture()) + " - "
                + Format.heure(t.getHeureFermeture())));
        tarifs.getColumns().add(Composants.colonne("Prix de l'heure", t -> Format.montant(t.getPrixBase())));
        tarifs.getColumns().add(Composants.colonne("Option", t -> t.getType().getOption() + " : "
                + Format.montant(t.getPrixOption())));
        tarifs.setPrefHeight(150);

        VBox page = Composants.page(
                Composants.titre("Disponibilités"),
                Composants.ligne(new Label("Type"), type, new Label("Date"), date, new Label("Durée"), duree,
                        chercher),
                resultats,
                Composants.titre("Tarifs"),
                tarifs,
                Composants.aide("Heures pleines (en semaine à partir de " + Format.heure(CalculateurPrix.DEBUT_HEURES_PLEINES)
                        + ", et le week-end) : +25 %. Abonné : -20 %. Étudiant : -10 % en heures creuses. "
                        + "Paiement uniquement sur place, en espèces, avant le match."),
                saisons,
                Composants.aide("Pour réserver, créez un compte ou connectez-vous (en haut à droite)."));

        racine = new ScrollPane(page);
        racine.setFitToWidth(true);
    }

    public Node racine() {
        return racine;
    }

    public ComboBox<TypeTerrain> champType() {
        return type;
    }

    public DatePicker champDate() {
        return date;
    }

    public ComboBox<Integer> champDuree() {
        return duree;
    }

    public Button boutonChercher() {
        return chercher;
    }

    /** @param periodes tarifs saisonniers en cours ou à venir */
    public void afficherTarifs(List<Terrain> terrainsOuverts, List<TarifSaisonnier> periodes) {
        Composants.remplir(tarifs, terrainsOuverts);
        saisons.setText(periodes.isEmpty() ? "" : "Tarifs saisonniers : " + periodes.stream()
                .map(t -> t.getNom() + " " + Format.pourcentage(t.getPourcentage()) + " du "
                        + Format.date(t.getDateDebut()) + " au " + Format.date(t.getDateFin()))
                .collect(Collectors.joining(" ; ")));
    }

    public void afficherCreneaux(LocalDate jour, List<CreneauxLibres> parTerrain) {
        resultats.getChildren().clear();
        for (CreneauxLibres creneaux : parTerrain) {
            FlowPane heures = new FlowPane(6, 6);
            if (creneaux.heures().isEmpty()) {
                heures.getChildren().add(new Label("Aucun créneau libre"));
            }
            creneaux.heures().forEach(h -> {
                Label pastille = new Label(Format.heure(h));
                pastille.getStyleClass().add("pastille");
                heures.getChildren().add(pastille);
            });
            resultats.getChildren().add(new VBox(4, new Label(creneaux.terrain() + " - " + Format.date(jour)), heures));
        }
        if (resultats.getChildren().isEmpty()) {
            resultats.getChildren().add(new Label("Aucun terrain de ce type n'est ouvert."));
        }
    }
}
