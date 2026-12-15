package com.complexe.reservation.modele.tarif;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** RG11 : étudiant, -10 % en heures creuses uniquement. */
public final class TarifEtudiant implements PolitiqueTarifaire {

    private static final BigDecimal COEFFICIENT = new BigDecimal("0.90");

    @Override
    public BigDecimal appliquer(BigDecimal prixTerrain, boolean heurePleine) {
        if (heurePleine) {
            return prixTerrain;
        }
        return prixTerrain.multiply(COEFFICIENT).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String libelle() {
        return "étudiant -10 % en heures creuses";
    }
}
