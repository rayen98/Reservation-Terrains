package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.TarifSaisonnier;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.Saisie;
import com.complexe.reservation.vue.VueVisiteur;
import com.complexe.reservation.vue.VueVisiteur.CreneauxTerrain;
import java.time.LocalDate;
import java.util.List;
import javafx.scene.Node;

/** UC03 Consulter les disponibilités et les tarifs, sans être connecté (visiteur). */
public final class ControleurVisiteur {

    private final Application app;
    private final VueVisiteur vue = new VueVisiteur();

    public ControleurVisiteur(Application app) {
        this.app = app;
        vue.boutonChercher().setOnAction(e -> Dialogues.executer(this::chercher));
        // Changer de date suffit : plus de type ni de durée à choisir.
        vue.champDate().valueProperty().addListener((o, a, n) -> Dialogues.executer(this::chercher));
        vue.boutonTarifs().setOnAction(e -> Dialogues.executer(this::tarifs));
        Dialogues.executer(this::chercher);
    }

    public Node vue() {
        return vue.racine();
    }

    private List<Terrain> terrainsOuverts() {
        return app.terrains().lister().stream().filter(Terrain::isActif).toList();
    }

    /** Tous les terrains ouverts, padel et foot 5, avec l'état de chaque heure de début pour la date. */
    private void chercher() {
        LocalDate jour = Saisie.valeur(vue.champDate(), "Date");
        List<CreneauxTerrain> parTerrain = terrainsOuverts().stream()
                .map(t -> new CreneauxTerrain(t, app.reservations().creneaux(t.getId(), jour)))
                .toList();
        vue.afficherCreneaux(jour, parTerrain);
    }

    private void tarifs() {
        List<TarifSaisonnier> periodes = app.tarifs().listerTarifsSaisonniers().stream()
                .filter(t -> !t.getDateFin().isBefore(LocalDate.now())).toList();
        vue.ouvrirTarifs(terrainsOuverts(), periodes);
    }
}
