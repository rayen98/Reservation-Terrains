package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.util.Format;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;

/**
 * Vue du planning au comptoir : les réservations dans un seul tableau, triées par date, avec une séparation
 * entre les jours. Deux boutons : « À venir » (aujourd'hui et après) et « Historique » (jours passés, le plus
 * récent en premier). Le gérant fait défiler la liste ou va directement à une date (saisie ou calendrier).
 * UC08 Encaisser, UC13 Absence, UC09 Annuler. Une réservation payée passe seule à « terminée » au début du
 * match (UC12 automatisé).
 */
public final class OngletPlanning extends Onglet {

    /** Les deux listes du planning. */
    public enum Periode {
        A_VENIR("À venir"),
        HISTORIQUE("Historique");

        private final String libelle;

        Periode(String libelle) {
            this.libelle = libelle;
        }
    }

    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy", Locale.FRENCH);

    private final ToggleGroup groupePeriodes = new ToggleGroup();
    private final Map<Periode, ToggleButton> periodes = new EnumMap<>(Periode.class);
    private final DatePicker jour = Saisie.date(LocalDate.now());
    private final TableView<Reservation> table = Composants.table("Aucune réservation");
    private final Button aller = Composants.bouton("Aller");
    private final Button aujourdhui = Composants.bouton("Aujourd'hui");
    private final Button actualiser = Composants.bouton("Actualiser");
    private final Button encaisser = Composants.boutonPrincipal("Encaisser (espèces)");
    private final Button absence = Composants.bouton("Déclarer l'absence");
    private final Button annuler = Composants.bouton("Annuler");
    private Map<Integer, String> terrains = Map.of();
    private Function<Reservation, Utilisateur> client = r -> null;
    /** Pour chaque réservation : est-elle la première de son jour, et son jour est-il de rang impair ? */
    private final Map<Integer, Boolean> premiereDuJour = new HashMap<>();
    private final Map<Integer, Boolean> jourImpair = new HashMap<>();

