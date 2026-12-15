package com.complexe.reservation.modele;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Inscription d'un client en liste d'attente sur un créneau complet (UC07, RG10). Table liste_attente. */
public class InscriptionAttente {

    /** RG10 : le client prévenu a 30 minutes pour réserver. */
    public static final int DELAI_REPONSE_MINUTES = 30;

    private Integer id;
    private final int clientId;
    private final TypeTerrain typeTerrain;
    private final LocalDate dateCreneau;
    private final LocalTime heureDebut;
    private final int duree;
    private final LocalDateTime dateInscription;
    private LocalDateTime dateNotification;
    private StatutAttente statut;

    public InscriptionAttente(Integer id, int clientId, TypeTerrain typeTerrain, LocalDate dateCreneau,
                              LocalTime heureDebut, int duree, LocalDateTime dateInscription,
                              LocalDateTime dateNotification, StatutAttente statut) {
        this.id = id;
        this.clientId = clientId;
        this.typeTerrain = typeTerrain;
        this.dateCreneau = dateCreneau;
        this.heureDebut = heureDebut;
        this.duree = duree;
        this.dateInscription = dateInscription;
        this.dateNotification = dateNotification;
        this.statut = statut;
    }

    public void prevenir(LocalDateTime maintenant) {
        this.statut = StatutAttente.PREVENU;
        this.dateNotification = maintenant;
    }

    public void expirer() {
        this.statut = StatutAttente.EXPIRE;
    }

    public boolean estActive() {
        return statut != StatutAttente.EXPIRE;
    }

    public boolean delaiExpire(LocalDateTime maintenant) {
        return statut == StatutAttente.PREVENU
                && dateNotification != null
                && maintenant.isAfter(dateNotification.plusMinutes(DELAI_REPONSE_MINUTES));
    }

    public LocalDateTime debutCreneau() {
        return LocalDateTime.of(dateCreneau, heureDebut);
    }

    public boolean concerne(TypeTerrain type, LocalDate date, LocalTime heure) {
        return typeTerrain == type && dateCreneau.equals(date) && heureDebut.equals(heure);
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getId() {
        return id;
    }

    public int getClientId() {
        return clientId;
    }

    public TypeTerrain getTypeTerrain() {
        return typeTerrain;
    }

    public LocalDate getDateCreneau() {
        return dateCreneau;
    }

    public LocalTime getHeureDebut() {
        return heureDebut;
    }

    public int getDuree() {
        return duree;
    }

    public LocalDateTime getDateInscription() {
        return dateInscription;
    }

    public LocalDateTime getDateNotification() {
        return dateNotification;
    }

    public StatutAttente getStatut() {
        return statut;
    }
}
