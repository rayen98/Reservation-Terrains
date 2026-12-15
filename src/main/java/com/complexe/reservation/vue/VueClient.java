package com.complexe.reservation.vue;

import javafx.scene.Node;
import javafx.scene.control.TabPane;

/** Vue de l'espace du client connecté : ses quatre onglets. */
public final class VueClient {

    private final TabPane onglets;

    public VueClient(OngletReserver reserver, OngletMesReservations mesReservations, OngletCompte compte,
                     OngletMessages messages) {
        onglets = new TabPane(reserver, mesReservations, compte, messages);
    }

    public Node racine() {
        return onglets;
    }
}
