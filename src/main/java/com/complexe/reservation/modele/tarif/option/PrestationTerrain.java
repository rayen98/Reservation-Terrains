package com.complexe.reservation.modele.tarif.option;

import com.complexe.reservation.modele.util.Format;
import java.math.BigDecimal;

/** Composant concret du Decorator : la location du terrain seule. */
public final class PrestationTerrain implements Prestation {

    private final String description;
    private final BigDecimal prix;

    public PrestationTerrain(String description, BigDecimal prix) {
        this.description = description;
        this.prix = prix;
    }

    @Override
    public BigDecimal prix() {
        return prix;
    }

    @Override
    public String description() {
        return description + " : " + Format.montant(prix);
    }
}
