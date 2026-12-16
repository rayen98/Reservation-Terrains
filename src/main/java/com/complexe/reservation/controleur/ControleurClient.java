package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.vue.OngletCompte;
import com.complexe.reservation.vue.OngletMesReservations;
import com.complexe.reservation.vue.OngletMessages;
import com.complexe.reservation.vue.OngletReserver;
import com.complexe.reservation.vue.VueClient;
import javafx.scene.Node;

/** Espace du client connecté : crée chaque onglet (vue) et son contrôleur. */
public final class ControleurClient {

    private final VueClient vue;

    /** @param majBandeau met à jour le nom affiché en haut après une modification de « Mon compte » */
    public ControleurClient(Application app, Utilisateur client, Runnable majBandeau) {
        OngletReserver reserver = new OngletReserver();
        new ControleurReserver(reserver, app, client);
        OngletMesReservations mesReservations = new OngletMesReservations();
        new ControleurMesReservations(mesReservations, app, client);
        OngletCompte compte = new OngletCompte();
        new ControleurCompte(compte, app, client, majBandeau);
        OngletMessages messages = new OngletMessages();
        new ControleurMessages(messages, app, client);

        // Les contrôleurs sont branchés avant que les onglets soient affichés.
        vue = new VueClient(reserver, mesReservations, compte, messages);
    }

    public Node vue() {
        return vue.racine();
    }
}
