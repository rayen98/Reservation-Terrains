package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.util.Format;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;

/**
 * Vue UC04 Réserver un créneau, UC05 prix, UC06 options, UC07 liste d'attente (scénario A1),
 * UC18 réservation récurrente. Le client choisit seulement la date et l'heure (un match dure 90 minutes) :
 * tous les terrains s'affichent, en vert s'ils sont libres, en rouge s'ils sont déjà réservés.
 */
public final class OngletReserver extends Onglet {

    /** Première et dernière heure de début proposées (un match de 90 min finit au plus tard à 23 h). */
    public static final LocalTime PREMIERE_HEURE = LocalTime.of(8, 0);
    public static final LocalTime DERNIERE_HEURE = LocalTime.of(21, 30);

    /** Un terrain et sa disponibilité à l'heure choisie. */
    public record TerrainDispo(Terrain terrain, boolean libre) {
    }

    private final DatePicker date = Saisie.date(LocalDate.now().plusDays(1));
    private final ComboBox<LocalTime> heure = Saisie.heures(PREMIERE_HEURE, DERNIERE_HEURE, LocalTime.of(18, 0));
    private final Button chercher = Composants.boutonPrincipal("Voir les terrains");
    private final ListView<TerrainDispo> terrains = new ListView<>();
    private final Label resultat = new Label();
    private final Label etatTerrain = new Label();
    private final Button attente = Composants.bouton("M'inscrire en liste d'attente");
    private final Spinner<Integer> joueurs = new Spinner<>();
    private final Label aideJoueurs = Composants.aide("");
    private final Label libelleRaquettes = new Label("Raquettes à louer");
    private final Spinner<Integer> raquettes = new Spinner<>(0, 4, 0);
    private final Label aideRaquettes = Composants.aide("");
    private final CheckBox arbitre = new CheckBox("Avec arbitre");
    private final CheckBox recurrente = new CheckBox("Réserver chaque semaine (même jour, même heure) jusqu'au");
    private final DatePicker fin = Saisie.date(null);
    private final TextArea recapitulatif = new TextArea();
    private final Button confirmer = Composants.boutonPrincipal("Confirmer la réservation");

    public OngletReserver() {
        super("Réserver");

        terrains.setCellFactory(liste -> new ListCell<>() {
            @Override
            protected void updateItem(TerrainDispo t, boolean vide) {
                super.updateItem(t, vide);
                getStyleClass().removeAll("terrain-libre", "terrain-reserve");
                if (vide || t == null) {
                    setText(null);
                    return;
                }
                setText(t.terrain().getNom() + " (" + t.terrain().getType().getLibelle() + ")  -  "
                        + (t.libre() ? "libre" : "déjà réservé"));
                getStyleClass().add(t.libre() ? "terrain-libre" : "terrain-reserve");
            }
        });
        terrains.setPlaceholder(new Label("Choisissez la date et l'heure, puis « Voir les terrains »"));
        recapitulatif.setEditable(false);
        recapitulatif.setPrefRowCount(6);
        attente.setVisible(false);
        attente.managedProperty().bind(attente.visibleProperty());
        fin.disableProperty().bind(recurrente.selectedProperty().not());
        confirmer.setDisable(true);
        etatTerrain.setWrapText(true);
        for (javafx.scene.Node n : List.of(libelleRaquettes, raquettes, aideRaquettes, arbitre)) {
            n.managedProperty().bind(n.visibleProperty());
        }
        raquettes.setEditable(false);
        joueurs.setEditable(false);

        // Réactions purement visuelles : changer la date ou l'heure efface la recherche précédente.
        date.valueProperty().addListener((o, a, n) -> reinitialiser());
        heure.valueProperty().addListener((o, a, n) -> reinitialiser());
        joueurs.valueProperty().addListener((o, a, n) -> limiterRaquettes());
        adapterAuType(null);

        GridPane criteres = Composants.formulaire();
        criteres.addRow(0, new Label("Date"), date, new Label("Heure de début"), heure, chercher);

        GridPane details = Composants.formulaire();
        details.addRow(0, new Label("Nombre de joueurs"), joueurs, aideJoueurs);
        details.addRow(1, libelleRaquettes, raquettes, aideRaquettes);
        details.add(arbitre, 1, 2);
        details.addRow(3, recurrente, fin);

        ScrollPane defilement = new ScrollPane(Composants.page(
                Composants.titre("1. Choisir la date et l'heure"),
                criteres,
                Composants.aide("Un match dure " + Reservation.DUREE_MATCH + " minutes. Heures de début de "
                        + Format.heure(PREMIERE_HEURE) + " à " + Format.heure(DERNIERE_HEURE) + "."),
                Composants.titre("2. Choisir le terrain"),
                Composants.ligne(VueVisiteur.pastille("Libre", com.complexe.reservation.modele.service.Creneau.Etat.LIBRE),
                        VueVisiteur.pastille("Déjà réservé", com.complexe.reservation.modele.service.Creneau.Etat.RESERVE),
                        resultat),
                terrains,
                etatTerrain,
                attente,
                Composants.titre("3. Joueurs et options"),
                details,
                Composants.titre("4. Récapitulatif"),
                recapitulatif,
                confirmer,
                Composants.aide("Le paiement se fait uniquement sur place, en espèces, auprès du gérant, "
                        + "avant le début du match. Annulation sans frais tant que la réservation n'est pas payée.")));
        defilement.setFitToWidth(true);
        setContent(defilement);
    }

