package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.service.Creneau;
import com.complexe.reservation.modele.util.Format;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

/**
 * Vue UC04 Réserver un créneau, UC05 prix, UC06 options, UC07 liste d'attente (scénario A1),
 * UC18 réservation récurrente, UC11 abonnement. Le client choisit seulement la date : chaque terrain affiche toutes ses heures
 * de début (un match dure 90 minutes), en vert si elles sont libres, en rouge si elles sont déjà réservées,
 * en gris si elles sont passées. Un clic sur une heure choisit à la fois le terrain et l'heure.
 */
public final class OngletReserver extends Onglet {

    /** Première et dernière heure de début proposées (un match de 90 min finit au plus tard à 23 h). */
    public static final LocalTime PREMIERE_HEURE = LocalTime.of(8, 0);
    public static final LocalTime DERNIERE_HEURE = LocalTime.of(21, 30);

    /** Une heure de début sur un terrain, choisie par le client (libre ou déjà réservée). */
    public record CreneauChoisi(Terrain terrain, LocalTime heure, boolean libre) {
    }

    private final SelecteurJour jour = new SelecteurJour(Reservation.JOURS_RESERVATION_MAX);
    private final Label titreJour = Composants.titre("");
    private final VBox cartes = new VBox(12);
    private final ToggleGroup groupeCreneaux = new ToggleGroup();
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
    private final Button abonner = Composants.bouton("M'abonner : ce créneau chaque semaine pendant 4 semaines (-20 %)");

    public OngletReserver() {
        super("Réserver");

        recapitulatif.setEditable(false);
        recapitulatif.setPrefRowCount(6);
        attente.setVisible(false);
        attente.managedProperty().bind(attente.visibleProperty());
        fin.disableProperty().bind(recurrente.selectedProperty().not());
        confirmer.setDisable(true);
        abonner.disableProperty().bind(confirmer.disableProperty()); // seulement sur une heure libre
        etatTerrain.setWrapText(true);
        for (javafx.scene.Node n : List.of(libelleRaquettes, raquettes, aideRaquettes, arbitre)) {
            n.managedProperty().bind(n.visibleProperty());
        }
        raquettes.setEditable(false);
        joueurs.setEditable(false);
        joueurs.valueProperty().addListener((o, a, n) -> limiterRaquettes());
        adapterAuType(null);

        GridPane details = Composants.formulaire();
        details.addRow(0, new Label("Nombre de joueurs"), joueurs, aideJoueurs);
        details.addRow(1, libelleRaquettes, raquettes, aideRaquettes);
        details.add(arbitre, 1, 2);
        details.addRow(3, recurrente, fin);

        ScrollPane defilement = new ScrollPane(Composants.page(
                Composants.titre("1. Choisir la date"),
                Composants.ligne(new Label("Date"), jour),
                Composants.titre("2. Choisir le terrain et l'heure"),
                Composants.aide("Un match dure " + Reservation.DUREE_MATCH + " minutes. Cliquez sur une heure de "
                        + "début libre (en vert) : elle choisit à la fois le terrain et l'heure."),
                Composants.legendeCreneaux(),
                titreJour,
                cartes,
                etatTerrain,
                attente,
                Composants.titre("3. Joueurs et options"),
                details,
                Composants.titre("4. Récapitulatif"),
                recapitulatif,
                Composants.ligne(confirmer, abonner),
                Composants.aide("Le paiement se fait uniquement sur place, en espèces, auprès du gérant, "
                        + "avant le début du match. Annulation sans frais tant que la réservation n'est pas payée."),
                Composants.aide("Abonnement : un match garanti par semaine pendant un mois, au même terrain et à la "
                        + "même heure. Les 4 matchs se paient d'avance, en une fois, avec -20 %, et ne peuvent pas "
                        + "être annulés ; ensuite toutes vos réservations ont -20 % jusqu'à la fin du mois.")));
        defilement.setFitToWidth(true);
        setContent(defilement);
    }

    // ---- Champs lus par le contrôleur

    public DatePicker champDate() {
        return jour.champDate();
    }

