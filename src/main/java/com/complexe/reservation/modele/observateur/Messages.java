package com.complexe.reservation.modele.observateur;

import com.complexe.reservation.modele.evenement.EvenementReservation;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.util.Format;
import java.util.Optional;

/** Rédige les messages adressés au client et aux gérants pour chaque événement. */
public final class Messages {

    private Messages() {
    }

    public static Optional<String> pourClient(EvenementReservation e) {
        Reservation r = e.reservation();
        String message = switch (e.type()) {
            case RESERVATION_CREEE -> "Réservation " + decrire(r) + " confirmée. Montant : "
                    + Format.montant(r.getPrixTotal())
                    + ", à régler sur place, en espèces, avant le début du match.";
            case RECURRENCE_CREEE -> "Votre réservation récurrente est enregistrée.";
            case ABONNEMENT_RESERVE -> "Votre abonnement est réservé.";
            case ABONNEMENT_PAYE -> "Paiement de votre abonnement reçu : votre abonnement est actif.";
            case PAIEMENT_ENCAISSE -> "Paiement de " + Format.montant(r.getPrixTotal()) + " reçu pour la réservation "
                    + decrire(r) + ". Bon match !";
            case RESERVATION_ANNULEE -> "Votre réservation " + decrire(r) + " est annulée.";
            case ABSENCE_DECLAREE -> "Absence enregistrée pour la réservation " + decrire(r) + ".";
            case PLACE_LIBEREE -> "Bonne nouvelle : une place s'est libérée. Vous avez 30 minutes pour réserver.";
            case RESERVATION_MODIFIEE -> "Votre réservation est modifiée : " + decrire(r) + ". Nouveau montant : "
                    + Format.montant(r.getPrixTotal()) + ", à régler sur place, en espèces, avant le début du match.";
            case RESERVATION_TERMINEE -> null;
        };
        return Optional.ofNullable(message).map(m -> ajouterDetail(m, e.detail()));
    }

    public static Optional<String> pourGerants(EvenementReservation e) {
        Reservation r = e.reservation();
        String client = e.client() == null ? "un client" : e.client().nomComplet();
        String message = switch (e.type()) {
            case RESERVATION_ANNULEE -> "Réservation " + decrire(r) + " de " + client + " annulée.";
            case RESERVATION_MODIFIEE -> "Réservation " + decrire(r) + " modifiée par " + client + ".";
            case ABSENCE_DECLAREE -> "Absence de " + client + " pour la réservation " + decrire(r) + ".";
            case ABONNEMENT_RESERVE -> "Nouvel abonnement de " + client + ", à encaisser avant le premier match.";
            default -> null;
        };
        return Optional.ofNullable(message).map(m -> ajouterDetail(m, e.detail()));
    }

    static String decrire(Reservation r) {
        return "n°" + r.getId() + " (" + r.getTypeTerrain().getLibelle() + ", " + Format.date(r.getDate()) + " à "
                + Format.heure(r.getHeureDebut()) + ", " + r.getDuree() + " min)";
    }

    private static String ajouterDetail(String message, String detail) {
        return detail == null || detail.isBlank() ? message : message + " " + detail;
    }
}
