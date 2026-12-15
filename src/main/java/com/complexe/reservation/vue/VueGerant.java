package com.complexe.reservation.vue;

import javafx.scene.Node;
import javafx.scene.control.TabPane;

/** Vue de l'espace du gérant : ses sept onglets. */
public final class VueGerant {

    private final TabPane onglets;

    public VueGerant(OngletPlanning planning, OngletRemboursements remboursements, OngletTerrains terrains,
                     OngletTarifsSaisonniers tarifsSaisonniers, OngletComptes comptes,
                     OngletStatistiques statistiques, OngletMessages messages) {
        onglets = new TabPane(planning, remboursements, terrains, tarifsSaisonniers, comptes, statistiques, messages);
    }

    public Node racine() {
        return onglets;
    }
}
