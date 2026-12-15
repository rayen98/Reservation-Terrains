package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Utilisateur;
import java.util.List;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;

/** Vue UC20 Réactiver un compte suspendu. */
public final class OngletComptes extends Onglet {

    private final TableView<Utilisateur> table = Composants.table("Aucun compte suspendu");
    private final Button reactiver = Composants.boutonPrincipal("Réactiver le compte");
    private final Button actualiser = Composants.bouton("Actualiser");

    public OngletComptes() {
        super("Comptes suspendus");
        table.getColumns().add(Composants.colonne("Client", Utilisateur::nomComplet));
        table.getColumns().add(Composants.colonne("E-mail", Utilisateur::getEmail));
        table.getColumns().add(Composants.colonne("Téléphone", Utilisateur::getTelephone));
        table.getColumns().add(Composants.colonne("Absences", Utilisateur::getNbAbsences));

        setContent(Composants.page(
                Composants.titre("Comptes suspendus après 3 absences"),
                table,
                Composants.ligne(reactiver, actualiser)));
    }

    public Button boutonReactiver() {
        return reactiver;
    }

    public Button boutonActualiser() {
        return actualiser;
    }

    public void afficher(List<Utilisateur> comptes) {
        Composants.remplir(table, comptes);
    }

    /** Compte sélectionné, ou null. */
    public Utilisateur selection() {
        return table.getSelectionModel().getSelectedItem();
    }
}
