package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.util.Format;
import java.time.LocalTime;
import java.util.List;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/** Vue UC14 Gérer les terrains et UC15 Gérer les tarifs et les options (prix de l'heure et de l'option). */
public final class OngletTerrains extends Onglet {

    private final TableView<Terrain> table = Composants.table("Aucun terrain");
    private final TextField nom = new TextField();
    private final ComboBox<TypeTerrain> type = Saisie.liste(List.of(TypeTerrain.values()), TypeTerrain::getLibelle,
            TypeTerrain.PADEL);
    private final ComboBox<LocalTime> ouverture = Saisie.heures(LocalTime.MIDNIGHT, LocalTime.of(23, 30),
            LocalTime.of(8, 0));
    private final ComboBox<LocalTime> fermeture = Saisie.heures(LocalTime.MIDNIGHT, LocalTime.of(23, 30),
            LocalTime.of(23, 0));
    private final TextField prixBase = new TextField();
    private final TextField prixOption = new TextField();
    private final Button modifier = Composants.boutonPrincipal("Enregistrer les modifications");
    private final Button ajouter = Composants.bouton("Ajouter comme nouveau terrain");
    private final Button basculer = Composants.bouton("Ouvrir / fermer le terrain");

    public OngletTerrains() {
        super("Terrains et tarifs");

        table.getColumns().add(Composants.colonne("Nom", Terrain::getNom));
        table.getColumns().add(Composants.colonne("Type", t -> t.getType().getLibelle()));
        table.getColumns().add(Composants.colonne("Capacité", t -> t.getCapaciteMax() + " joueurs"));
        table.getColumns().add(Composants.colonne("Ouverture", t -> Format.heure(t.getHeureOuverture())));
        table.getColumns().add(Composants.colonne("Fermeture", t -> Format.heure(t.getHeureFermeture())));
        table.getColumns().add(Composants.colonne("Prix de l'heure", t -> Format.montant(t.getPrixBase())));
        table.getColumns().add(Composants.colonne("Prix option", t -> t.getType().getOption() + " : "
                + Format.montant(t.getPrixOption())));
        table.getColumns().add(Composants.colonne("État", t -> t.isActif() ? "Ouvert" : "Fermé"));
        table.getSelectionModel().selectedItemProperty().addListener((o, a, t) -> remplirFormulaire(t));

        GridPane formulaire = Composants.formulaire();
        formulaire.addRow(0, new Label("Nom"), nom, new Label("Type"), type);
        formulaire.addRow(1, new Label("Ouverture"), ouverture, new Label("Fermeture"), fermeture);
        formulaire.addRow(2, new Label("Prix de l'heure (DT)"), prixBase,
                new Label("Prix option (DT)"), prixOption);

        setContent(Composants.page(
                Composants.titre("Terrains"),
                table,
                Composants.titre("Terrain sélectionné ou nouveau terrain"),
                formulaire,
                Composants.aide("Option : prix d'UNE raquette pour le padel (le client choisit le nombre), prix de "
                        + "l'arbitre par match pour le foot 5. Prix de l'heure : un match de 90 min coûte 1,5 fois ce prix. "
                        + "Le type d'un terrain existant ne peut pas être modifié."),
                Composants.ligne(modifier, ajouter, basculer)));
    }

    public TextField champNom() {
        return nom;
    }

    public ComboBox<TypeTerrain> champType() {
        return type;
    }

    public ComboBox<LocalTime> champOuverture() {
        return ouverture;
    }

    public ComboBox<LocalTime> champFermeture() {
        return fermeture;
    }

    public TextField champPrixBase() {
        return prixBase;
    }

    public TextField champPrixOption() {
        return prixOption;
    }

    public Button boutonModifier() {
        return modifier;
    }

    public Button boutonAjouter() {
        return ajouter;
    }

    public Button boutonBasculer() {
        return basculer;
    }

    public void afficher(List<Terrain> terrains) {
        Composants.remplir(table, terrains);
    }

    /** Terrain sélectionné, ou null. */
    public Terrain selection() {
        return table.getSelectionModel().getSelectedItem();
    }

    private void remplirFormulaire(Terrain t) {
        if (t == null) {
            return;
        }
        nom.setText(t.getNom());
        type.setValue(t.getType());
        ouverture.setValue(t.getHeureOuverture());
        fermeture.setValue(t.getHeureFermeture());
        prixBase.setText(t.getPrixBase().toPlainString());
        prixOption.setText(t.getPrixOption().toPlainString());
    }
}
