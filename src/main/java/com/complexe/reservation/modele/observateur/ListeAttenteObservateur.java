package com.complexe.reservation.modele.observateur;

import com.complexe.reservation.modele.evenement.EvenementReservation;
import com.complexe.reservation.modele.evenement.ObservateurReservation;
import com.complexe.reservation.modele.service.ListeAttenteService;

/**
 * UC07 / UC09 : quand une réservation est annulée, la liste d'attente prévient le premier inscrit ;
 * quand un client réserve, son inscription sur ce créneau est retirée.
 */
public class ListeAttenteObservateur implements ObservateurReservation {

    private final ListeAttenteService listeAttente;

    public ListeAttenteObservateur(ListeAttenteService listeAttente) {
        this.listeAttente = listeAttente;
    }

    @Override
    public void surEvenement(EvenementReservation e) {
        switch (e.type()) {
            case RESERVATION_ANNULEE -> listeAttente.creneauLibere(e.reservation());
            case RESERVATION_CREEE -> listeAttente.retirerApresReservation(e.reservation());
            default -> {
                // les autres événements ne concernent pas la liste d'attente
            }
        }
    }
}
