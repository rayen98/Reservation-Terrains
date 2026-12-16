package com.complexe.reservation.modele;

/** Types de terrain, avec leur nombre de joueurs (RG04) et l'option qu'ils proposent (RG05). */
public enum TypeTerrain {
    /** Padel : 2 à 4 joueurs, location de raquettes (prix par raquette). */
    PADEL("Padel", 2, 4, "raquettes"),
    /** Foot 5 : 10 joueurs exactement, arbitre (prix par match). */
    FOOT5("Foot 5", 10, 10, "arbitre");

    private final String libelle;
    private final int joueursMin;
    private final int capaciteMax;
    private final String option;

    TypeTerrain(String libelle, int joueursMin, int capaciteMax, String option) {
        this.libelle = libelle;
        this.joueursMin = joueursMin;
        this.capaciteMax = capaciteMax;
        this.option = option;
    }

    public String getLibelle() {
        return libelle;
    }

    public int getJoueursMin() {
        return joueursMin;
    }

    public int getCapaciteMax() {
        return capaciteMax;
    }

    public String getOption() {
        return option;
    }

    /** Texte du nombre de joueurs accepté (RG04), ex. « 2 à 4 joueurs » ou « 10 joueurs ». */
    public String joueursAcceptes() {
        return joueursMin == capaciteMax ? capaciteMax + " joueurs" : joueursMin + " à " + capaciteMax + " joueurs";
    }
}
