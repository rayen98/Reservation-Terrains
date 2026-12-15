package com.complexe.reservation.modele;

import com.complexe.reservation.modele.exception.RegleMetierException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/** Réservation hebdomadaire (« chaque mardi ») entre deux dates, 3 mois au plus (RG13). */
public class Recurrence {

    public static final int DUREE_MAX_MOIS = 3;
    private static final String[] JOURS = {"LUNDI", "MARDI", "MERCREDI", "JEUDI", "VENDREDI", "SAMEDI", "DIMANCHE"};

    private Integer id;
    private final int clientId;
    private final int terrainId;
    private final DayOfWeek jourSemaine;
    private final LocalTime heureDebut;
    private final int duree;
    private final LocalDate dateDebut;
    private final LocalDate dateFin;

    public Recurrence(Integer id, int clientId, int terrainId, DayOfWeek jourSemaine, LocalTime heureDebut,
                      int duree, LocalDate dateDebut, LocalDate dateFin) {
        if (dateDebut == null || dateFin == null || jourSemaine == null || heureDebut == null) {
            throw new RegleMetierException("RG13", "Le jour, l'heure et les dates de début et de fin sont obligatoires");
        }
        if (dateFin.isBefore(dateDebut)) {
            throw new RegleMetierException("RG13", "La date de fin doit suivre la date de début");
        }
        if (dateFin.isAfter(dateDebut.plusMonths(DUREE_MAX_MOIS))) {
            throw new RegleMetierException("RG13", "Une réservation récurrente dure 3 mois au plus");
        }
        this.id = id;
        this.clientId = clientId;
        this.terrainId = terrainId;
        this.jourSemaine = jourSemaine;
        this.heureDebut = heureDebut;
        this.duree = duree;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
    }

    /** Dates des occurrences : même jour de la semaine, chaque semaine, entre début et fin (inclus). */
    public List<LocalDate> dates() {
        List<LocalDate> dates = new ArrayList<>();
        LocalDate date = dateDebut.with(TemporalAdjusters.nextOrSame(jourSemaine));
        while (!date.isAfter(dateFin)) {
            dates.add(date);
            date = date.plusWeeks(1);
        }
        return dates;
    }

    public static String jourEnFrancais(DayOfWeek jour) {
        return JOURS[jour.getValue() - 1];
    }

    public static DayOfWeek jourDepuisFrancais(String jour) {
        for (int i = 0; i < JOURS.length; i++) {
            if (JOURS[i].equalsIgnoreCase(jour)) {
                return DayOfWeek.of(i + 1);
            }
        }
        throw new IllegalArgumentException("Jour inconnu : " + jour);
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

    public int getTerrainId() {
        return terrainId;
    }

    public DayOfWeek getJourSemaine() {
        return jourSemaine;
    }

    public LocalTime getHeureDebut() {
        return heureDebut;
    }

    public int getDuree() {
        return duree;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }
}
