package com.complexe.reservation.modele.tarif;

import java.math.BigDecimal;

public final class TarifNormal implements PolitiqueTarifaire {

    @Override
    public BigDecimal appliquer(BigDecimal prixTerrain, boolean heurePleine) {
        return prixTerrain;
    }

    @Override
    public String libelle() {
        return "normal";
    }
}
