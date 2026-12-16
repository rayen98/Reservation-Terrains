package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.InscriptionAttente;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.service.Creneau;
import com.complexe.reservation.modele.service.DemandeReservation;
import com.complexe.reservation.modele.service.ReservationService;
import com.complexe.reservation.modele.service.ResultatRecurrence;
import com.complexe.reservation.modele.tarif.option.Prestation;
import com.complexe.reservation.modele.util.Format;
import com.complexe.reservation.vue.CreneauxTerrain;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.OngletReserver;
import com.complexe.reservation.vue.OngletReserver.CreneauChoisi;
import com.complexe.reservation.vue.Saisie;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * UC04 Réserver un créneau, UC05 prix, UC06 options, UC07 liste d'attente (scénario A1),
 * UC18 réservation récurrente, UC11 abonnement. Le client choisit seulement la date, puis clique sur une heure d'un terrain ;
 * la durée est toujours de 90 minutes.
 */
public final class ControleurReserver extends ControleurOnglet {

    private final OngletReserver vue;
    /** Jour et créneaux actuellement affichés (ceux sur lesquels le client clique). */
    private LocalDate jourAffiche;
    private List<CreneauxTerrain> creneauxAffiches = List.of();

    public ControleurReserver(OngletReserver vue, Application app, Utilisateur client) {
        super(vue, app, client);
        this.vue = vue;

        vue.groupeCreneaux().selectedToggleProperty().addListener((o, a, n) -> creneauChoisi(vue.creneauChoisi()));
        vue.champJoueurs().valueProperty().addListener((o, a, n) -> majRecapitulatif());
        vue.champRaquettes().valueProperty().addListener((o, a, n) -> majRecapitulatif());
        vue.caseArbitre().selectedProperty().addListener((o, a, n) -> majRecapitulatif());
        // Changer de date (calendrier, ◀ / ▶ ou date tapée) suffit : les disponibilités s'affichent aussitôt.
        vue.champDate().valueProperty().addListener((o, a, n) -> {
            if (n != null) {
                Dialogues.executer(this::chercher);
            }
        });

        lier(vue.boutonAttente(), this::inscrireEnAttente);
        lier(vue.boutonConfirmer(), this::confirmer);
        lier(vue.boutonAbonner(), this::abonner);
    }

    /** À chaque affichage de l'onglet, les disponibilités sont rechargées (l'heure choisie est gardée). */
    @Override
    protected void rafraichir() {
        chercher();
    }

    /** UC04 étapes 1-2 : tous les terrains ouverts, avec l'état de chacune de leurs heures de début ce jour-là. */
    private void chercher() {
        LocalDate jour = Saisie.valeur(vue.champDate(), "Date");
        List<CreneauxTerrain> parTerrain = app.terrains().lister().stream()
                .filter(Terrain::isActif)
                .map(t -> new CreneauxTerrain(t, app.reservations().creneaux(t.getId(), jour)))
                .toList();
        jourAffiche = jour;
        creneauxAffiches = parTerrain;
        vue.afficherCreneaux(jour, parTerrain);
    }

    /** Adapte joueurs et options au terrain ; une heure rouge propose la liste d'attente (UC07, A1). */
    private void creneauChoisi(CreneauChoisi choix) {
        vue.afficherCreneauChoisi(choix, choix != null && !choix.libre() && typeComplet(choix));
        majRecapitulatif();
    }

    /** Vrai si, à cette heure, aucun terrain du même type n'est libre. */
    private boolean typeComplet(CreneauChoisi choix) {
        return creneauxAffiches.stream()
                .filter(l -> l.terrain().getType() == choix.terrain().getType())
                .flatMap(l -> l.creneaux().stream())
                .filter(c -> c.heure().equals(choix.heure()))
                .noneMatch(Creneau::estLibre);
    }

    private CreneauChoisi choixObligatoire() {
        CreneauChoisi choix = vue.creneauChoisi();
        if (choix == null || jourAffiche == null) {
            throw new RegleMetierException("SAISIE", "Cliquez d'abord sur une heure libre (en vert) d'un terrain");
        }
        return choix;
    }

