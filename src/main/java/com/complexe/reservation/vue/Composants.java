package com.complexe.reservation.vue;

import java.util.Collection;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Petites briques d'interface réutilisées par tous les écrans. */
final class Composants {

    private Composants() {
    }

    static <T> TableColumn<T, String> colonne(String titre, Function<T, Object> valeur) {
        TableColumn<T, String> colonne = new TableColumn<>(titre);
        colonne.setCellValueFactory(c -> {
            Object v = valeur.apply(c.getValue());
            return new ReadOnlyStringWrapper(v == null ? "" : String.valueOf(v));
        });
        return colonne;
    }

    static <T> TableView<T> table(String vide) {
        TableView<T> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label(vide));
        VBox.setVgrow(table, Priority.ALWAYS);
        return table;
    }

    static <T> void remplir(TableView<T> table, Collection<T> lignes) {
        table.setItems(FXCollections.observableArrayList(lignes));
    }

    static Label titre(String texte) {
        Label titre = new Label(texte);
        titre.getStyleClass().add("titre-section");
        return titre;
    }

    static Label aide(String texte) {
        Label aide = new Label(texte);
        aide.getStyleClass().add("aide");
        aide.setWrapText(true);
        return aide;
    }

    /** Bouton sans action : c'est le contrôleur qui lui en donne une. */
    static Button bouton(String texte) {
        return new Button(texte);
    }

    static Button boutonPrincipal(String texte) {
        Button bouton = bouton(texte);
        bouton.getStyleClass().add("principal");
        return bouton;
    }

    /** Bouton dont l'action est fournie par le contrôleur ; une erreur s'affiche sans planter. */
    static Button bouton(String texte, Runnable action) {
        Button bouton = bouton(texte);
        bouton.setOnAction(e -> Dialogues.executer(action));
        return bouton;
    }

    static Button boutonPrincipal(String texte, Runnable action) {
        Button bouton = bouton(texte, action);
        bouton.getStyleClass().add("principal");
        return bouton;
    }

    static HBox ligne(Node... elements) {
        HBox ligne = new HBox(10, elements);
        ligne.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        return ligne;
    }

    static Region espace() {
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        return espace;
    }

    static GridPane formulaire() {
        GridPane grille = new GridPane();
        grille.setHgap(10);
        grille.setVgap(8);
        return grille;
    }

    static VBox page(Node... elements) {
        VBox page = new VBox(12, elements);
        page.setPadding(new Insets(16));
        return page;
    }
}
