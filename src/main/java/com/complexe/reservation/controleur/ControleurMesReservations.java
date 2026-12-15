package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutReservation;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.util.Format;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.OngletMesReservations;

/** UC10 Consulter ses réservations, UC09 Annuler, et suivi des listes d'attente (UC07). */
public final class ControleurMesReservations extends ControleurOnglet {

    private final OngletMesReservations vue;

    public ControleurMesReservations(OngletMesReservations vue, Application app, Utilisateur client) {
        super(vue, app, client);
        this.vue = vue;
        lier(vue.boutonAnnuler(), this::annuler);
        lier(vue.boutonActualiser(), this::rafraichir);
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
