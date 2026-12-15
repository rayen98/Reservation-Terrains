package com.complexe.reservation.vue;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.repository.AccesDonneesException;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Boîtes de dialogue et exécution protégée des actions (ENF06, ENF07) :
 * aucune erreur ne fait planter l'application, chaque refus est expliqué en clair.
 */
public final class Dialogues {

    private static final System.Logger LOG = System.getLogger(Dialogues.class.getName());

    /** Remplaçable dans les tests pour ne pas ouvrir de fenêtre bloquante. */
    static Consumer<String> afficheurErreur = Dialogues::alerteErreur;
    static Consumer<String> afficheurInfo = message -> alerte(Alert.AlertType.INFORMATION, "Information", message);
    static java.util.function.Predicate<String> confirmation = Dialogues::alerteConfirmation;

    private Dialogues() {
    }

    /** Exécute une action de l'utilisateur ; une règle non respectée ou une panne s'affiche sans planter. */
    public static void executer(Runnable action) {
        try {
            action.run();
        } catch (RegleMetierException e) {
            erreur(e.getMessage());
        } catch (AccesDonneesException e) {
            LOG.log(System.Logger.Level.ERROR, e.getMessage(), e);
            erreur("La base de données ne répond pas. Vérifiez que MySQL est démarré dans XAMPP.\n\n" + e.getMessage());
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.ERROR, "Erreur inattendue", e);
            erreur("Erreur inattendue : " + e.getMessage());
        }
    }

    /** Pour les tâches de fond : l'erreur est seulement journalisée. */
    public static void silencieux(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Tâche de fond en échec : " + e.getMessage(), e);
        }
    }

    public static void erreur(String message) {
        afficheurErreur.accept(message);
    }

    public static void info(String message) {
        afficheurInfo.accept(message);
    }

    public static boolean confirmer(String question) {
        return confirmation.test(question);
    }

    /**
     * Fenêtre modale de saisie (connexion, création de compte, modification d'une réservation) : l'action
     * s'exécute au clic sur OK ; tant qu'elle échoue, la fenêtre reste ouverte avec le motif (ENF07).
     */
    static <T> Optional<T> fenetre(String titre, String libelleOk, Node contenu, Supplier<T> action) {
        Dialog<T> dialogue = new Dialog<>();
        dialogue.setTitle(titre);
        ButtonType ok = new ButtonType(libelleOk, ButtonBar.ButtonData.OK_DONE);
        dialogue.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);

        Label erreur = new Label();
        erreur.getStyleClass().add("erreur");
        erreur.setWrapText(true);
        erreur.setMaxWidth(380);
        VBox corps = new VBox(12, contenu, erreur);
        dialogue.getDialogPane().setContent(corps);

        AtomicReference<T> resultat = new AtomicReference<>();
        Button boutonOk = (Button) dialogue.getDialogPane().lookupButton(ok);
        boutonOk.addEventFilter(ActionEvent.ACTION, e -> {
            try {
                resultat.set(action.get());
            } catch (RegleMetierException ex) {
                erreur.setText(ex.getMessage());
                e.consume();
            } catch (RuntimeException ex) {
                erreur.setText("Erreur : " + ex.getMessage());
                e.consume();
            }
        });
        dialogue.setResultConverter(bouton -> bouton == ok ? resultat.get() : null);
        return dialogue.showAndWait();
    }

    private static void alerteErreur(String message) {
        Alert alerte = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alerte.setTitle("Action refusée");
        alerte.setHeaderText(null);
        alerte.showAndWait();
    }

    private static void alerte(Alert.AlertType type, String titre, String message) {
        Alert alerte = new Alert(type, message, ButtonType.OK);
        alerte.setTitle(titre);
        alerte.setHeaderText(null);
        alerte.showAndWait();
    }

    private static boolean alerteConfirmation(String question) {
        Alert alerte = new Alert(Alert.AlertType.CONFIRMATION, question, ButtonType.YES, ButtonType.NO);
        alerte.setTitle("Confirmation");
        alerte.setHeaderText(null);
        return alerte.showAndWait().filter(ButtonType.YES::equals).isPresent();
    }
}
