package com.complexe.reservation.modele.observateur;

import com.complexe.reservation.modele.evenement.EvenementReservation;
import com.complexe.reservation.modele.evenement.ObservateurReservation;
import com.complexe.reservation.modele.evenement.TypeEvenement;
import java.util.EnumMap;
import java.util.Map;

/** UC16 : compte en direct les événements depuis le démarrage de l'application. */
public class StatistiquesObservateur implements ObservateurReservation {

    private final Map<TypeEvenement, Integer> compteurs = new EnumMap<>(TypeEvenement.class);

    @Override
    public synchronized void surEvenement(EvenementReservation e) {
        compteurs.merge(e.type(), 1, Integer::sum);
    }

    public synchronized int nombre(TypeEvenement type) {
        return compteurs.getOrDefault(type, 0);
    }

    public synchronized Map<TypeEvenement, Integer> instantane() {
        return new EnumMap<>(compteurs);
    }
}