    private DemandeReservation demande() {
        CreneauChoisi choix = choixObligatoire();
        Terrain terrain = choix.terrain();
        boolean padel = terrain.getType() == TypeTerrain.PADEL;
        return new DemandeReservation(terrain.getId(), jourAffiche, choix.heure(), Reservation.DUREE_MATCH,
                vue.champJoueurs().getValue(),
                padel ? vue.champRaquettes().getValue() : 0,
                !padel && vue.caseArbitre().isSelected());
    }

    /** UC04 étape 5 / UC05 : prix calculé selon le profil du client et les options. */
    private void majRecapitulatif() {
        CreneauChoisi choix = vue.creneauChoisi();
        if (choix == null) {
            vue.effacerRecapitulatif();
            return;
        }
        if (!choix.libre()) {
            vue.afficherRecapitulatif("Ce terrain est déjà réservé à cette heure.", false);
            return;
        }
        try {
            Prestation prestation = app.reservations().devis(utilisateur, demande());
            vue.afficherRecapitulatif(prestation.description() + "\n\nTotal à payer sur place : "
                    + Format.montant(prestation.prix()), true);
        } catch (RegleMetierException e) {
            vue.afficherRecapitulatif(e.getMessage(), false);
        }
    }

    /** UC04 étapes 6-7 (ou UC18 si la case « chaque semaine » est cochée). */
    private void confirmer() {
        DemandeReservation demande = demande();
        String message;
        if (vue.caseRecurrente().isSelected()) {
            ResultatRecurrence r = app.reservations().reserverRecurrent(utilisateur, demande,
                    Saisie.valeur(vue.champFin(), "Date de fin"));
            message = r.creees().size() + " réservation(s) créée(s), chaque semaine jusqu'au "
                    + Format.date(r.recurrence().getDateFin()) + ".";
            if (!r.semainesIgnorees().isEmpty()) {
                message += "\nSemaines non créées car le terrain est déjà pris : " + r.semainesIgnorees().stream()
                        .map(Format::date).collect(Collectors.joining(", ")) + ".";
            }
        } else {
            Reservation r = app.reservations().reserver(utilisateur, demande);
            message = "Réservation n°" + r.getId() + " enregistrée : " + Format.date(r.getDate()) + " à "
                    + Format.heure(r.getHeureDebut()) + ", " + Format.montant(r.getPrixTotal()) + ".";
        }
        Dialogues.info(message + "\n\nLe paiement se fait sur place, en espèces, auprès du gérant, "
                + "avant le début du match.");
        vue.caseRecurrente().setSelected(false);
        vue.groupeCreneaux().selectToggle(null);
        chercher(); // l'heure réservée passe en rouge
    }

    /**
     * UC11 : l'heure choisie, chaque semaine pendant 4 semaines, au tarif abonné. Les dates et le total sont
     * montrés avant la confirmation ; le mois se paie d'avance au comptoir.
     */
    private void abonner() {
        DemandeReservation demande = demande();
        String resume = ReservationService.resumeAbonnement(app.reservations().devisAbonnement(utilisateur, demande));
        if (Dialogues.confirmer("S'abonner pour un mois ?\n\n" + resume
                + "\n\nLes matchs d'un abonnement ne peuvent être ni annulés ni modifiés.")) {
            app.reservations().souscrireAbonnement(utilisateur, demande);
            Dialogues.info("Abonnement réservé.\n\n" + resume);
            vue.groupeCreneaux().selectToggle(null);
            chercher(); // l'heure réservée passe en rouge
        }
    }

    /** UC07 : inscription en liste d'attente quand tous les terrains du type sont pris à cette heure. */
    private void inscrireEnAttente() {
        CreneauChoisi choix = choixObligatoire();
        InscriptionAttente inscription = app.listeAttente().inscrire(utilisateur, choix.terrain().getType(),
                jourAffiche, choix.heure(), Reservation.DUREE_MATCH);
        Dialogues.info("Vous êtes inscrit en liste d'attente, en position " + app.listeAttente().position(inscription)
                + ".\nSi une place se libère, vous serez prévenu par notification et par e-mail, "
                + "et vous aurez 30 minutes pour réserver.");
        vue.masquerListeAttente();
    }
}
