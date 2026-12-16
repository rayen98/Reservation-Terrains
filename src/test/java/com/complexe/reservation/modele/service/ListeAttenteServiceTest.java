package com.complexe.reservation.modele.service;

import static com.complexe.reservation.support.Contexte.DEMAIN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.InscriptionAttente;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutAttente;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.support.Contexte;
import java.time.Duration;
import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UC07 et RG10 : liste d'attente, premier inscrit premier prévenu, 30 minutes pour réserver. */
class ListeAttenteServiceTest {

    private static final LocalTime DIX_NEUF_HEURES = LocalTime.of(19, 0);

    private final Contexte ctx = new Contexte();
    private final ListeAttenteService service = ctx.app.listeAttente();
    private final Reservation occupee = ctx.reserverPadel(ctx.client, DEMAIN, DIX_NEUF_HEURES, 90);
    private final Utilisateur omar = ctx.nouveauClient("Omar");

    private InscriptionAttente inscrire(Utilisateur qui) {
        return service.inscrire(qui, TypeTerrain.PADEL, DEMAIN, DIX_NEUF_HEURES, 90);
    }

    @Test
    @DisplayName("UC07 : inscription en dernière position, refusée si un terrain est libre ou en double")
    void inscription() {
        assertEquals(1, service.position(inscrire(ctx.etudiant)));
        assertEquals(2, service.position(inscrire(omar)));

        assertEquals("UC07", assertThrows(RegleMetierException.class, () -> inscrire(omar)).getRegle());
        assertEquals("UC07", assertThrows(RegleMetierException.class,
                () -> service.inscrire(omar, TypeTerrain.PADEL, DEMAIN, LocalTime.of(10, 0), 90)).getRegle());
    }

    @Test
    @DisplayName("RG10 : à l'annulation, le premier inscrit est prévenu (Observer)")
    void premierInscritPrevenu() {
        InscriptionAttente lina = inscrire(ctx.etudiant);
        InscriptionAttente deuxieme = inscrire(omar);

        ctx.app.reservations().annuler(ctx.client, occupee.getId());

        assertEquals(StatutAttente.PREVENU, lina.getStatut());
        assertEquals(StatutAttente.EN_ATTENTE, deuxieme.getStatut());
        assertTrue(ctx.app.depots().notifications().trouverParDestinataire(ctx.etudiant.getId()).getFirst()
                .getMessage().contains("30 minutes"));
        assertEquals(1, ctx.emails.pour(ctx.etudiant.getEmail()).size());
    }

    @Test
    @DisplayName("RG10 : sans réservation dans les 30 min, le suivant est prévenu")
    void suivantPrevenuApres30Minutes() {
        InscriptionAttente lina = inscrire(ctx.etudiant);
        InscriptionAttente deuxieme = inscrire(omar);
        ctx.app.reservations().annuler(ctx.client, occupee.getId());

        ctx.horloge.avancer(Duration.ofMinutes(30));
        service.traiterExpirations();
        assertEquals(StatutAttente.PREVENU, lina.getStatut());

        ctx.horloge.avancer(Duration.ofMinutes(1));
        service.traiterExpirations();
        assertEquals(StatutAttente.EXPIRE, lina.getStatut());
        assertEquals(StatutAttente.PREVENU, deuxieme.getStatut());
    }

    @Test
    @DisplayName("RG10 : le client prévenu qui réserve quitte la liste")
    void reservationParLePrevenu() {
        inscrire(ctx.etudiant);
        ctx.app.reservations().annuler(ctx.client, occupee.getId());

        ctx.reserverPadel(ctx.etudiant, DEMAIN, DIX_NEUF_HEURES, 90);
        assertTrue(service.inscriptionsDuClient(ctx.etudiant).isEmpty());
    }

    @Test
    @DisplayName("UC07-A2 : un créneau passé sans libération vide la liste")
    void creneauPasse() {
        InscriptionAttente lina = inscrire(ctx.etudiant);
        ctx.horloge.regler(DEMAIN.atTime(19, 0));
        service.traiterExpirations();
        assertEquals(StatutAttente.EXPIRE, lina.getStatut());
    }
}
