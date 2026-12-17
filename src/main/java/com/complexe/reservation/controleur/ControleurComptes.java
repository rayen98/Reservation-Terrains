package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.FenetresCompte;
import com.complexe.reservation.vue.FenetresCompte.FicheClient;
import com.complexe.reservation.vue.FenetresCompte.Inscription;
import com.complexe.reservation.vue.OngletComptes;
import com.complexe.reservation.vue.OngletComptes.Filtre;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Onglet « Clients » du gérant : liste des comptes filtrée (tous, actifs, suspendus, gérants),
 * modification d'un client, suspension, UC20 réactivation (RG09 : le compteur d'absences repart à zéro)
 * création d'un compte client (au comptoir) et d'un compte gérant.
 */
public final class ControleurComptes extends ControleurOnglet {

    private final OngletComptes vue;

    public ControleurComptes(OngletComptes vue, Application app, Utilisateur gerant) {
        super(vue, app, gerant);
        this.vue = vue;
        lier(vue.boutonModifier(), this::modifier);
        lier(vue.boutonSuspendre(), this::suspendre);
        lier(vue.boutonReactiver(), this::reactiver);
        lier(vue.boutonCreerClient(), this::creerClient);
        lier(vue.boutonCreerGerant(), this::creerGerant);
        lier(vue.boutonActualiser(), this::rafraichir);
        vue.surChangementFiltre(this::rafraichir);
    }

    @Override
    protected void rafraichir() {
        List<Utilisateur> clients = app.comptes().listerClients(utilisateur);
        List<Utilisateur> gerants = app.comptes().listerGerants(utilisateur);
        List<Utilisateur> suspendus = clients.stream().filter(Utilisateur::isSuspendu).toList();
        List<Utilisateur> actifs = clients.stream().filter(u -> !u.isSuspendu()).toList();

        Map<Filtre, Integer> compteurs = new EnumMap<>(Filtre.class);
        compteurs.put(Filtre.TOUS, clients.size());
        compteurs.put(Filtre.ACTIFS, actifs.size());
        compteurs.put(Filtre.SUSPENDUS, suspendus.size());
        compteurs.put(Filtre.GERANTS, gerants.size());
        vue.afficherCompteurs(compteurs);

        List<Utilisateur> affiches = switch (vue.filtre()) {
            case TOUS -> clients;
            case ACTIFS -> actifs;
            case SUSPENDUS -> suspendus;
            case GERANTS -> gerants;
        };
        vue.afficher(affiches, app.reservations().nombreReservationsParClient(utilisateur));
    }

    private void modifier() {
        Utilisateur client = selection();
        if (client == null) {
            return;
        }
        FenetresCompte.modificationClient(client, fiche -> enregistrer(client.getId(), fiche)).ifPresent(c -> {
            Dialogues.info("Le compte de " + c.nomComplet() + " a été modifié.");
            rafraichir();
        });
    }

    private Utilisateur enregistrer(int clientId, FicheClient fiche) {
        return app.comptes().modifierClient(utilisateur, clientId, fiche.nom(), fiche.prenom(), fiche.email(),
                fiche.telephone(), fiche.profil(), fiche.nouveauMotDePasse());
    }

    private void suspendre() {
        Utilisateur client = selection();
        if (client != null && Dialogues.confirmer("Suspendre le compte de " + client.nomComplet()
                + " ? Il ne pourra plus réserver tant que vous ne l'aurez pas réactivé.")) {
            app.comptes().suspendreCompte(utilisateur, client.getId());
            rafraichir();
        }
    }

    private void reactiver() {
        Utilisateur client = selection();
        if (client != null && Dialogues.confirmer("Réactiver le compte de " + client.nomComplet()
                + " ? Son compteur d'absences sera remis à zéro.")) {
            app.comptes().reactiverCompte(utilisateur, client.getId());
            rafraichir();
        }
    }

    private void creerClient() {
        FenetresCompte.creationClient(saisie -> app.comptes().creerClient(utilisateur, saisie.nom(), saisie.prenom(),
                saisie.email(), saisie.telephone(), confirme(saisie), saisie.profil())).ifPresent(c -> {
            Dialogues.info("Compte client créé pour " + c.nomComplet() + " (" + c.getEmail() + ").");
            rafraichir();
        });
    }

    private void creerGerant() {
        FenetresCompte.creationGerant(saisie -> app.comptes().creerGerant(utilisateur, saisie.nom(), saisie.prenom(),
                saisie.email(), saisie.telephone(), confirme(saisie))).ifPresent(g -> {
            Dialogues.info("Compte gérant créé pour " + g.nomComplet() + " (" + g.getEmail() + ").");
            rafraichir();
        });
    }

    /** Le mot de passe saisi, s'il est identique à sa confirmation. */
    private static String confirme(Inscription saisie) {
        if (!saisie.motDePasse().equals(saisie.confirmation())) {
            throw new RegleMetierException("COMPTE", "Les deux mots de passe ne sont pas identiques");
        }
        return saisie.motDePasse();
    }

    /** Compte sélectionné, ou null avec un message. */
    private Utilisateur selection() {
        Utilisateur compte = vue.selection();
        if (compte == null) {
            Dialogues.info("Sélectionnez d'abord un compte dans la liste.");
            return null;
        }
        return compte;
    }
}
