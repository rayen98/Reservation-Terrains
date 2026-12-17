package com.complexe.reservation.modele;

import com.complexe.reservation.modele.exception.RegleMetierException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/**
 * Réservation hebdomadaire (« chaque mardi ») entre deux dates, 3 mois au plus (RG13).
 * Un abonnement est une récurrence particulière : le même créneau {@link #SEMAINES_ABONNEMENT} semaines de suite.
 */
public class Recurrence {

    public static final int DUREE_MAX_MOIS = 3;
    /** Un mois d'abonnement : un match garanti par semaine, 4 semaines de suite. */
    public static final int SEMAINES_ABONNEMENT = 4;
    private static final String[] JOURS = {"LUNDI", "MARDI", "MERCREDI", "JEUDI", "VENDREDI", "SAMEDI", "DIMANCHE"};

    private Integer id;
    private final int clientId;
    private final int terrainId;
    private final DayOfWeek jourSemaine;
    private final LocalTime heureDebut;
    private final int duree;
    private final LocalDate dateDebut;
    private final LocalDate dateFin;
    private final boolean abonnement;

    public Recurrence(Integer id, int clientId, int terrainId, DayOfWeek jourSemaine, LocalTime heureDebut,
                      int duree, LocalDate dateDebut, LocalDate dateFin) {
        this(id, clientId, terrainId, jourSemaine, heureDebut, duree, dateDebut, dateFin, false);
    }

    /** Abonnement d'un mois : le créneau du premier match, répété chaque semaine pendant 4 semaines. */
    public static Recurrence abonnement(int clientId, int terrainId, LocalDate premierMatch, LocalTime heureDebut,
                                        int duree) {
        return new Recurrence(null, clientId, terrainId, premierMatch.getDayOfWeek(), heureDebut, duree,
                premierMatch, premierMatch.plusWeeks(SEMAINES_ABONNEMENT - 1), true);
    }

    public Recurrence(Integer id, int clientId, int terrainId, DayOfWeek jourSemaine, LocalTime heureDebut,
                      int duree, LocalDate dateDebut, LocalDate dateFin, boolean abonnement) {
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
        this.abonnement = abonnement;
    }

    /** Dernier jour couvert par l'abonnement : la veille du jour où commencerait une 5e semaine. */
    public LocalDate finAbonnement() {
        return dateDebut.plusWeeks(SEMAINES_ABONNEMENT).minusDays(1);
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

    public boolean isAbonnement() {
        return abonnement;
    }
}
