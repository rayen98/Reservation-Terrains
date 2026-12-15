package com.complexe.reservation.controleur;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.TarifSaisonnier;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.vue.Dialogues;
import com.complexe.reservation.vue.Saisie;
import com.complexe.reservation.vue.VueVisiteur;
import com.complexe.reservation.vue.VueVisiteur.CreneauxLibres;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.Node;

/** UC03 Consulter les disponibilités et les tarifs, sans être connecté (visiteur). */
public final class ControleurVisiteur {

    private final Application app;
    private final VueVisiteur vue = new VueVisiteur();

    public ControleurVisiteur(Application app) {
        this.app = app;
        vue.boutonChercher().setOnAction(e -> Dialogues.executer(this::chercher));

        Dialogues.executer(() -> {
            List<Terrain> ouverts = app.terrains().lister().stream().filter(Terrain::isActif).toList();
            List<TarifSaisonnier> periodes = app.tarifs().listerTarifsSaisonniers().stream()
                    .filter(t -> !t.getDateFin().isBefore(LocalDate.now())).toList();
            vue.afficherTarifs(ouverts, periodes);
            chercher();
        });
    }

    public Node vue() {
        return vue.racine();
    }

    private void chercher() {
        LocalDate jour = Saisie.valeur(vue.champDate(), "Date");
        int minutes = Saisie.valeur(vue.champDuree(), "Durée");
        List<CreneauxLibres> parTerrain = new ArrayList<>();
        for (Terrain terrain : app.terrains().listerActifs(Saisie.valeur(vue.champType(), "Type"))) {
            parTerrain.add(new CreneauxLibres(terrain.getNom(),
                    app.reservations().creneauxLibres(terrain.getId(), jour, minutes)));
        }
        vue.afficherCreneaux(jour, parTerrain);
    }
}