    /** Les heures de tous les terrains : une seule peut être choisie à la fois. */
    public ToggleGroup groupeCreneaux() {
        return groupeCreneaux;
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

    public Button boutonAttente() {
        return attente;
    }

    public Button boutonConfirmer() {
        return confirmer;
    }

    public Button boutonAbonner() {
        return abonner;
    }

    /** Heure choisie sur un terrain (libre ou non), ou null. */
    public CreneauChoisi creneauChoisi() {
        return groupeCreneaux.getSelectedToggle() == null ? null
                : (CreneauChoisi) groupeCreneaux.getSelectedToggle().getUserData();
    }

    // ---- Affichage

    /**
     * UC04 étapes 1-2 : un bloc par terrain ouvert, avec toutes ses heures de début du jour. Les heures passées
     * ne se choisissent pas. Si l'heure choisie avant le rechargement existe encore, elle reste choisie.
     */
    public void afficherCreneaux(LocalDate date, List<CreneauxTerrain> parTerrain) {
        CreneauChoisi avant = creneauChoisi();
        reinitialiser();
        titreJour.setText("Le " + Format.date(date));
        Composants.remplirCartes(cartes, parTerrain, this::boutonHeure);
        if (avant != null) {
            groupeCreneaux.getToggles().stream()
                    .filter(t -> !((ToggleButton) t).isDisabled() && memeHeure((CreneauChoisi) t.getUserData(), avant))
                    .findFirst()
                    .ifPresent(t -> t.setSelected(true));
        }
    }

    /** Une heure de début à cliquer ; une heure passée ne se choisit pas. */
    private ToggleButton boutonHeure(Terrain terrain, Creneau c) {
        ToggleButton bouton = new ToggleButton(Format.heure(c.heure()));
        bouton.getStyleClass().addAll("creneau", switch (c.etat()) {
            case LIBRE -> "creneau-libre";
            case RESERVE -> "creneau-reserve";
            case PASSE -> "creneau-passe";
        });
        bouton.setDisable(c.etat() == Creneau.Etat.PASSE);
        bouton.setUserData(new CreneauChoisi(terrain, c.heure(), c.estLibre()));
        bouton.setToggleGroup(groupeCreneaux);
        return bouton;
    }

    private static boolean memeHeure(CreneauChoisi a, CreneauChoisi b) {
        return a.terrain().getId().equals(b.terrain().getId()) && a.heure().equals(b.heure());
    }

    /**
     * Adapte les champs au terrain choisi : padel 2 à 4 joueurs et raquettes, foot 5 exactement 10 joueurs
     * et arbitre. Une heure rouge ne peut pas être confirmée ; la liste d'attente est proposée si tous les
     * terrains de ce type sont pris à cette heure.
     */
    public void afficherCreneauChoisi(CreneauChoisi choix, boolean typeComplet) {
        adapterAuType(choix == null ? null : choix.terrain());
        attente.setVisible(false);
        etatTerrain.getStyleClass().removeAll("succes", "erreur");
        if (choix == null) {
            etatTerrain.setText("");
            return;
        }
        String ou = choix.terrain().getNom() + " à " + Format.heure(choix.heure());
        if (choix.libre()) {
            etatTerrain.setText("Choisi : " + ou + ".");
            etatTerrain.getStyleClass().add("succes");
        } else if (typeComplet) {
            etatTerrain.setText(ou + " est déjà réservé, comme tous les terrains de "
                    + choix.terrain().getType().getLibelle().toLowerCase() + " à cette heure.");
            etatTerrain.getStyleClass().add("erreur");
            attente.setText("M'inscrire en liste d'attente (" + choix.terrain().getType().getLibelle() + ", "
                    + Format.heure(choix.heure()) + ")");
            attente.setVisible(true);
        } else {
            etatTerrain.setText(ou + " est déjà réservé : choisissez une heure en vert.");
            etatTerrain.getStyleClass().add("erreur");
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
        groupeCreneaux.selectToggle(null);
        groupeCreneaux.getToggles().clear();
        cartes.getChildren().clear();
        titreJour.setText("");
        recapitulatif.clear();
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
