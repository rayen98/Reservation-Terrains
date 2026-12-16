package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Utilisateur;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javafx.scene.control.Button;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;

/**
 * Vue « Clients » du gérant : la liste des comptes, filtrée par des boutons (tous, actifs, suspendus, gérants).
 * Le gérant modifie un client, le suspend ou le réactive (UC20), et crée le compte d'un nouveau gérant.
 */
public final class OngletComptes extends Onglet {

    /** Les boutons de filtre au-dessus de la liste. */
    public enum Filtre {
        TOUS("Tous les clients"),
        ACTIFS("Comptes actifs"),
        SUSPENDUS("Comptes suspendus"),
        GERANTS("Gérants");

        private final String libelle;

        Filtre(String libelle) {
            this.libelle = libelle;
        }
    }

    private final TableView<Utilisateur> table = Composants.table("Aucun compte dans cette liste");
    private final ToggleGroup groupeFiltres = new ToggleGroup();
    private final Map<Filtre, ToggleButton> filtres = new EnumMap<>(Filtre.class);
    private final Button modifier = Composants.boutonPrincipal("Modifier le compte");
    private final Button suspendre = Composants.bouton("Suspendre");
    private final Button reactiver = Composants.bouton("Réactiver");
    private final Button creerGerant = Composants.bouton("Créer un compte gérant");
    private final Button actualiser = Composants.bouton("Actualiser");
    private Map<Integer, Long> nbReservations = Map.of();

    public OngletComptes() {
        super("Clients");
        for (Filtre filtre : Filtre.values()) {
            ToggleButton bouton = new ToggleButton(filtre.libelle);
            bouton.getStyleClass().add("filtre");
            bouton.setToggleGroup(groupeFiltres);
            bouton.setUserData(filtre);
            filtres.put(filtre, bouton);
        }
        filtres.get(Filtre.TOUS).setSelected(true);
        // Un filtre reste toujours choisi : recliquer sur le bouton actif ne le désélectionne pas.
        groupeFiltres.selectedToggleProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau == null && ancien != null) {
                ancien.setSelected(true);
            }
        });

        table.getColumns().add(Composants.colonne("Nom", Utilisateur::nomComplet));
        table.getColumns().add(Composants.colonne("E-mail", Utilisateur::getEmail));
        table.getColumns().add(Composants.colonne("Téléphone", Utilisateur::getTelephone));
        table.getColumns().add(Composants.colonne("Profil", u -> u.estGerant() ? "-"
                : u.profilEnVigueur(LocalDate.now()).getLibelle()));
        table.getColumns().add(Composants.colonne("Réservations",
                u -> u.estGerant() ? "-" : nbReservations.getOrDefault(u.getId(), 0L)));
        table.getColumns().add(Composants.colonne("Absences", u -> u.estGerant() ? "-" : u.getNbAbsences()));
        table.getColumns().add(Composants.colonne("État", OngletComptes::etat));
        table.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(Utilisateur compte, boolean vide) {
                super.updateItem(compte, vide);
                getStyleClass().remove("compte-suspendu");
                if (!vide && compte != null && compte.isSuspendu()) {
                    getStyleClass().add("compte-suspendu");
                }
            }
        });
        table.getSelectionModel().selectedItemProperty().addListener((obs, ancien, compte) -> majBoutons(compte));
        majBoutons(null);

        setContent(Composants.page(
                Composants.titre("Comptes des clients"),
                Composants.ligne(filtres.values().toArray(ToggleButton[]::new)),
                table,
                Composants.ligne(modifier, suspendre, reactiver, Composants.espace(), creerGerant, actualiser),
                Composants.aide("Un compte est suspendu automatiquement après 3 absences ; le gérant peut aussi "
                        + "le suspendre lui-même. La réactivation remet le compteur d'absences à zéro. "
                        + "Les comptes gérants ne se créent qu'ici, par un gérant connecté.")));
    }

    public Button boutonModifier() {
        return modifier;
    }

    public Button boutonSuspendre() {
        return suspendre;
    }

    public Button boutonReactiver() {
        return reactiver;
    }

    public Button boutonCreerGerant() {
        return creerGerant;
    }

    public Button boutonActualiser() {
        return actualiser;
    }

    /** Le contrôleur est prévenu quand le gérant change de filtre. */
    public void surChangementFiltre(Runnable action) {
        groupeFiltres.selectedToggleProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau != null) {
                Dialogues.executer(action);
            }
        });
    }

    public Filtre filtre() {
        return groupeFiltres.getSelectedToggle() == null ? Filtre.TOUS
                : (Filtre) groupeFiltres.getSelectedToggle().getUserData();
    }

    /** Écrit le nombre de comptes sur chaque bouton de filtre, ex. « Comptes suspendus (2) ». */
    public void afficherCompteurs(Map<Filtre, Integer> compteurs) {
        filtres.forEach((filtre, bouton) -> bouton.setText(
                filtre.libelle + " (" + compteurs.getOrDefault(filtre, 0) + ")"));
    }

    /** Affiche les comptes du filtre choisi, avec le nombre de réservations de chaque client. */
    public void afficher(List<Utilisateur> comptes, Map<Integer, Long> reservationsParClient) {
        this.nbReservations = reservationsParClient;
        Composants.remplir(table, comptes);
        table.getSelectionModel().clearSelection();
        majBoutons(null);
    }

    /** Compte sélectionné, ou null. */
    public Utilisateur selection() {
        return table.getSelectionModel().getSelectedItem();
    }

    /** Les actions ne concernent que les clients ; suspendre ou réactiver selon l'état du compte. */
    private void majBoutons(Utilisateur compte) {
        boolean client = compte != null && !compte.estGerant();
        modifier.setDisable(!client);
        suspendre.setDisable(!client || compte.isSuspendu());
        reactiver.setDisable(!client || !compte.isSuspendu());
    }

    private static String etat(Utilisateur compte) {
        if (compte.estGerant()) {
            return "Gérant";
        }
        return compte.isSuspendu() ? "Suspendu" : "Actif";
    }
}
