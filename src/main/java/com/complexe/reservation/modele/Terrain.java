package com.complexe.reservation.modele;

import com.complexe.reservation.modele.exception.RegleMetierException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;

/** Terrain de padel ou de foot 5, avec ses horaires d'ouverture et ses prix. */
public class Terrain {

    private Integer id;
    private String nom;
    private final TypeTerrain type;
    private LocalTime heureOuverture;
    private LocalTime heureFermeture;
    /** Prix d'une heure de terrain, avant majorations et remises. */
    private BigDecimal prixBase;
    /** Prix de l'option du terrain : raquettes au padel, arbitre au foot 5. */
    private BigDecimal prixOption;
    private boolean actif;

    public Terrain(Integer id, String nom, TypeTerrain type, LocalTime heureOuverture, LocalTime heureFermeture,
                   BigDecimal prixBase, BigDecimal prixOption, boolean actif) {
        if (type == null) {
            throw new RegleMetierException("UC14", "Le type de terrain est obligatoire");
        }
        this.id = id;
        this.type = type;
        setNom(nom);
        setHoraires(heureOuverture, heureFermeture);
        setPrix(prixBase, prixOption);
        this.actif = actif;
    }

    /** RG02 : le créneau commence et finit dans les horaires d'ouverture (pas de passage par minuit). */
    public boolean estOuvert(LocalTime debut, int dureeMinutes) {
        if (!actif || debut == null || dureeMinutes <= 0) {
            return false;
        }
        LocalTime fin = debut.plusMinutes(dureeMinutes);
        boolean passeMinuit = !fin.isAfter(debut);
        return !passeMinuit && !debut.isBefore(heureOuverture) && !fin.isAfter(heureFermeture);
    }

    /** Prix du terrain pour la durée donnée, au tarif de base (prix horaire au prorata). */
    public BigDecimal calculerPrixBase(int dureeMinutes) {
        return prixBase.multiply(BigDecimal.valueOf(dureeMinutes))
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    public int getCapaciteMax() {
        return type.getCapaciteMax();
    }

    public void setNom(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("UC14", "Le nom du terrain est obligatoire");
        }
        this.nom = nom.trim();
    }

    public void setHoraires(LocalTime ouverture, LocalTime fermeture) {
        if (ouverture == null || fermeture == null || !ouverture.isBefore(fermeture)) {
            throw new RegleMetierException("RG02", "L'heure d'ouverture doit précéder l'heure de fermeture");
        }
        this.heureOuverture = ouverture;
        this.heureFermeture = fermeture;
    }

    public void setPrix(BigDecimal prixBase, BigDecimal prixOption) {
        if (prixBase == null || prixOption == null || prixBase.signum() < 0 || prixOption.signum() < 0) {
            throw new RegleMetierException("UC15", "Les prix doivent être des montants positifs");
        }
        this.prixBase = prixBase;
        this.prixOption = prixOption;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public TypeTerrain getType() {
        return type;
    }

    public LocalTime getHeureOuverture() {
        return heureOuverture;
    }

    public LocalTime getHeureFermeture() {
        return heureFermeture;
    }

    public BigDecimal getPrixBase() {
        return prixBase;
    }

    public BigDecimal getPrixOption() {
        return prixOption;
    }

    public boolean isActif() {
        return actif;
    }

    @Override
    public String toString() {
        return nom + " (" + type.getLibelle() + ")";
    }
}
