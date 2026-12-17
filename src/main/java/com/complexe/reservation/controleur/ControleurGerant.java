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
import java.util.List;
import javafx.scene.Node;

/** Espace du gérant : crée chaque onglet (vue) et son contrôleur. */
public final class ControleurGerant {

    private final VueGerant vue;
    private final List<ControleurOnglet> controleurs;

    public ControleurGerant(Application app, Utilisateur gerant) {
        OngletPlanning planning = new OngletPlanning();
        OngletRemboursements remboursements = new OngletRemboursements();
        OngletTerrains terrains = new OngletTerrains();
        OngletTarifsSaisonniers tarifsSaisonniers = new OngletTarifsSaisonniers();
        OngletComptes comptes = new OngletComptes();
        OngletStatistiques statistiques = new OngletStatistiques();
        OngletMessages messages = new OngletMessages();
        controleurs = List.of(
                new ControleurPlanning(planning, app, gerant),
                new ControleurRemboursements(remboursements, app, gerant),
                new ControleurTerrains(terrains, app, gerant),
                new ControleurTarifsSaisonniers(tarifsSaisonniers, app, gerant),
                new ControleurComptes(comptes, app, gerant),
                new ControleurStatistiques(statistiques, app, gerant),
                new ControleurMessages(messages, app, gerant));

        // Les contrôleurs sont branchés avant que les onglets soient affichés.
        vue = new VueGerant(planning, remboursements, terrains, tarifsSaisonniers, comptes, statistiques, messages);
    }

    public Node vue() {
        return vue.racine();
    }

    /** À la déconnexion : les onglets cessent d'écouter les événements. */
    public void fermer() {
        controleurs.forEach(ControleurOnglet::fermer);
    }
}
