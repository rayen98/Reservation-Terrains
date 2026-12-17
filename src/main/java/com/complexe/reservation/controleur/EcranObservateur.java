package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.evenement.EvenementReservation;
import com.complexe.reservation.modele.evenement.ObservateurReservation;
import com.complexe.reservation.vue.Dialogues;
import javafx.application.Platform;
import javafx.scene.control.Tab;

/**
 * Pattern Observer, côté écran : l'onglet affiché se recharge dès qu'un événement est publié (réservation,
 * paiement, annulation, absence, match terminé, place libérée…). Les services ne connaissent pas l'interface :
 * ils publient, et l'écran ouvert se met à jour tout seul.
 * <p>
 * Exemples : le gérant regarde le planning quand un match payé commence, la ligne passe à « terminée » ;
 * il regarde les statistiques (UC16) quand un paiement est encaissé, le chiffre d'affaires change.
 * <p>
 * Un onglet caché ne fait rien : il se recharge déjà chaque fois qu'on l'ouvre.
 */
final class EcranObservateur implements ObservateurReservation {

    private final Tab onglet;
    private final Runnable rafraichir;

    EcranObservateur(Tab onglet, Runnable rafraichir) {
        this.onglet = onglet;
        this.rafraichir = rafraichir;
    }

    @Override
    public void surEvenement(EvenementReservation evenement) {
        if (onglet.isSelected()) {
            // Après l'action en cours (sur le thread JavaFX), pour ne pas recharger l'écran au milieu d'un clic.
            Platform.runLater(() -> Dialogues.silencieux(rafraichir));
        }
    }
}
