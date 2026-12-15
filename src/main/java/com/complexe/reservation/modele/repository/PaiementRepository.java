package com.complexe.reservation.modele.repository;

import com.complexe.reservation.modele.Paiement;
import com.complexe.reservation.modele.TypePaiement;
import java.util.List;

public interface PaiementRepository extends Repository<Paiement> {

    List<Paiement> trouverParReservation(int reservationId);

    default List<Paiement> trouverRemboursementsARemettre() {
        return trouverTous().stream()
                .filter(p -> p.getType() == TypePaiement.REMBOURSEMENT && !p.isRemis())
                .toList();
    }
}
