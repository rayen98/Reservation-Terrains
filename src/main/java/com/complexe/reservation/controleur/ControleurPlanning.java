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
import com.complexe.reservation.vue.OngletPlanning.Periode;
import com.complexe.reservation.vue.Saisie;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Planning au comptoir : les réservations à venir (ou l'historique des jours passés) dans un seul tableau,
 * par date ; le gérant va directement à une date. UC08 Encaisser, UC13 Absence, UC09 Annuler (à la demande du client).
 * L'arrivée n'est plus saisie : une réservation payée passe seule à « terminée » au début du match.
 */
public final class ControleurPlanning extends ControleurOnglet {

    private final OngletPlanning vue;
    private Map<Integer, String> terrains = Map.of();
    private final Map<Integer, Utilisateur> clients = new HashMap<>();

    public ControleurPlanning(OngletPlanning vue, Application app, Utilisateur gerant) {
        super(vue, app, gerant);
        this.vue = vue;

        // Date choisie dans le calendrier, ou tapée puis Entrée.
        vue.champJour().valueProperty().addListener((o, a, n) -> {
            if (n != null) {
                Dialogues.executer(() -> allerAu(n));
            }
        });
        lier(vue.boutonAller(), this::allerAuJourSaisi);
        lier(vue.boutonAujourdhui(), () -> changerJour(LocalDate.now()));
        lier(vue.boutonActualiser(), this::rafraichir);
        lier(vue.boutonEncaisser(), this::encaisser);
        lier(vue.boutonAbsence(), this::absence);
        lier(vue.boutonAnnuler(), this::annuler);
        vue.surChangementPeriode(this::rafraichir);
        suivreLesEvenements(); // ex. un match payé commence : la ligne passe seule à « terminée »
    }

    @Override
    protected void rafraichir() {
        terrains = nomsTerrains();
        clients.clear();
        List<Reservation> aVenir = app.reservations().planning(utilisateur);
        List<Reservation> historique = app.reservations().historique(utilisateur);
        vue.afficherCompteurs(aVenir.size(), historique.size());
        vue.afficher(vue.periode() == Periode.HISTORIQUE ? historique : aVenir, terrains, this::client);
    }

    private Utilisateur client(Reservation r) {
        return clients.computeIfAbsent(r.getClientId(), id -> app.comptes().trouver(id));
    }

    /** Date tapée au clavier : la lire la met dans le champ, et si elle a changé, l'écouteur du champ y va déjà. */
    private void allerAuJourSaisi() {
        LocalDate avant = vue.champJour().getValue();
        LocalDate date = Saisie.valeur(vue.champJour(), "Aller au");
        if (date.equals(avant)) {
            allerAu(date);
        }
    }

    /** Met la date dans le champ ; si elle y était déjà, l'écouteur du champ ne réagit pas : on y va ici. */
    private void changerJour(LocalDate date) {
        if (date.equals(vue.champJour().getValue())) {
            allerAu(date);
        } else {
            vue.champJour().setValue(date);
        }
    }

    private void allerAu(LocalDate date) {
        if (vue.allerAu(date).isEmpty()) {
            Dialogues.info(vue.periode() == Periode.HISTORIQUE
                    ? "Aucune réservation passée jusqu'au " + Format.date(date) + "."
                    : "Aucune réservation à partir du " + Format.date(date) + ".");
        }
    }

    private Optional<Reservation> selection() {
        Reservation r = vue.selection();
        if (r == null) {
            Dialogues.info("Sélectionnez d'abord une réservation dans le planning.");
        }
        return Optional.ofNullable(r);
    }

    /**
     * UC08 : le montant détaillé est affiché avant validation. Pour un match d'abonnement, c'est tout le mois
     * qui est encaissé (UC11).
     */
    private void encaisser() {
        selection().ifPresent(r -> {
            List<Reservation> lot = app.reservations().aEncaisser(utilisateur, r.getId());
            BigDecimal total = lot.stream().map(Reservation::getPrixTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            String detail = lot.size() > 1
                    ? "Abonnement d'un mois : " + lot.size() + " matchs payés en une fois ("
                            + lot.stream().map(m -> Format.date(m.getDate())).collect(Collectors.joining(", "))
                            + "). L'abonnement devient actif."
                    : "Terrain " + terrains.get(r.getTerrainId()) + ", " + r.getDuree() + " min"
                            + (Onglet.options(r).equals("-") ? "" : " + " + Onglet.options(r).toLowerCase());
            if (Dialogues.confirmer("Encaisser " + Format.montant(total) + " en espèces de "
                    + client(r).nomComplet() + " ?\n" + detail)) {
                app.reservations().encaisser(utilisateur, r.getId());
                Dialogues.info("Paiement enregistré. Le client reçoit une confirmation.");
                rafraichir();
            }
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
