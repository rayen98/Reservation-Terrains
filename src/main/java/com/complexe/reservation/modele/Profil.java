package com.complexe.reservation.modele;

/** Profil tarifaire d'un client : un seul à la fois (RG12). */
public enum Profil {
    NORMAL("Normal"),
    ETUDIANT("Étudiant"),
    ABONNE("Abonné");

    private final String libelle;

    Profil(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
