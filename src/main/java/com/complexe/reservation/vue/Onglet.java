package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Reservation;
import javafx.scene.control.Tab;

/**
 * Vue d'un onglet (client ou gérant). Elle affiche les données qu'on lui donne ;
 * son contrôleur indique quoi recharger chaque fois que l'onglet est affiché.
 */
public abstract class Onglet extends Tab {

    private Runnable rafraichissement = () -> {
    };

    protected Onglet(String titre) {
        super(titre);
        setClosable(false);
        setOnSelectionChanged(e -> {
            if (isSelected()) {
                Dialogues.executer(rafraichissement);
            }
        });
    }

    /** Appelé par le contrôleur : action exécutée chaque fois que l'onglet est affiché. */
    public void surAffichage(Runnable action) {
        this.rafraichissement = action;
    }

    public static String options(Reservation r) {
        if (r.isAvecRaquettes()) {
            return r.getNbRaquettes() + (r.getNbRaquettes() > 1 ? " raquettes" : " raquette");
        }
        return r.isAvecArbitre() ? "Arbitre" : "-";
    }
}
