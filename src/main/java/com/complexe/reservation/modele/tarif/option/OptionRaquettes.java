package com.complexe.reservation.modele.tarif.option;

import java.math.BigDecimal;

/** Location de raquettes (padel uniquement, RG05) : prix unitaire multiplié par le nombre de raquettes. */
public final class OptionRaquettes extends OptionDecorator {

    private final BigDecimal prixUnitaire;
    private final int nombre;

    public OptionRaquettes(Prestation prestation, BigDecimal prixUnitaire, int nombre) {
        super(prestation);
        this.prixUnitaire = prixUnitaire;
        this.nombre = nombre;
    }

    @Override
    protected BigDecimal prixOption() {
        return prixUnitaire.multiply(BigDecimal.valueOf(nombre));
    }

    @Override
    protected String libelle() {
        return "Location de " + nombre + (nombre > 1 ? " raquettes" : " raquette");
    }
}
