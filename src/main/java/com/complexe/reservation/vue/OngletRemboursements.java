package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Paiement;
import com.complexe.reservation.modele.util.Format;
import java.util.List;
import java.util.function.Function;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;

/** Vue UC09 étape 5 : remboursements en espèces à remettre aux clients. */
public final class OngletRemboursements extends Onglet {

    private final TableView<Paiement> table = Composants.table("Aucun remboursement à remettre");
    private final Button remis = Composants.boutonPrincipal("Marquer comme remis");
    private final Button actualiser = Composants.bouton("Actualiser");
    private Function<Paiement, String> nomClient = p -> "";

    public OngletRemboursements() {
        super("Remboursements");
        table.getColumns().add(Composants.colonne("Réservation", p -> "n°" + p.getReservationId()));
        table.getColumns().add(Composants.colonne("Client", p -> nomClient.apply(p)));
        table.getColumns().add(Composants.colonne("Montant", p -> Format.montant(p.getMontant())));
        table.getColumns().add(Composants.colonne("Annulée le", p -> Format.date(p.getDatePaiement().toLocalDate())
                + " " + Format.heure(p.getDatePaiement().toLocalTime())));

        setContent(Composants.page(
                Composants.titre("Remboursements à remettre"),
                table,
                Composants.ligne(remis, actualiser)));
    }

    public Button boutonRemis() {
        return remis;
    }

    public Button boutonActualiser() {
        return actualiser;
    }

    /** @param nomClient donne le nom du client de chaque remboursement (fourni par le contrôleur) */
    public void afficher(List<Paiement> remboursements, Function<Paiement, String> nomClient) {
        this.nomClient = nomClient;
        Composants.remplirEnGardantSelection(table, remboursements, Paiement::getId);
    }

    /** Remboursement sélectionné, ou null. */
    public Paiement selection() {
        return table.getSelectionModel().getSelectedItem();
    }
}
