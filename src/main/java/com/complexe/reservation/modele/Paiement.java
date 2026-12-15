package com.complexe.reservation.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Mouvement d'argent liquide au comptoir (RG07) : encaissement ou remboursement.
 * Un remboursement est d'abord enregistré « à remettre », puis marqué remis par le gérant (UC09, étape 5).
 */
public class Paiement {

    private Integer id;
    private final int reservationId;
    private final BigDecimal montant;
    private final LocalDateTime datePaiement;
    private final TypePaiement type;
    private boolean remis;

    public Paiement(Integer id, int reservationId, BigDecimal montant, LocalDateTime datePaiement,
                    TypePaiement type, boolean remis) {
        this.id = id;
        this.reservationId = reservationId;
        this.montant = montant;
        this.datePaiement = datePaiement;
        this.type = type;
        this.remis = remis;
    }

    public void marquerRemis() {
        this.remis = true;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getId() {
        return id;
    }

    public int getReservationId() {
        return reservationId;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public LocalDateTime getDatePaiement() {
        return datePaiement;
    }

    public TypePaiement getType() {
        return type;
    }

    public boolean isRemis() {
        return remis;
    }
}
