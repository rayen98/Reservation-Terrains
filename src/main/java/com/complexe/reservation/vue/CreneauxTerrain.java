package com.complexe.reservation.vue;

import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.service.Creneau;
import java.util.List;

/** Les heures de début d'un terrain pour un jour, affichées par l'accueil et par l'onglet Réserver. */
public record CreneauxTerrain(Terrain terrain, List<Creneau> creneaux) {
}
