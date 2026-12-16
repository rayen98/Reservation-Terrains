package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Notification;
import com.complexe.reservation.modele.util.Format;
import java.util.List;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Vue UC17 : onglet « Notifications » (client : les siennes ; gérant : celles des gérants). */
public final class OngletMessages extends Onglet {

    private final ListView<String> messages = new ListView<>();
    private final Button actualiser = Composants.bouton("Actualiser");

    public OngletMessages() {
        super("Notifications");
        messages.setPlaceholder(new Label("Aucune notification"));
        VBox.setVgrow(messages, Priority.ALWAYS);
        setContent(Composants.page(
                Composants.ligne(Composants.titre("Notifications"), Composants.espace(), actualiser),
                messages));
    }

    public Button boutonActualiser() {
        return actualiser;
    }

    public void afficher(List<Notification> notifications) {
        messages.getItems().setAll(notifications.stream().map(OngletMessages::ligne).toList());
    }

    private static String ligne(Notification n) {
        return Format.date(n.getDateEnvoi().toLocalDate()) + " " + Format.heure(n.getDateEnvoi().toLocalTime())
                + "  -  " + n.getMessage();
    }
}
