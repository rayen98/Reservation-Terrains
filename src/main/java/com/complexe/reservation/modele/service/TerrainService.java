package com.complexe.reservation.modele.service;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.repository.TerrainRepository;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

/** UC14 Gérer les terrains. */
public class TerrainService {

    private final TerrainRepository terrains;

    public TerrainService(TerrainRepository terrains) {
        this.terrains = terrains;
    }

    public Terrain ajouter(Utilisateur gerant, String nom, TypeTerrain type, LocalTime ouverture, LocalTime fermeture,
                           BigDecimal prixBase, BigDecimal prixOption) {
        Autorisation.exigerGerant(gerant);
        return terrains.sauvegarder(new Terrain(null, nom, type, ouverture, fermeture, prixBase, prixOption, true));
    }

    public Terrain renommer(Utilisateur gerant, int terrainId, String nom) {
        Autorisation.exigerGerant(gerant);
        Terrain terrain = trouver(terrainId);
        terrain.setNom(nom);
        return terrains.sauvegarder(terrain);
    }

    /** RG02 : les horaires d'ouverture sont fixés par le gérant. */
    public Terrain modifierHoraires(Utilisateur gerant, int terrainId, LocalTime ouverture, LocalTime fermeture) {
        Autorisation.exigerGerant(gerant);
        Terrain terrain = trouver(terrainId);
        terrain.setHoraires(ouverture, fermeture);
        return terrains.sauvegarder(terrain);
    }

    /** Un terrain fermé n'accepte plus de réservation ; les réservations existantes sont conservées. */
    public Terrain changerActivation(Utilisateur gerant, int terrainId, boolean actif) {
        Autorisation.exigerGerant(gerant);
        Terrain terrain = trouver(terrainId);
        terrain.setActif(actif);
        return terrains.sauvegarder(terrain);
    }

    public List<Terrain> lister() {
        return terrains.trouverTous();
    }

    public List<Terrain> listerActifs(TypeTerrain type) {
        return terrains.trouverParType(type).stream().filter(Terrain::isActif).toList();
    }

    public Terrain trouver(int terrainId) {
        return terrains.trouverParId(terrainId)
                .orElseThrow(() -> new RegleMetierException("UC14", "Terrain introuvable"));
    }
}
