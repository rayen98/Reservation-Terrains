package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Paiement;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutReservation;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.util.Format;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.Onglet;
import com.complexe.reservation.vue.OngletPlanning;
import com.complexe.reservation.vue.Saisie;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Planning du jour au comptoir : UC08 Encaisser, UC12 Arrivée, UC13 Absence, UC09 Annuler (à la demande du client).
 */
public final class ControleurPlanning extends ControleurOnglet {

    private final OngletPlanning vue;
    private Map<Integer, String> terrains = Map.of();
    private final Map<Integer, Utilisateur> clients = new HashMap<>();

    public ControleurPlanning(OngletPlanning vue, Application app, Utilisateur gerant) {
        super(vue, app, gerant);
        this.vue = vue;

        vue.champJour().valueProperty().addListener((o, a, n) -> {
            if (n != null) {
                Dialogues.executer(this::rafraichir);
            }
        });
        lier(vue.boutonPrecedent(), () -> decaler(-1));
        lier(vue.boutonAujourdhui(), () -> vue.champJour().setValue(LocalDate.now()));
        lier(vue.boutonSuivant(), () -> decaler(1));
        lier(vue.boutonActualiser(), this::rafraichir);
        lier(vue.boutonEncaisser(), this::encaisser);
        lier(vue.boutonArrivee(), this::arrivee);
        lier(vue.boutonAbsence(), this::absence);
        lier(vue.boutonAnnuler(), this::annuler);
    }

    @Override
    protected void rafraichir() {
        terrains = nomsTerrains();
        clients.clear();
        vue.afficher(app.reservations().planning(utilisateur, Saisie.valeur(vue.champJour(), "Jour")),
                terrains, this::client);
    }

    private Utilisateur client(Reservation r) {
        return clients.computeIfAbsent(r.getClientId(), id -> app.comptes().trouver(id));
    }

    private void decaler(int jours) {
        vue.champJour().setValue(Saisie.valeur(vue.champJour(), "Jour").plusDays(jours));
    }

    private Optional<Reservation> selection() {
        Reservation r = vue.selection();
        if (r == null) {
            Dialogues.info("Sélectionnez d'abord une réservation dans le planning.");
        }
        return Optional.ofNullable(r);
    }

    /** UC08 : le montant détaillé est affiché avant validation. */
    private void encaisser() {
        selection().ifPresent(r -> {
            String detail = "Terrain " + terrains.get(r.getTerrainId()) + ", " + r.getDuree() + " min"
                    + (Onglet.options(r).equals("-") ? "" : " + " + Onglet.options(r).toLowerCase());
            if (Dialogues.confirmer("Encaisser " + Format.montant(r.getPrixTotal()) + " en espèces de "
                    + client(r).nomComplet() + " ?\n" + detail)) {
                app.reservations().encaisser(utilisateur, r.getId());
                Dialogues.info("Paiement enregistré. Le client reçoit une confirmation.");
                rafraichir();
            }
        });
    }

    private void arrivee() {
        selection().ifPresent(r -> {
            app.reservations().enregistrerArrivee(utilisateur, r.getId());
            rafraichir();
        });
    }

    private void absence() {
        selection().ifPresent(r -> {
            if (Dialogues.confirmer("Déclarer l'absence de " + client(r).nomComplet()
                    + " ? La réservation ne sera pas remboursée.")) {
                app.reservations().declarerAbsence(utilisateur, r.getId());
                Utilisateur client = app.comptes().trouver(r.getClientId());
                Dialogues.info("Absence enregistrée (" + client.getNbAbsences() + "/"
                        + Utilisateur.ABSENCES_AVANT_SUSPENSION + ")."
                        + (client.isSuspendu() ? "\nLe compte du client est maintenant suspendu." : ""));
                rafraichir();
            }
        });
    }

    /** UC09 à la demande du client, au comptoir. */
    private void annuler() {
        selection().ifPresent(r -> {
            String conditions = r.getStatut() == StatutReservation.PAYEE
                    ? "Remboursement de " + Format.montant(r.getPrixTotal()) + " à remettre en espèces."
                    : "Annulation sans frais.";
            if (Dialogues.confirmer("Annuler la réservation n°" + r.getId() + " de " + client(r).nomComplet()
                    + " ?\n" + conditions)) {
                Optional<Paiement> remboursement = app.reservations().annuler(utilisateur, r.getId());
                Dialogues.info(remboursement.isPresent()
                        ? "Réservation annulée. Remettez " + Format.montant(remboursement.get().getMontant())
                        + " au client, puis marquez-le comme remis dans l'onglet Remboursements."
                        : "Réservation annulée.");
                rafraichir();
            }
        });
    }
}