    public OngletPlanning() {
        super("Planning");
        for (Periode periode : Periode.values()) {
            ToggleButton bouton = new ToggleButton(periode.libelle);
            bouton.getStyleClass().add("filtre");
            bouton.setToggleGroup(groupePeriodes);
            bouton.setUserData(periode);
            periodes.put(periode, bouton);
        }
        periodes.get(Periode.A_VENIR).setSelected(true);
        // Une liste reste toujours choisie : recliquer sur le bouton actif ne le désélectionne pas.
        groupePeriodes.selectedToggleProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau == null && ancien != null) {
                ancien.setSelected(true);
            }
        });

        TableColumn<Reservation, String> date = Composants.colonne("Date",
                r -> premiereDuJour.getOrDefault(r.getId(), false) ? libelleJour(r.getDate()) : "");
        date.getStyleClass().add("colonne-jour");
        date.setMinWidth(190);
        table.getColumns().add(date);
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

        // Séparation entre les jours : trait au-dessus du premier match du jour, un jour sur deux teinté.
        table.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(Reservation r, boolean vide) {
                super.updateItem(r, vide);
                getStyleClass().removeAll("planning-debut-jour", "planning-jour-pair", "planning-jour-impair");
                if (!vide && r != null) {
                    getStyleClass().add(jourImpair.getOrDefault(r.getId(), false)
                            ? "planning-jour-impair" : "planning-jour-pair");
                    if (premiereDuJour.getOrDefault(r.getId(), false) && getIndex() > 0) {
                        getStyleClass().add("planning-debut-jour");
                    }
                }
            }
        });

        setContent(Composants.page(
                Composants.ligne(periodes.get(Periode.A_VENIR), periodes.get(Periode.HISTORIQUE),
                        Composants.espace(), new Label("Aller au"), jour, aller, aujourdhui, actualiser),
                table,
                Composants.ligne(encaisser, absence, annuler),
                Composants.aide("« À venir » liste les réservations d'aujourd'hui et des jours suivants, "
                        + "« Historique » celles des jours passés (le plus récent en premier). Faites défiler, ou tapez "
                        + "une date (jj/mm/aaaa) puis Entrée pour y aller. Le paiement est encaissé en espèces avant le début "
                        + "du match. Une réservation payée passe automatiquement à « terminée » à l'heure du début du "
                        + "match. L'absence se déclare pour une réservation non payée, 15 minutes après le début ; "
                        + "3 absences suspendent le compte du client.")));
    }

    private static String libelleJour(LocalDate date) {
        String texte = JOUR.format(date);
        texte = Character.toUpperCase(texte.charAt(0)) + texte.substring(1);
        return date.equals(LocalDate.now()) ? texte + " (aujourd'hui)" : texte;
    }

    public DatePicker champJour() {
        return jour;
    }

    /** Liste choisie : « À venir » ou « Historique ». */
    public Periode periode() {
        return groupePeriodes.getSelectedToggle() == null ? Periode.A_VENIR
                : (Periode) groupePeriodes.getSelectedToggle().getUserData();
    }

    /** Le contrôleur recharge la liste quand le gérant passe de « À venir » à « Historique » et inversement. */
    public void surChangementPeriode(Runnable action) {
        groupePeriodes.selectedToggleProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau != null) {
                Dialogues.executer(action);
            }
        });
    }

    /** Écrit le nombre de réservations sur chaque bouton, ex. « Historique (12) ». */
    public void afficherCompteurs(int aVenir, int historique) {
        periodes.get(Periode.A_VENIR).setText(Periode.A_VENIR.libelle + " (" + aVenir + ")");
        periodes.get(Periode.HISTORIQUE).setText(Periode.HISTORIQUE.libelle + " (" + historique + ")");
    }

    public Button boutonAller() {
        return aller;
    }

    public Button boutonAujourdhui() {
        return aujourdhui;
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
     * Affiche toutes les réservations (déjà triées par date). La réservation sélectionnée reste sélectionnée
     * et visible ; sans sélection, le tableau se place sur le jour du champ « Aller au ».
     *
     * @param terrains nom de chaque terrain, par identifiant
     * @param client   client de chaque réservation (fourni par le contrôleur)
     */
    public void afficher(List<Reservation> reservations, Map<Integer, String> terrains,
                         Function<Reservation, Utilisateur> client) {
        Reservation avant = selection();
        this.terrains = terrains;
        this.client = client;
        premiereDuJour.clear();
        jourImpair.clear();
        LocalDate jourPrecedent = null;
        boolean impair = true;
        for (Reservation r : reservations) {
            boolean nouveauJour = !r.getDate().equals(jourPrecedent);
            if (nouveauJour) {
                impair = !impair;
                jourPrecedent = r.getDate();
            }
            premiereDuJour.put(r.getId(), nouveauJour);
            jourImpair.put(r.getId(), impair);
        }
        Composants.remplir(table, reservations);

        int index = avant == null ? -1 : indexDe(avant.getId());
        if (index >= 0) {
            table.getSelectionModel().select(index);
            table.scrollTo(index);
        } else if (jour.getValue() != null) {
            allerAu(jour.getValue());
        }
    }

    /**
     * Fait défiler le tableau jusqu'au premier match du jour demandé. Sans réservation ce jour-là : le jour
     * suivant qui en a (« À venir »), ou le jour précédent qui en a (« Historique », trié du plus récent au plus
     * ancien).
     *
     * @return le jour affiché en haut du tableau, ou vide s'il n'y en a aucun dans cette direction
     */
    public Optional<LocalDate> allerAu(LocalDate date) {
        boolean historique = periode() == Periode.HISTORIQUE;
        List<Reservation> lignes = table.getItems();
        for (int i = 0; i < lignes.size(); i++) {
            LocalDate jourLigne = lignes.get(i).getDate();
            if (historique ? !jourLigne.isAfter(date) : !jourLigne.isBefore(date)) {
                table.scrollTo(i);
                return Optional.of(lignes.get(i).getDate());
            }
        }
        if (!lignes.isEmpty()) {
            table.scrollTo(lignes.size() - 1);
        }
        return Optional.empty();
    }

    private int indexDe(int reservationId) {
        List<Reservation> lignes = table.getItems();
        for (int i = 0; i < lignes.size(); i++) {
            if (lignes.get(i).getId() == reservationId) {
                return i;
            }
        }
        return -1;
    }

    /** Réservation sélectionnée, ou null. */
    public Reservation selection() {
        return table.getSelectionModel().getSelectedItem();
    }
}
