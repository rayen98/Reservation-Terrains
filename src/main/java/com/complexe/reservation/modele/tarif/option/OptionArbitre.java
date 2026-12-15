package com.complexe.reservation.modele.tarif.option;

import java.math.BigDecimal;

/** Arbitre (foot 5 uniquement, RG05). */
public final class OptionArbitre extends OptionDecorator {

    private final BigDecimal prix;

    public OptionArbitre(Prestation prestation, BigDecimal prix) {
        super(prestation);
        this.prix = prix;
    }

    @Override
    protected BigDecimal prixOption() {
        return prix;
    }

    @Override
    protected String libelle() {
        return "Arbitre";
    }
}
