package com.complexe.reservation.modele.etat;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.Reservation;
import java.time.LocalDateTime;

/** Règles de délai partagées par plusieurs états. */
final class Delais {

    /** RG09 : l'absence se déclare 15 minutes après le début du match. */
    static final int MINUTES_AVANT_ABSENCE = 15;

    private Delais() {
    }

    static void avantDebut(Reservation reservation, LocalDateTime maintenant, String regle, String message) {
        if (!maintenant.isBefore(reservation.debut())) {
            throw new RegleMetierException(regle, message);
        }
    }

    static void absenceDeclarable(Reservation reservation, LocalDateTime maintenant) {
        LocalDateTime limite = reservation.debut().plusMinutes(MINUTES_AVANT_ABSENCE);
        if (maintenant.isBefore(limite)) {
            throw new RegleMetierException("RG09", "L'absence ne peut être déclarée qu'à partir de "
                    + limite.toLocalTime() + ", soit 15 minutes après le début du match");
        }
    }
}
