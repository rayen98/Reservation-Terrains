package com.complexe.reservation.vue;

import java.time.LocalDate;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.layout.HBox;

/**
 * Choix d'un jour : ◀ (jour précédent), le calendrier, ▶ (jour suivant). On ne recule pas avant aujourd'hui
 * et on n'avance pas au-delà de {@code joursMax} jours. Le contrôleur écoute {@link #champDate()} pour recharger
 * l'écran quand le jour change (par les flèches, le calendrier ou une date tapée).
 */
public final class SelecteurJour extends HBox {

    private final DatePicker date = Saisie.date(LocalDate.now());
    private final Button precedent = Composants.bouton("◀");
    private final Button suivant = Composants.bouton("▶");
    private final int joursMax;

    public SelecteurJour(int joursMax) {
        super(6);
        this.joursMax = joursMax;
        setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        getChildren().addAll(precedent, date, suivant);

        // Réactions purement visuelles : les flèches changent seulement la date affichée.
        precedent.setOnAction(e -> decaler(-1));
        suivant.setOnAction(e -> decaler(1));
        date.valueProperty().addListener((o, a, n) -> majFleches());
        majFleches();
    }

    public DatePicker champDate() {
        return date;
    }

    private void decaler(int jours) {
        if (date.getValue() != null) {
            date.setValue(date.getValue().plusDays(jours));
        }
    }

    private void majFleches() {
        LocalDate jour = date.getValue();
        LocalDate aujourdhui = LocalDate.now();
        precedent.setDisable(jour == null || !jour.isAfter(aujourdhui));
        suivant.setDisable(jour == null || !jour.isBefore(aujourdhui.plusDays(joursMax)));
    }
}
