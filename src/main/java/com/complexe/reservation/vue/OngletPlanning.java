package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.util.Format;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;

/**
 * Vue du planning du jour au comptoir : UC08 Encaisser, UC13 Absence, UC09 Annuler. Une réservation payée
 * passe seule à « terminée » au début du match (UC12 automatisé).
 */
public final class OngletPlanning extends Onglet {

    private final DatePicker jour = Saisie.date(LocalDate.now());
    private final TableView<Reservation> table = Composants.table("Aucune réservation ce jour-là");
    private final Button precedent = Composants.bouton("◀");
    private final Button aujourdhui = Composants.bouton("Aujourd'hui");
    private final Button suivant = Composants.bouton("▶");
    private final Button actualiser = Composants.bouton("Actualiser");
    private final Button encaisser = Composants.boutonPrincipal("Encaisser (espèces)");
    private final Button absence = Composants.bouton("Déclarer l'absence");
    private final Button annuler = Composants.bouton("Annuler");
    private Map<Integer, String> terrains = Map.of();
    private Function<Reservation, Utilisateur> client = r -> null;

    public OngletPlanning() {
        super("Planning");

        table.getColumns().add(Composants.colonne("N°", Reservation::getId));
        table.getColumns().add(Composants.colonne("Heure", r -> Format.heure(r.getHeureDebut()) + " - "
                + Format.heure(r.fin().toLocalTime())));
        table.getColumns().add(Composants.colonne("Terrain", r -> terrains.get(r.getTerrainId())));
        table.getColumns().add(Composants.colonne("Client", r -> client.apply(r).nomComplet()));
        table.getColumns().add(Composants.colonne("Téléphone", r -> client.apply(r).getTelephone()));
        table.getColumns().add(Composants.colonne("Joueurs", Reservation::getNbJoueurs));
        table.getColumns().add(Composants.colonne("Option", Onglet::options));
        table.getColumns().add(Composants.colonne("Montant", r -> Format.montant(r.getPrixTotal())));
        table.getColumns().add(Composants.colonne("État", r -> r.getStatut().getLibelle()));

        setContent(Composants.page(
                Composants.ligne(new Label("Jour"), jour, precedent, aujourdhui, suivant,
                        Composants.espace(), actualiser),
                table,
                Composants.ligne(encaisser, absence, annuler),
                Composants.aide("Le paiement est encaissé en espèces avant le début du match. Une réservation payée "
                        + "passe automatiquement à « terminée » à l'heure du début du match. L'absence se déclare pour "
                        + "une réservation non payée, 15 minutes après le début ; 3 absences suspendent le compte "
                        + "du client.")));
    }

    public DatePicker champJour() {
        return jour;
    }

    public Button boutonPrecedent() {
        return precedent;
    }

    public Button boutonAujourdhui() {
        return aujourdhui;
    }

    public Button boutonSuivant() {
        return suivant;
    }

    public Button boutonActualiser() {
        return actualiser;
    }

    public Button boutonEncaisser() {
        return encaisser;
    }

    public Button boutonAbsence() {
        return absence;
    }

    public Button boutonAnnuler() {
        return annuler;
    }

    /**
     * @param terrains nom de chaque terrain, par identifiant
     * @param client   client de chaque réservation (fourni par le contrôleur)
     */
    public void afficher(List<Reservation> reservations, Map<Integer, String> terrains,
                         Function<Reservation, Utilisateur> client) {
        this.terrains = terrains;
        this.client = client;
        Composants.remplir(table, reservations);
    }

    /** Réservation sélectionnée, ou null. */
    public Reservation selection() {
        return table.getSelectionModel().getSelectedItem();
    }
}
