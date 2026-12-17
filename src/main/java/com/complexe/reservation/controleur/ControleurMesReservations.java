package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutReservation;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.service.DemandeReservation;
import com.complexe.reservation.modele.tarif.option.Prestation;
import com.complexe.reservation.modele.util.Format;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.FenetreModification;
import com.complexe.reservation.vue.OngletMesReservations;
import java.util.List;

/** UC10 Consulter ses réservations, RG15 Modifier, UC09 Annuler, et suivi des listes d'attente (UC07). */
public final class ControleurMesReservations extends ControleurOnglet {

    private final OngletMesReservations vue;

    public ControleurMesReservations(OngletMesReservations vue, Application app, Utilisateur client) {
        super(vue, app, client);
        this.vue = vue;
        suivreLesEvenements(); // ex. une place se libère en liste d'attente
        lier(vue.boutonModifier(), this::modifier);
        lier(vue.boutonAnnuler(), this::annuler);
        lier(vue.boutonActualiser(), this::rafraichir);
    }

    /**
     * RG15 : la fenêtre ne s'ouvre que si la réservation est modifiable (non payée, match pas commencé).
     * Le nouveau prix est affiché à chaque changement, avant l'enregistrement.
     */
    private void modifier() {
        Reservation selection = vue.selection();
        if (selection == null) {
            Dialogues.info("Sélectionnez d'abord une réservation dans la liste.");
            return;
        }
        Reservation r = app.reservations().verifierModifiable(utilisateur, selection.getId());
        List<Terrain> terrains = app.terrains().listerActifs(r.getTypeTerrain());
        FenetreModification.ouvrir(r, terrains,
                choix -> {
                    Prestation prestation = app.reservations().devis(utilisateur, demande(choix));
                    return prestation.description() + "\nNouveau total à payer sur place : "
                            + Format.montant(prestation.prix());
                },
                choix -> app.reservations().modifier(utilisateur, r.getId(), demande(choix)))
                .ifPresent(m -> {
                    Dialogues.info("Réservation n°" + m.getId() + " modifiée : " + Format.date(m.getDate()) + " à "
                            + Format.heure(m.getHeureDebut()) + ", " + m.getDuree() + " min, "
                            + Format.montant(m.getPrixTotal()) + ".\n\nLe paiement se fait sur place, en espèces, "
                            + "auprès du gérant, avant le début du match.");
                    rafraichir();
                });
    }

    private static DemandeReservation demande(FenetreModification.Choix choix) {
        TypeTerrain type = choix.terrain().getType();
        return new DemandeReservation(choix.terrain().getId(), choix.date(), choix.heure(), Reservation.DUREE_MATCH,
                choix.joueurs(), type == TypeTerrain.PADEL ? choix.raquettes() : 0,
                choix.arbitre() && type == TypeTerrain.FOOT5);
    }

    @Override
    protected void rafraichir() {
        vue.afficher(app.reservations().reservationsDuClient(utilisateur), nomsTerrains(),
                app.listeAttente().inscriptionsDuClient(utilisateur), app.listeAttente()::position);
    }

    /** UC09 : les conditions sont affichées avant la confirmation. */
    private void annuler() {
        Reservation r = vue.selection();
        if (r == null) {
            Dialogues.info("Sélectionnez d'abord une réservation dans la liste.");
            return;
        }
        String conditions = r.getStatut() == StatutReservation.PAYEE
                ? "Elle est payée : vous serez remboursé à 100 % (" + Format.montant(r.getPrixTotal())
                + "), en espèces, au comptoir."
                : "Elle n'est pas payée : l'annulation est sans frais.";
        if (Dialogues.confirmer("Annuler la réservation n°" + r.getId() + " du " + Format.date(r.getDate()) + " à "
                + Format.heure(r.getHeureDebut()) + " ?\n" + conditions)) {
            app.reservations().annuler(utilisateur, r.getId());
            Dialogues.info("Réservation annulée.");
            rafraichir();
        }
    }
}
