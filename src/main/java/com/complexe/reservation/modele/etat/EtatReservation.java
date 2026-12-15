package com.complexe.reservation.modele.etat;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutReservation;
import java.time.LocalDateTime;

/**
 * Pattern State : une classe par état de réservation.
 * Chaque action renvoie l'état suivant ; par défaut, elle est refusée en indiquant l'état actuel
 * (UC08-A1, UC09-A1). Chaque état ne redéfinit que les actions qu'il autorise.
 */
public interface EtatReservation {

    StatutReservation statut();

    /** Une réservation active bloque le terrain (RG03). */
    default boolean estActive() {
        return false;
    }

    default EtatReservation payer(Reservation reservation, LocalDateTime maintenant) {
        throw refus("paiement");
    }

    default EtatReservation annuler(Reservation reservation, LocalDateTime maintenant) {
        throw refus("annulation");
    }

    default EtatReservation enregistrerArrivee(Reservation reservation, LocalDateTime maintenant) {
        throw refus("arrivée");
    }

    default EtatReservation declarerAbsence(Reservation reservation, LocalDateTime maintenant) {
        throw refus("absence");
    }

    private RegleMetierException refus(String action) {
        return new RegleMetierException("ETAT",
                "Action refusée (" + action + ") : la réservation est " + statut().getLibelle());
    }

    /** Retrouve l'objet état à partir de la valeur stockée en base. */
    static EtatReservation depuis(StatutReservation statut) {
        return switch (statut) {
            case EN_ATTENTE_PAIEMENT -> new EtatEnAttentePaiement();
            case PAYEE -> new EtatPayee();
            case TERMINEE -> new EtatTerminee();
            case ANNULEE -> new EtatAnnulee();
            case NO_SHOW -> new EtatNoShow();
        };
    }
}
