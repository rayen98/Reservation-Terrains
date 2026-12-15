package com.complexe.reservation.modele;

import com.complexe.reservation.modele.exception.RegleMetierException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** RG14 : augmente ou baisse le prix d'un pourcentage pendant une période. */
public class TarifSaisonnier {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    private Integer id;
    private final String nom;
    private final LocalDate dateDebut;
    private final LocalDate dateFin;
    /** Ex. 10 pour +10 %, -15 pour -15 %. */
    private final BigDecimal pourcentage;

    public TarifSaisonnier(Integer id, String nom, LocalDate dateDebut, LocalDate dateFin, BigDecimal pourcentage) {
        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("UC19", "Le nom du tarif saisonnier est obligatoire");
        }
        if (dateDebut == null || dateFin == null || dateFin.isBefore(dateDebut)) {
            throw new RegleMetierException("RG14", "La date de fin doit être postérieure ou égale à la date de début");
        }
        if (pourcentage == null || pourcentage.compareTo(BigDecimal.valueOf(-100)) <= 0) {
            throw new RegleMetierException("RG14", "Le pourcentage doit être supérieur à -100 %");
        }
        this.id = id;
        this.nom = nom.trim();
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.pourcentage = pourcentage;
    }

    public boolean estActif(LocalDate date) {
        return !date.isBefore(dateDebut) && !date.isAfter(dateFin);
    }

    public BigDecimal appliquer(BigDecimal prix) {
        BigDecimal coefficient = BigDecimal.ONE.add(pourcentage.divide(CENT, 4, RoundingMode.HALF_UP));
        return prix.multiply(coefficient).setScale(2, RoundingMode.HALF_UP);
    }

    /** RG14 : deux périodes ne peuvent pas se chevaucher (bornes incluses). */
    public boolean chevauche(TarifSaisonnier autre) {
        return !dateDebut.isAfter(autre.dateFin) && !autre.dateDebut.isAfter(dateFin);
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

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public BigDecimal getPourcentage() {
        return pourcentage;
    }
}
