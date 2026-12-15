package com.complexe.reservation.modele.tarif.option;

import java.math.BigDecimal;

/** Pattern Decorator : composant commun au terrain et aux options qui l'enveloppent. */
public interface Prestation {

    BigDecimal prix();

    /** Récapitulatif lisible de la prestation (UC04, étape 5). */
    String description();
}
