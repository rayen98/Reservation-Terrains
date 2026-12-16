package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.TarifSaisonnier;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.service.Creneau;
import com.complexe.reservation.modele.tarif.CalculateurPrix;
import com.complexe.reservation.modele.util.Format;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

/**
 * Vue UC03 Consulter les disponibilités et les tarifs, sans être connecté (visiteur).
 * L'accueil montre tous les terrains pour la date choisie : chaque heure de début est verte (libre),
 * rouge (déjà réservée) ou grise (passée). Les tarifs s'ouvrent dans une fenêtre à part.
 */
public final class VueVisiteur {

    /** Créneaux d'un terrain pour la date choisie. */
    public record CreneauxTerrain(Terrain terrain, List<Creneau> creneaux) {
    }

    private final DatePicker date = Saisie.date(LocalDate.now());
    private final Button chercher = Composants.boutonPrincipal("Voir les disponibilités");
    private final Button tarifs = Composants.bouton("Découvrir nos tarifs");
    private final Label titreJour = Composants.titre("");
    private final VBox resultats = new VBox(14);
    private final ScrollPane racine;

    public VueVisiteur() {
        tarifs.getStyleClass().add("bouton-tarifs");
        VBox page = Composants.page(
                Composants.titre("Disponibilités des terrains"),
                Composants.ligne(new Label("Date"), date, chercher, Composants.espace(), tarifs),
                Composants.aide("Un match dure " + Reservation.DUREE_MATCH + " minutes. Chaque heure affichée est "
                        + "une heure de début de match."),
                Composants.ligne(pastille("Libre", Creneau.Etat.LIBRE), pastille("Déjà réservé", Creneau.Etat.RESERVE),
                        pastille("Passé", Creneau.Etat.PASSE)),
                titreJour,
                resultats,
                Composants.aide("Pour réserver, créez un compte ou connectez-vous (en haut à droite)."));

        racine = new ScrollPane(page);
        racine.setFitToWidth(true);
    }

    public Node racine() {
        return racine;
    }

    public DatePicker champDate() {
        return date;
    }

    public Button boutonChercher() {
        return chercher;
    }

    public Button boutonTarifs() {
        return tarifs;
    }

    /** Un bloc par terrain ouvert : autant de blocs que de terrains, sans case vide. */
    public void afficherCreneaux(LocalDate jour, List<CreneauxTerrain> parTerrain) {
        titreJour.setText("Le " + Format.date(jour));
        resultats.getChildren().clear();
        for (CreneauxTerrain ligne : parTerrain) {
            long libres = ligne.creneaux().stream().filter(Creneau::estLibre).count();
            Label nom = new Label(ligne.terrain().getNom() + " (" + ligne.terrain().getType().getLibelle() + ") : "
                    + (libres == 0 ? "complet" : libres + " heure(s) de début libre(s)"));
            nom.getStyleClass().add("nom-terrain");

            FlowPane heures = new FlowPane(6, 6);
            ligne.creneaux().forEach(c -> heures.getChildren().add(pastille(Format.heure(c.heure()), c.etat())));
            if (ligne.creneaux().isEmpty()) {
                heures.getChildren().add(new Label("Terrain fermé ce jour-là"));
            }
            VBox carte = new VBox(6, nom, heures);
            carte.getStyleClass().add("carte-terrain");
            resultats.getChildren().add(carte);
        }
        if (parTerrain.isEmpty()) {
            resultats.getChildren().add(new Label("Aucun terrain n'est ouvert pour le moment."));
        }
    }

    /**
     * Fenêtre « Découvrir nos tarifs » : un tableau à la hauteur exacte du nombre de terrains,
     * puis les conditions point par point.
     */
    public void ouvrirTarifs(List<Terrain> terrainsOuverts, List<TarifSaisonnier> periodes) {
        TableView<Terrain> table = Composants.table("Aucun terrain");
        table.getColumns().add(Composants.colonne("Terrain", Terrain::getNom));
        table.getColumns().add(Composants.colonne("Type", t -> t.getType().getLibelle()));
        table.getColumns().add(Composants.colonne("Horaires", t -> Format.heure(t.getHeureOuverture()) + " - "
                + Format.heure(t.getHeureFermeture())));
        table.getColumns().add(Composants.colonne("Match " + Reservation.DUREE_MATCH + " min, heures creuses",
                t -> Format.montant(prixMatch(t, false))));
        table.getColumns().add(Composants.colonne("Match " + Reservation.DUREE_MATCH + " min, heures pleines",
                t -> Format.montant(prixMatch(t, true))));
        table.getColumns().add(Composants.colonne("Option", Composants::optionTarif));
        Composants.remplirAjuste(table, terrainsOuverts);
        table.setPrefWidth(820);

        VBox contenu = new VBox(10, Composants.titre("Nos tarifs"), table, Composants.titre("Conditions"));
        contenu.getChildren().addAll(conditions(periodes));

        Dialog<Void> fenetre = new Dialog<>();
        fenetre.setTitle("Découvrir nos tarifs");
        fenetre.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        ScrollPane defilement = new ScrollPane(contenu);
        defilement.setFitToWidth(true);
        defilement.setPrefViewportHeight(520);
        fenetre.getDialogPane().setContent(defilement);
        Composants.styler(fenetre.getDialogPane());
        fenetre.showAndWait();
    }

