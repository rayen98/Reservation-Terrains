package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.util.Format;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.layout.GridPane;

/**
 * Vue RG15 Modifier une réservation : le client change la date, l'heure, le terrain (du même type),
 * le nombre de joueurs, de raquettes ou l'arbitre. Le nouveau prix s'affiche à chaque changement. Le calcul du prix et
 * l'enregistrement sont fournis par le contrôleur ; en cas de refus, la fenêtre reste ouverte avec le motif.
 */
public final class FenetreModification {

    /** Valeurs saisies dans la fenêtre. */
    public record Choix(Terrain terrain, LocalDate date, LocalTime heure, int joueurs, int raquettes, boolean arbitre) {
    }

    private FenetreModification() {
    }

    /**
     * @param reservation réservation à modifier : ses valeurs actuelles sont proposées au départ
     * @param terrains    terrains proposés (ceux du même type que la réservation)
     * @param devis       renvoie le récapitulatif du prix pour les valeurs saisies, ou lève le motif du refus
     * @param modifier    enregistre la modification et renvoie la réservation modifiée
     * @return la réservation modifiée, ou vide si le client a fermé la fenêtre
     */
    public static Optional<Reservation> ouvrir(Reservation reservation, List<Terrain> terrains,
                                               Function<Choix, String> devis, Function<Choix, Reservation> modifier) {
        TypeTerrain type = reservation.getTypeTerrain();
        boolean padel = type == TypeTerrain.PADEL;
        ComboBox<Terrain> terrain = Saisie.liste(terrains, Terrain::getNom, terrains.stream()
                .filter(t -> t.getId() == reservation.getTerrainId()).findFirst().orElse(null));
        DatePicker date = Saisie.date(reservation.getDate());
        ComboBox<LocalTime> heure = Saisie.heures(OngletReserver.PREMIERE_HEURE, OngletReserver.DERNIERE_HEURE,
                reservation.getHeureDebut());
        // Padel : 2 à 4 joueurs ; foot 5 : 10 joueurs, non modifiable.
        Spinner<Integer> joueurs = new Spinner<>(type.getJoueursMin(), type.getCapaciteMax(),
                Math.max(type.getJoueursMin(), Math.min(type.getCapaciteMax(), reservation.getNbJoueurs())));
        joueurs.setDisable(type.getJoueursMin() == type.getCapaciteMax());
        Spinner<Integer> raquettes = new Spinner<>(0, joueurs.getValue(),
                Math.min(reservation.getNbRaquettes(), joueurs.getValue()));
        joueurs.valueProperty().addListener((o, a, n) -> raquettes.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(0, n, Math.min(raquettes.getValue(), n))));
        CheckBox arbitre = new CheckBox("Avec arbitre");
        arbitre.setSelected(reservation.isAvecArbitre());
        Label prix = new Label();
        prix.setWrapText(true);
        prix.setMaxWidth(380);

        Supplier<Choix> choix = () -> new Choix(Saisie.valeur(terrain, "Terrain"), Saisie.valeur(date, "Date"),
                Saisie.valeur(heure, "Heure"), joueurs.getValue(), padel ? raquettes.getValue() : 0,
                !padel && arbitre.isSelected());
        Runnable majPrix = () -> {
            try {
                prix.setText(devis.apply(choix.get()));
            } catch (RegleMetierException e) {
                prix.setText(e.getMessage());
            }
        };
        terrain.valueProperty().addListener((o, a, n) -> majPrix.run());
        date.valueProperty().addListener((o, a, n) -> majPrix.run());
        heure.valueProperty().addListener((o, a, n) -> majPrix.run());
        joueurs.valueProperty().addListener((o, a, n) -> majPrix.run());
        raquettes.valueProperty().addListener((o, a, n) -> majPrix.run());
        arbitre.selectedProperty().addListener((o, a, n) -> majPrix.run());
        majPrix.run();

        GridPane grille = Composants.formulaire();
        grille.addRow(0, new Label("Terrain"), terrain);
        grille.addRow(1, new Label("Date"), date);
        grille.addRow(2, new Label("Heure de début"), heure);
        grille.addRow(3, new Label("Nombre de joueurs"), joueurs, Composants.aide(type.joueursAcceptes()));
        if (padel) {
            grille.addRow(4, new Label("Raquettes à louer"), raquettes, Composants.aide("une par joueur au plus"));
        } else {
            grille.addRow(4, new Label("Option"), arbitre);
        }
        grille.add(Composants.titre("Nouveau prix"), 0, 5, 3, 1);
        grille.add(prix, 0, 6, 3, 1);
        grille.add(Composants.aide("Un match dure " + Reservation.DUREE_MATCH + " minutes. Prix actuel : "
                + Format.montant(reservation.getPrixTotal()) + ". Toutes les règles d'une nouvelle réservation "
                + "s'appliquent. Une réservation payée ne se modifie plus."), 0, 7, 3, 1);

        return Dialogues.fenetre("Modifier la réservation n°" + reservation.getId(), "Enregistrer la modification",
                grille, () -> modifier.apply(choix.get()));
    }
}
