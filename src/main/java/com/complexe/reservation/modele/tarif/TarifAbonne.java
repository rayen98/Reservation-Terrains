package com.complexe.reservation.modele.tarif;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** RG11 : abonné, -20 % à toute heure. */
public final class TarifAbonne implements PolitiqueTarifaire {

    private static final BigDecimal COEFFICIENT = new BigDecimal("0.80");

    @Override
    public BigDecimal appliquer(BigDecimal prixTerrain, boolean heurePleine) {
        return prixTerrain.multiply(COEFFICIENT).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String libelle() {
        return "abonné -20 %";
    }
}