    // ---- Champs lus par le contrôleur

    public DatePicker champDate() {
        return date;
    }

    public ComboBox<LocalTime> champHeure() {
        return heure;
    }

    public ListView<TerrainDispo> listeTerrains() {
        return terrains;
    }

    public Spinner<Integer> champJoueurs() {
        return joueurs;
    }

    public Spinner<Integer> champRaquettes() {
        return raquettes;
    }

    public CheckBox caseArbitre() {
        return arbitre;
    }

    public CheckBox caseRecurrente() {
        return recurrente;
    }

    public DatePicker champFin() {
        return fin;
    }

    public Button boutonChercher() {
        return chercher;
    }

    public Button boutonAttente() {
        return attente;
    }

    public Button boutonConfirmer() {
        return confirmer;
    }

    /** Terrain choisi dans la liste (libre ou non), ou null. */
    public TerrainDispo terrainChoisi() {
        return terrains.getSelectionModel().getSelectedItem();
    }

    // ---- Affichage

    /** UC04 étapes 1-2 : tous les terrains, libres en vert, réservés en rouge. Le premier libre est présélectionné. */
    public void afficherTerrains(List<TerrainDispo> liste) {
        terrains.getItems().setAll(liste);
        terrains.setPrefHeight(Math.max(1, liste.size()) * 30 + 4);
        long libres = liste.stream().filter(TerrainDispo::libre).count();
        resultat.setText(libres + " terrain(s) libre(s) sur " + liste.size());
        liste.stream().filter(TerrainDispo::libre).findFirst()
                .ifPresentOrElse(t -> terrains.getSelectionModel().select(t),
                        () -> terrains.getSelectionModel().selectFirst());
    }

    /**
     * Adapte les champs au terrain choisi : padel 2 à 4 joueurs et raquettes, foot 5 exactement 10 joueurs
     * et arbitre. Un terrain rouge ne peut pas être confirmé ; la liste d'attente est proposée si tous les
     * terrains de ce type sont pris.
     */
    public void afficherTerrainChoisi(TerrainDispo choix, boolean typeComplet) {
        adapterAuType(choix == null ? null : choix.terrain());
        attente.setVisible(false);
        if (choix == null) {
            etatTerrain.setText("");
        } else if (choix.libre()) {
            etatTerrain.setText(choix.terrain().getNom() + " est libre à cette heure.");
        } else if (typeComplet) {
            etatTerrain.setText(choix.terrain().getNom() + " est déjà réservé, comme tous les terrains de "
                    + choix.terrain().getType().getLibelle().toLowerCase() + " à cette heure.");
            attente.setText("M'inscrire en liste d'attente (" + choix.terrain().getType().getLibelle() + ", "
                    + Format.heure(heure.getValue()) + ")");
            attente.setVisible(true);
        } else {
            etatTerrain.setText(choix.terrain().getNom() + " est déjà réservé à cette heure : choisissez un "
                    + "terrain en vert.");
        }
    }

    public void afficherRecapitulatif(String texte, boolean confirmable) {
        recapitulatif.setText(texte);
        confirmer.setDisable(!confirmable);
    }

    public void effacerRecapitulatif() {
        recapitulatif.clear();
        confirmer.setDisable(true);
    }

    public void masquerListeAttente() {
        attente.setVisible(false);
    }

    public void reinitialiser() {
        terrains.getItems().clear();
        recapitulatif.clear();
        resultat.setText("");
        etatTerrain.setText("");
        attente.setVisible(false);
        confirmer.setDisable(true);
    }

    private TypeTerrain typeAffiche;

    private void adapterAuType(Terrain terrain) {
        TypeTerrain type = terrain == null ? TypeTerrain.PADEL : terrain.getType();
        boolean padel = type == TypeTerrain.PADEL;
        aideRaquettes.setText(terrain == null ? "une raquette par joueur au plus"
                : Format.montant(terrain.getPrixOption()) + " par raquette, une par joueur au plus");
        arbitre.setText(terrain == null || padel ? "Avec arbitre"
                : "Avec arbitre (" + Format.montant(terrain.getPrixOption()) + " le match)");
        if (type == typeAffiche) {
            return; // même type : on garde les joueurs et options déjà choisis
        }
        typeAffiche = type;
        int min = type.getJoueursMin();
        int max = type.getCapaciteMax();
        joueurs.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(min, max, max));
        joueurs.setDisable(min == max);
        aideJoueurs.setText(type.joueursAcceptes() + (min == max ? " obligatoirement" : ""));
        libelleRaquettes.setVisible(padel);
        raquettes.setVisible(padel);
        aideRaquettes.setVisible(padel);
        arbitre.setVisible(!padel);
        arbitre.setSelected(false);
        limiterRaquettes();
        raquettes.getValueFactory().setValue(0);
    }

    /** RG05 : pas plus de raquettes que de joueurs. */
    private void limiterRaquettes() {
        Integer nb = joueurs.getValue();
        int max = nb == null ? 0 : nb;
        int actuel = raquettes.getValue() == null ? 0 : Math.min(raquettes.getValue(), max);
        raquettes.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, max, actuel));
    }
}
