package com.complexe.reservation.vue;

import com.complexe.reservation.modele.InscriptionAttente;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.util.Format;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;

/** Vue UC10 Consulter ses réservations, RG15 Modifier, UC09 Annuler, et suivi des listes d'attente (UC07). */
public final class OngletMesReservations extends Onglet {

    private final TableView<Reservation> reservations = Composants.table("Aucune réservation");
    private final TableView<InscriptionAttente> attentes = Composants.table("Aucune inscription en liste d'attente");
    private final Button modifier = Composants.bouton("Modifier la réservation sélectionnée");
    private final Button annuler = Composants.bouton("Annuler la réservation sélectionnée");
    private final Button actualiser = Composants.bouton("Actualiser");
    private Map<Integer, String> terrains = Map.of();
    private ToIntFunction<InscriptionAttente> position = i -> 0;

    public OngletMesReservations() {
        super("Mes réservations");

        reservations.getColumns().add(Composants.colonne("N°", Reservation::getId));
        reservations.getColumns().add(Composants.colonne("Terrain", r -> terrains.get(r.getTerrainId())));
        reservations.getColumns().add(Composants.colonne("Date", r -> Format.date(r.getDate())));
        reservations.getColumns().add(Composants.colonne("Heure", r -> Format.heure(r.getHeureDebut())));
        reservations.getColumns().add(Composants.colonne("Durée", r -> r.getDuree() + " min"));
        reservations.getColumns().add(Composants.colonne("Joueurs", Reservation::getNbJoueurs));
        reservations.getColumns().add(Composants.colonne("Option", Onglet::options));
        reservations.getColumns().add(Composants.colonne("Prix", r -> Format.montant(r.getPrixTotal())));
        reservations.getColumns().add(Composants.colonne("État", r -> r.getStatut().getLibelle()));

        attentes.getColumns().add(Composants.colonne("Type", i -> i.getTypeTerrain().getLibelle()));
        attentes.getColumns().add(Composants.colonne("Date", i -> Format.date(i.getDateCreneau())));
        attentes.getColumns().add(Composants.colonne("Heure", i -> Format.heure(i.getHeureDebut())));
        attentes.getColumns().add(Composants.colonne("Durée", i -> i.getDuree() + " min"));
        attentes.getColumns().add(Composants.colonne("Situation", this::situation));
        attentes.setPrefHeight(160);

        setContent(Composants.page(
                Composants.titre("Mes réservations"),
                reservations,
                Composants.ligne(modifier, annuler, actualiser),
                Composants.aide("Une réservation non payée peut être modifiée (date, heure, durée, terrain, joueurs, "
                        + "option ; le prix est recalculé) ou annulée jusqu'au début du match. Une fois payée, "
                        + "elle ne se modifie plus mais peut être annulée avec remboursement à 100 %."),
                Composants.titre("Mes listes d'attente"),
                attentes));
    }

    public Button boutonModifier() {
        return modifier;
    }

    public Button boutonAnnuler() {
        return annuler;
    }

    public Button boutonActualiser() {
        return actualiser;
    }

    /**
     * @param terrains nom de chaque terrain, par identifiant
     * @param position position de chaque inscription dans sa file (fournie par le contrôleur)
     */
    public void afficher(List<Reservation> lesReservations, Map<Integer, String> terrains,
                         List<InscriptionAttente> lesAttentes, ToIntFunction<InscriptionAttente> position) {
        this.terrains = terrains;
        this.position = position;
        Composants.remplirEnGardantSelection(reservations, lesReservations, Reservation::getId);
        Composants.remplir(attentes, lesAttentes);
    }

    /** Réservation sélectionnée, ou null. */
    public Reservation selection() {
        return reservations.getSelectionModel().getSelectedItem();
    }

    private String situation(InscriptionAttente i) {
        return switch (i.getStatut()) {
            case EN_ATTENTE -> "En attente (position " + position.applyAsInt(i) + ")";
            case PREVENU -> "Place libérée : réservez avant " + Format.heure(i.getDateNotification()
                    .plusMinutes(InscriptionAttente.DELAI_REPONSE_MINUTES).toLocalTime());
            case EXPIRE -> "Expirée";
        };
    }
}
