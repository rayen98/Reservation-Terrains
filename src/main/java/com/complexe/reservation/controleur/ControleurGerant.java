package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.vue.OngletComptes;
import com.complexe.reservation.vue.OngletMessages;
import com.complexe.reservation.vue.OngletPlanning;
import com.complexe.reservation.vue.OngletRemboursements;
import com.complexe.reservation.vue.OngletStatistiques;
import com.complexe.reservation.vue.OngletTarifsSaisonniers;
import com.complexe.reservation.vue.OngletTerrains;
import com.complexe.reservation.vue.VueGerant;
import javafx.scene.Node;

/** Espace du gérant : crée chaque onglet (vue) et son contrôleur. */
public final class ControleurGerant {

    private final VueGerant vue;

    public ControleurGerant(Application app, Utilisateur gerant) {
        OngletPlanning planning = new OngletPlanning();
        new ControleurPlanning(planning, app, gerant);
        OngletRemboursements remboursements = new OngletRemboursements();
        new ControleurRemboursements(remboursements, app, gerant);
        OngletTerrains terrains = new OngletTerrains();
        new ControleurTerrains(terrains, app, gerant);
        OngletTarifsSaisonniers tarifsSaisonniers = new OngletTarifsSaisonniers();
        new ControleurTarifsSaisonniers(tarifsSaisonniers, app, gerant);
        OngletComptes comptes = new OngletComptes();
        new ControleurComptes(comptes, app, gerant);
        OngletStatistiques statistiques = new OngletStatistiques();
        new ControleurStatistiques(statistiques, app, gerant);
        OngletMessages messages = new OngletMessages();
        new ControleurMessages(messages, app, gerant);

        // Les contrôleurs sont branchés avant que les onglets soient affichés.
        vue = new VueGerant(planning, remboursements, terrains, tarifsSaisonniers, comptes, statistiques, messages);
    }

    public Node vue() {
        return vue.racine();
    }
}
