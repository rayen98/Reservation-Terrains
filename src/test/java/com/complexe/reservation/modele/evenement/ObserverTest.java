package com.complexe.reservation.modele.evenement;

import static com.complexe.reservation.support.Contexte.DEMAIN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.support.Contexte;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ObserverTest {

    private final Contexte ctx = new Contexte();

    @Test
    @DisplayName("Observer : une annulation prévient le client (journal + e-mail), le gérant et les statistiques")
    void annulationPrevientTousLesAbonnes() {
        Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 60);
        ctx.app.reservations().annuler(ctx.client, r.getId());

        assertTrue(ctx.app.depots().notifications().trouverParDestinataire(ctx.client.getId()).getFirst()
                .getMessage().contains("est annulée"));
        assertTrue(ctx.app.depots().notifications().trouverPourGerants().getFirst()
                .getMessage().contains("Sami Ben Ali"));
        assertEquals(2, ctx.emails.pour("sami@test.tn").size()); // confirmation + annulation
        assertEquals(1, ctx.app.statistiquesEnDirect().nombre(TypeEvenement.RESERVATION_ANNULEE));
    }

    @Test
    @DisplayName("UC17 : notification après un paiement et après une absence")
    void notificationsPaiementEtAbsence() {
        Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 60);
        ctx.app.reservations().encaisser(ctx.gerant, r.getId());
        assertTrue(ctx.emails.pour("sami@test.tn").getLast().corps().contains("Paiement de 40,00 DT reçu"));

        // l'absence ne concerne qu'une réservation non payée (une payée est terminée au début du match)
        Reservation nonPayee = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(14, 0), 60);
        ctx.horloge.regler(DEMAIN.atTime(14, 20));
        ctx.app.reservations().declarerAbsence(ctx.gerant, nonPayee.getId());
        assertTrue(ctx.emails.pour("sami@test.tn").getLast().corps().contains("Absences : 1/3"));
    }

    @Test
    @DisplayName("Observer : un nouveau canal s'abonne en une ligne, sans modifier le service")
    void nouveauCanal() {
        List<TypeEvenement> recus = new ArrayList<>();
        ctx.app.publicateur().abonner(e -> recus.add(e.type()));

        Reservation r = ctx.reserverPadel(ctx.client, DEMAIN, LocalTime.of(10, 0), 60);
        ctx.app.reservations().encaisser(ctx.gerant, r.getId());

        assertEquals(List.of(TypeEvenement.RESERVATION_CREEE, TypeEvenement.PAIEMENT_ENCAISSE), recus);
    }

    @Test
    @DisplayName("Observer : un abonné en erreur (ex. SMTP en panne) ne bloque ni l'action ni les autres")
    void abonneEnErreur() {
        PublicateurEvenements publicateur = new PublicateurEvenements();
        List<String> recus = new ArrayList<>();
        publicateur.abonner(e -> {
            throw new IllegalStateException("serveur e-mail injoignable");
        });
        publicateur.abonner(e -> recus.add("reçu"));

        publicateur.publier(new EvenementReservation(TypeEvenement.PLACE_LIBEREE, null, ctx.client, null,
                Contexte.MAINTENANT));

        assertEquals(List.of("reçu"), recus);
    }
}
