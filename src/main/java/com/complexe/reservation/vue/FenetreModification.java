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
import javafx.scene.layout.GridPane;

/**
 * Vue RG15 Modifier une réservation : le client change la date, l'heure, la durée, le terrain (du même type),
 * le nombre de joueurs ou l'option. Le nouveau prix s'affiche à chaque changement. Le calcul du prix et
 * l'enregistrement sont fournis par le contrôleur ; en cas de refus, la fenêtre reste ouverte avec le motif.
 */
public final class FenetreModification {

    /** Valeurs saisies dans la fenêtre. */
    public record Choix(Terrain terrain, LocalDate date, LocalTime heure, int duree, int joueurs, boolean option) {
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
        ComboBox<Terrain> terrain = Saisie.liste(terrains, Terrain::getNom, terrains.stream()
                .filter(t -> t.getId() == reservation.getTerrainId()).findFirst().orElse(null));
        DatePicker date = Saisie.date(reservation.getDate());
        ComboBox<LocalTime> heure = Saisie.heures(LocalTime.of(6, 0), LocalTime.of(23, 30),
                reservation.getHeureDebut());
        ComboBox<Integer> duree = Saisie.durees();
        duree.setValue(reservation.getDuree());
        Spinner<Integer> joueurs = new Spinner<>(1, reservation.getTypeTerrain().getCapaciteMax(),
                reservation.getNbJoueurs());
        CheckBox option = new CheckBox(reservation.getTypeTerrain() == TypeTerrain.PADEL
                ? "Location de raquettes" : "Arbitre");
        option.setSelected(reservation.isAvecRaquettes() || reservation.isAvecArbitre());
        Label prix = new Label();
        prix.setWrapText(true);
        prix.setMaxWidth(380);

        Supplier<Choix> choix = () -> new Choix(Saisie.valeur(terrain, "Terrain"), Saisie.valeur(date, "Date"),
                Saisie.valeur(heure, "Heure"), Saisie.valeur(duree, "Durée"), joueurs.getValue(),
                option.isSelected());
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
        duree.valueProperty().addListener((o, a, n) -> majPrix.run());
        joueurs.valueProperty().addListener((o, a, n) -> majPrix.run());
        option.selectedProperty().addListener((o, a, n) -> majPrix.run());
        majPrix.run();

        GridPane grille = Composants.formulaire();
        grille.addRow(0, new Label("Terrain"), terrain);
        grille.addRow(1, new Label("Date"), date);
        grille.addRow(2, new Label("Heure de début"), heure);
        grille.addRow(3, new Label("Durée"), duree);
        grille.addRow(4, new Label("Nombre de joueurs"), joueurs);
        grille.addRow(5, new Label("Option"), option);
        grille.add(Composants.titre("Nouveau prix"), 0, 6, 2, 1);
        grille.add(prix, 0, 7, 2, 1);
        grille.add(Composants.aide("Prix actuel : " + Format.montant(reservation.getPrixTotal()) + ". Toutes les "
                + "règles d'une nouvelle réservation s'appliquent. Une réservation payée ne se modifie plus."),
                0, 8, 2, 1);

        return Dialogues.fenetre("Modifier la réservation n°" + reservation.getId(), "Enregistrer la modification",
                grille, () -> modifier.apply(choix.get()));
    }
}
