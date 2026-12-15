package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.InscriptionAttente;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.service.DemandeReservation;
import com.complexe.reservation.modele.service.ResultatRecurrence;
import com.complexe.reservation.modele.tarif.option.Prestation;
import com.complexe.reservation.modele.util.Format;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.OngletReserver;
import com.complexe.reservation.vue.Saisie;
import java.util.List;
import java.util.stream.Collectors;

/**
 * UC04 Réserver un créneau, UC05 prix, UC06 options, UC07 liste d'attente (scénario A1),
 * UC18 réservation récurrente. Suit les étapes du scénario nominal de UC04.
 */
public final class ControleurReserver extends ControleurOnglet {

    private final OngletReserver vue;

    public ControleurReserver(OngletReserver vue, Application app, Utilisateur client) {
        super(vue, app, client);
        this.vue = vue;

        vue.listeTerrains().getSelectionModel().selectedItemProperty()
                .addListener((o, a, n) -> majRecapitulatif());
        vue.champJoueurs().valueProperty().addListener((o, a, n) -> majRecapitulatif());
        vue.caseOption().selectedProperty().addListener((o, a, n) -> majRecapitulatif());

        lier(vue.boutonChercher(), this::chercher);
        lier(vue.boutonAttente(), this::inscrireEnAttente);
        lier(vue.boutonConfirmer(), this::confirmer);
    }

    @Override
    protected void rafraichir() {
        // les données sont chargées à la demande (bouton de recherche)
    }

    /** UC04 étapes 1-2 : terrains libres sur le créneau ; A1 : sinon, proposer la liste d'attente. */
    private void chercher() {
        vue.reinitialiser();
        List<Terrain> libres = app.reservations().terrainsDisponibles(
                Saisie.valeur(vue.champType(), "Type de terrain"), Saisie.valeur(vue.champDate(), "Date"),
                Saisie.valeur(vue.champHeure(), "Heure"), Saisie.valeur(vue.champDuree(), "Durée"));
        vue.afficherTerrainsLibres(libres);
    }

    private DemandeReservation demande() {
        Terrain terrain = vue.terrainChoisi();
        if (terrain == null) {
            throw new RegleMetierException("SAISIE", "Choisissez un terrain dans la liste");
        }
        boolean avecOption = vue.caseOption().isSelected();
        return new DemandeReservation(terrain.getId(), Saisie.valeur(vue.champDate(), "Date"),
                Saisie.valeur(vue.champHeure(), "Heure"), Saisie.valeur(vue.champDuree(), "Durée"),
                vue.champJoueurs().getValue(),
                avecOption && terrain.getType() == TypeTerrain.PADEL,
                avecOption && terrain.getType() == TypeTerrain.FOOT5);
    }

    /** UC04 étape 5 / UC05 : prix calculé selon le profil du client et les options. */
    private void majRecapitulatif() {
        if (vue.terrainChoisi() == null) {
            vue.effacerRecapitulatif();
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
        vue.reinitialiser();
    }

    /** UC07 : inscription en liste d'attente quand le créneau est complet. */
    private void inscrireEnAttente() {
        InscriptionAttente inscription = app.listeAttente().inscrire(utilisateur,
                Saisie.valeur(vue.champType(), "Type"), Saisie.valeur(vue.champDate(), "Date"),
                Saisie.valeur(vue.champHeure(), "Heure"), Saisie.valeur(vue.champDuree(), "Durée"));
        Dialogues.info("Vous êtes inscrit en liste d'attente, en position " + app.listeAttente().position(inscription)
                + ".\nSi une place se libère, vous serez prévenu par message et par e-mail, "
                + "et vous aurez 30 minutes pour réserver.");
        vue.masquerListeAttente();
    }
}
