package com.complexe.reservation.modele.tarif.option;

import java.math.BigDecimal;

/** Location de raquettes (padel uniquement, RG05). */
public final class OptionRaquettes extends OptionDecorator {

    private final BigDecimal prix;

    public OptionRaquettes(Prestation prestation, BigDecimal prix) {
        super(prestation);
        this.prix = prix;
    }

    @Override
    protected BigDecimal prixOption() {
        return prix;
    }

    @Override
    protected String libelle() {
        return "Location de raquettes";
    }
}
