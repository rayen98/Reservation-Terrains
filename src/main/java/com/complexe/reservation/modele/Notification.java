package com.complexe.reservation.modele;

import java.time.LocalDateTime;

/** Message du journal de l'application (UC17). Un destinataire nul désigne les gérants. */
public class Notification {

    private Integer id;
    private final Integer destinataireId;
    private final String message;
    private final LocalDateTime dateEnvoi;

    public Notification(Integer id, Integer destinataireId, String message, LocalDateTime dateEnvoi) {
        this.id = id;
        this.destinataireId = destinataireId;
        this.message = message;
        this.dateEnvoi = dateEnvoi;
    }

    public boolean estPourGerants() {
        return destinataireId == null;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getId() {
        return id;
    }

    public Integer getDestinataireId() {
        return destinataireId;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getDateEnvoi() {
        return dateEnvoi;
    }

    @Override
    public String toString() {
        return message;
    }
}
