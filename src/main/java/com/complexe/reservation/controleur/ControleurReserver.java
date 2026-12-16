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
import com.complexe.reservation.vue.OngletReserver.TerrainDispo;
import com.complexe.reservation.vue.Saisie;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * UC04 Réserver un créneau, UC05 prix, UC06 options, UC07 liste d'attente (scénario A1),
 * UC18 réservation récurrente. Le client choisit la date et l'heure ; la durée est toujours de 90 minutes.
 */
public final class ControleurReserver extends ControleurOnglet {

    private final OngletReserver vue;

    public ControleurReserver(OngletReserver vue, Application app, Utilisateur client) {
        super(vue, app, client);
        this.vue = vue;

        vue.listeTerrains().getSelectionModel().selectedItemProperty()
                .addListener((o, a, n) -> terrainChoisi(n));
        vue.champJoueurs().valueProperty().addListener((o, a, n) -> majRecapitulatif());
        vue.champRaquettes().valueProperty().addListener((o, a, n) -> majRecapitulatif());
        vue.caseArbitre().selectedProperty().addListener((o, a, n) -> majRecapitulatif());

        lier(vue.boutonChercher(), this::chercher);
        lier(vue.boutonAttente(), this::inscrireEnAttente);
        lier(vue.boutonConfirmer(), this::confirmer);
    }

    @Override
    protected void rafraichir() {
        // les données sont chargées à la demande (bouton de recherche)
    }

    /** UC04 étapes 1-2 : tous les terrains ouverts, libres (vert) ou déjà réservés (rouge) à cette heure. */
    private void chercher() {
        vue.reinitialiser();
        LocalDate date = Saisie.valeur(vue.champDate(), "Date");
        LocalTime heure = Saisie.valeur(vue.champHeure(), "Heure");
        List<TerrainDispo> liste = app.terrains().lister().stream()
                .filter(Terrain::isActif)
                .filter(t -> t.estOuvert(heure, Reservation.DUREE_MATCH))
                .map(t -> new TerrainDispo(t, app.reservations().terrainLibre(t.getId(), date, heure)))
                .toList();
        if (liste.isEmpty()) {
            throw new RegleMetierException("RG02", "Aucun terrain n'est ouvert à cette heure");
        }
        vue.afficherTerrains(liste);
    }

    /** Adapte joueurs et options au terrain ; un terrain rouge propose la liste d'attente (UC07, A1). */
    private void terrainChoisi(TerrainDispo choix) {
        boolean typeComplet = choix != null && !choix.libre() && vue.listeTerrains().getItems().stream()
                .filter(t -> t.terrain().getType() == choix.terrain().getType())
                .noneMatch(TerrainDispo::libre);
        vue.afficherTerrainChoisi(choix, typeComplet);
        majRecapitulatif();
    }

    private DemandeReservation demande() {
        TerrainDispo choix = vue.terrainChoisi();
        if (choix == null) {
            throw new RegleMetierException("SAISIE", "Choisissez un terrain dans la liste");
        }
        Terrain terrain = choix.terrain();
        boolean padel = terrain.getType() == TypeTerrain.PADEL;
        return new DemandeReservation(terrain.getId(), Saisie.valeur(vue.champDate(), "Date"),
                Saisie.valeur(vue.champHeure(), "Heure"), Reservation.DUREE_MATCH,
                vue.champJoueurs().getValue(),
                padel ? vue.champRaquettes().getValue() : 0,
                !padel && vue.caseArbitre().isSelected());
    }

    /** UC04 étape 5 / UC05 : prix calculé selon le profil du client et les options. */
    private void majRecapitulatif() {
        TerrainDispo choix = vue.terrainChoisi();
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
        vue.reinitialiser();
    }

    /** UC07 : inscription en liste d'attente quand tous les terrains du type sont pris. */
    private void inscrireEnAttente() {
        TerrainDispo choix = vue.terrainChoisi();
        if (choix == null) {
            throw new RegleMetierException("SAISIE", "Choisissez un terrain dans la liste");
        }
        InscriptionAttente inscription = app.listeAttente().inscrire(utilisateur, choix.terrain().getType(),
                Saisie.valeur(vue.champDate(), "Date"), Saisie.valeur(vue.champHeure(), "Heure"),
                Reservation.DUREE_MATCH);
        Dialogues.info("Vous êtes inscrit en liste d'attente, en position " + app.listeAttente().position(inscription)
                + ".\nSi une place se libère, vous serez prévenu par notification et par e-mail, "
                + "et vous aurez 30 minutes pour réserver.");
        vue.masquerListeAttente();
    }
}
