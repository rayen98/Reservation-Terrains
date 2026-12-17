package com.complexe.reservation.vue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javafx.geometry.Pos;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;

/**
 * Rangée de boutons dont un seul est choisi à la fois, et toujours un : « À venir / Historique » du planning,
 * filtres des comptes, « Mois / Année / Depuis l'ouverture » des statistiques.
 *
 * @param <T> la valeur portée par chaque bouton
 */
public final class BoutonsChoix<T> extends HBox {

    private final ToggleGroup groupe = new ToggleGroup();
    private final Map<T, ToggleButton> boutons = new LinkedHashMap<>();
    private final Function<T, String> libelle;

    /** Le premier bouton est choisi au départ. */
    public BoutonsChoix(List<T> valeurs, Function<T, String> libelle) {
        super(8);
        this.libelle = libelle;
        setAlignment(Pos.CENTER_LEFT);
        for (T valeur : valeurs) {
            ToggleButton bouton = new ToggleButton(libelle.apply(valeur));
            bouton.getStyleClass().add("filtre");
            bouton.setToggleGroup(groupe);
            bouton.setUserData(valeur);
            boutons.put(valeur, bouton);
            getChildren().add(bouton);
        }
        boutons.get(valeurs.getFirst()).setSelected(true);
        // Recliquer sur le bouton choisi ne le désélectionne pas : il y a toujours un choix.
        groupe.selectedToggleProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau == null && ancien != null) {
                ancien.setSelected(true);
            }
        });
    }

    @SuppressWarnings("unchecked")
    public T valeur() {
        return (T) groupe.getSelectedToggle().getUserData();
    }

    /** Le contrôleur est prévenu à chaque changement de choix. */
    public void surChangement(Runnable action) {
        groupe.selectedToggleProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau != null) {
                Dialogues.executer(action);
            }
        });
    }

    /** Écrit un nombre sur le bouton, ex. « Historique (12) ». */
    public void afficherNombre(T valeur, int nombre) {
        boutons.get(valeur).setText(libelle.apply(valeur) + " (" + nombre + ")");
    }
}
