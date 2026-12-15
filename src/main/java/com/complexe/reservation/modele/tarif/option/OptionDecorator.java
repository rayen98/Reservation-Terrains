package com.complexe.reservation.modele.tarif.option;

import com.complexe.reservation.modele.util.Format;
import java.math.BigDecimal;
import java.util.Objects;

/** Décorateur abstrait : une option enveloppe une prestation et ajoute son prix. */
public abstract class OptionDecorator implements Prestation {

    protected final Prestation prestation;

    protected OptionDecorator(Prestation prestation) {
        this.prestation = Objects.requireNonNull(prestation);
    }

    protected abstract BigDecimal prixOption();

    protected abstract String libelle();

    @Override
    public BigDecimal prix() {
        return prestation.prix().add(prixOption());
    }

    @Override
    public String description() {
        return prestation.description() + "\n+ " + libelle() + " : " + Format.montant(prixOption());
    }
}
