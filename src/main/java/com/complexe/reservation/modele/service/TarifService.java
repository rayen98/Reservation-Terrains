package com.complexe.reservation.modele.service;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.TarifSaisonnier;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.repository.TarifSaisonnierRepository;
import com.complexe.reservation.modele.repository.TerrainRepository;
import com.complexe.reservation.modele.util.Format;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** UC15 Gérer les tarifs et les options, UC19 Gérer les tarifs saisonniers. */
public class TarifService {

    private final TerrainRepository terrains;
    private final TarifSaisonnierRepository tarifsSaisonniers;

    public TarifService(TerrainRepository terrains, TarifSaisonnierRepository tarifsSaisonniers) {
        this.terrains = terrains;
        this.tarifsSaisonniers = tarifsSaisonniers;
    }

    /** UC15 : prix horaire du terrain et prix de son option (raquettes ou arbitre). */
    public Terrain modifierPrix(Utilisateur gerant, int terrainId, BigDecimal prixBase, BigDecimal prixOption) {
        Autorisation.exigerGerant(gerant);
        Terrain terrain = terrains.trouverParId(terrainId)
                .orElseThrow(() -> new RegleMetierException("UC15", "Terrain introuvable"));
        terrain.setPrix(prixBase, prixOption);
        return terrains.sauvegarder(terrain);
    }

    /** UC19 / RG14 : refuse une période qui chevauche un tarif saisonnier existant. */
    public TarifSaisonnier ajouterTarifSaisonnier(Utilisateur gerant, String nom, LocalDate debut, LocalDate fin,
                                                  BigDecimal pourcentage) {
        Autorisation.exigerGerant(gerant);
        TarifSaisonnier nouveau = new TarifSaisonnier(null, nom, debut, fin, pourcentage);
        tarifsSaisonniers.trouverTous().stream().filter(nouveau::chevauche).findFirst().ifPresent(existant -> {
            throw new RegleMetierException("RG14", "Cette période chevauche le tarif « " + existant.getNom()
                    + " » (du " + Format.date(existant.getDateDebut()) + " au " + Format.date(existant.getDateFin())
                    + ")");
        });
        return tarifsSaisonniers.sauvegarder(nouveau);
    }

    public void supprimerTarifSaisonnier(Utilisateur gerant, int id) {
        Autorisation.exigerGerant(gerant);
        tarifsSaisonniers.supprimer(id);
    }

    public List<TarifSaisonnier> listerTarifsSaisonniers() {
        return tarifsSaisonniers.trouverTous();
    }
}
