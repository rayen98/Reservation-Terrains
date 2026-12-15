package com.complexe.reservation.modele.observateur;

import com.complexe.reservation.modele.evenement.EvenementReservation;
import com.complexe.reservation.modele.evenement.ObservateurReservation;
import com.complexe.reservation.modele.service.ListeAttenteService;

/**
 * UC07 / UC09 : quand une réservation est annulée, la liste d'attente prévient le premier inscrit ;
 * quand un client réserve, son inscription sur ce créneau est retirée. Après une modification (RG15),
 * les deux à la fois : l'ancien créneau peut s'être libéré.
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
            case RESERVATION_MODIFIEE -> {
                // RG15 : le client occupe son nouveau créneau ; l'ancien est peut-être libre, les files sont revues.
                listeAttente.retirerApresReservation(e.reservation());
                listeAttente.traiterExpirations();
            }
            default -> {
                // les autres événements ne concernent pas la liste d'attente
            }
        }
    }
}
