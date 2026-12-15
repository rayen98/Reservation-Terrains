package com.complexe.reservation.modele.tarif;

import java.math.BigDecimal;

/**
 * Pattern Strategy : remise appliquée selon le profil du client (RG11).
 * Nouvelle offre = nouvelle classe qui implémente cette interface, sans toucher au calcul existant.
 */
@FunctionalInterface
public interface PolitiqueTarifaire {

    /**
     * @param prixTerrain prix du terrain après majoration heures pleines et tarif saisonnier
     * @param heurePleine vrai si le créneau commence en heures pleines
     */
    BigDecimal appliquer(BigDecimal prixTerrain, boolean heurePleine);

    default String libelle() {
        return getClass().getSimpleName();
    }
}