    private static BigDecimal prixMatch(Terrain terrain, boolean heurePleine) {
        BigDecimal prix = terrain.calculerPrixBase(Reservation.DUREE_MATCH);
        return (heurePleine ? prix.multiply(CalculateurPrix.MAJORATION_HEURE_PLEINE) : prix)
                .setScale(2, java.math.RoundingMode.HALF_UP);
    }

    /** Conditions de réservation, regroupées par thème, une règle par ligne. */
    private static List<Node> conditions(List<TarifSaisonnier> periodes) {
        String pleines = Format.heure(CalculateurPrix.DEBUT_HEURES_PLEINES);
        VBox blocs = new VBox(8,
                theme("Le match",
                        "Un match dure " + Reservation.DUREE_MATCH + " minutes.",
                        "Il commence à l'heure pile ou à la demie (8 h 00, 8 h 30, 9 h 00…), pendant les horaires "
                                + "d'ouverture du terrain.",
                        "On peut réserver au plus " + Reservation.JOURS_RESERVATION_MAX + " jours à l'avance."),
                theme("Heures creuses et heures pleines",
                        "Heures creuses : du lundi au vendredi, pour un match qui commence avant " + pleines
                                + ". C'est le prix de base.",
                        "Heures pleines : du lundi au vendredi à partir de " + pleines
                                + ", et toute la journée le samedi et le dimanche. Le prix augmente de 25 %."),
                theme("Remises selon votre profil",
                        "Étudiant : -10 %, seulement en heures creuses.",
                        "Abonné : -20 %, à toute heure.",
                        "Les remises portent sur le prix du terrain, pas sur les options (raquettes, arbitre)."),
                theme("Joueurs et options",
                        TypeTerrain.PADEL.getLibelle() + " : de " + TypeTerrain.PADEL.getJoueursMin() + " à "
                                + TypeTerrain.PADEL.getCapaciteMax() + " joueurs. Location de raquettes : prix par "
                                + "raquette, une raquette par joueur au plus (exemple : 4 raquettes à 5 DT = 20 DT).",
                        TypeTerrain.FOOT5.getLibelle() + " : " + TypeTerrain.FOOT5.getCapaciteMax()
                                + " joueurs obligatoirement (5 contre 5). Arbitre en option, prix par match."),
                theme("Paiement et annulation",
                        "Paiement uniquement sur place, en espèces, avant le début du match.",
                        "Annulation possible jusqu'au début du match : sans frais si vous n'avez pas encore payé, "
                                + "remboursée à 100 % si vous avez déjà payé.",
                        "Après " + Utilisateur.ABSENCES_AVANT_SUSPENSION + " absences sans annuler, le compte est "
                                + "suspendu jusqu'à sa réactivation par le gérant."));
        if (!periodes.isEmpty()) {
            blocs.getChildren().add(theme("Tarifs saisonniers", periodes.stream()
                    .map(t -> t.getNom() + " : " + Format.pourcentage(t.getPourcentage()) + " sur le prix du terrain, "
                            + "du " + Format.date(t.getDateDebut()) + " au " + Format.date(t.getDateFin()) + ".")
                    .toArray(String[]::new)));
        }
        return List.of(blocs);
    }

    private static Node theme(String titre, String... points) {
        Label entete = new Label(titre);
        entete.getStyleClass().add("nom-terrain");
        VBox bloc = new VBox(3, entete);
        for (String point : points) {
            Label ligne = new Label("•  " + point);
            ligne.setWrapText(true);
            ligne.setMaxWidth(800);
            bloc.getChildren().add(ligne);
        }
        return bloc;
    }

    static Label pastille(String texte, Creneau.Etat etat) {
        Label pastille = new Label(texte);
        pastille.getStyleClass().addAll("pastille", switch (etat) {
            case LIBRE -> "pastille-libre";
            case RESERVE -> "pastille-reservee";
            case PASSE -> "pastille-passee";
        });
        return pastille;
    }
}
