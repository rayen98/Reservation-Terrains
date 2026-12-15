package com.complexe.reservation.modele;

/** Types de terrain, avec leur capacité (RG04) et l'option qu'ils proposent (RG05). */
public enum TypeTerrain {
    PADEL("Padel", 4, "raquettes"),
    FOOT5("Foot 5", 10, "arbitre");

    private final String libelle;
    private final int capaciteMax;
    private final String option;

    TypeTerrain(String libelle, int capaciteMax, String option) {
        this.libelle = libelle;
        this.capaciteMax = capaciteMax;
        this.option = option;
    }

    public String getLibelle() {
        return libelle;
    }

    public int getCapaciteMax() {
        return capaciteMax;
    }

    public String getOption() {
        return option;
    }
}
