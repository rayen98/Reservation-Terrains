package com.complexe.reservation.modele.service;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.Paiement;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutReservation;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypePaiement;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.repository.PaiementRepository;
import com.complexe.reservation.modele.repository.ReservationRepository;
import com.complexe.reservation.modele.repository.TerrainRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.Month;
import java.time.Year;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * UC16 Consulter les statistiques : réservations, taux d'occupation, annulations, absences, chiffre d'affaires,
 * pour le mois en cours, une année au choix (détail mois par mois) ou depuis l'ouverture (détail année par année).
 */
public class StatistiquesService {

    /** Statuts qui ont occupé le terrain (une absence a bloqué le créneau). */
    private static final Set<StatutReservation> OCCUPENT = EnumSet.of(StatutReservation.EN_ATTENTE_PAIEMENT,
            StatutReservation.PAYEE, StatutReservation.TERMINEE, StatutReservation.NO_SHOW);

    private final ReservationRepository reservations;
    private final PaiementRepository paiements;
    private final TerrainRepository terrains;
    private final Clock horloge;

    public StatistiquesService(ReservationRepository reservations, PaiementRepository paiements,
                               TerrainRepository terrains, Clock horloge) {
        this.reservations = reservations;
        this.paiements = paiements;
        this.terrains = terrains;
        this.horloge = horloge;
    }

    public record Statistiques(LocalDate debut, LocalDate fin, int nbReservations, int nbAnnulations,
                               int nbAbsences, double tauxOccupation, BigDecimal chiffreAffaires) {
    }

    /** UC16 : le mois en cours, du 1er au dernier jour. */
    public Statistiques moisEnCours(Utilisateur gerant) {
        return mois(gerant, YearMonth.now(horloge));
    }

    /** Un mois, du 1er au dernier jour (sert aussi au détail d'une année). */
    public Statistiques mois(Utilisateur gerant, YearMonth mois) {
        return calculer(gerant, mois.atDay(1), mois.atEndOfMonth());
    }

    /** UC16 : une année entière. */
    public Statistiques annee(Utilisateur gerant, Year annee) {
        return calculer(gerant, annee.atDay(1), annee.atMonth(Month.DECEMBER).atEndOfMonth());
    }

    /** Le détail d'une année, mois par mois (12 lignes, de janvier à décembre). */
    public List<Statistiques> moisParMois(Utilisateur gerant, Year annee) {
        return Arrays.stream(Month.values()).map(m -> mois(gerant, annee.atMonth(m))).toList();
    }

    /**
     * UC16 : depuis l'ouverture, c'est-à-dire de la première réservation (ou du premier paiement) jusqu'à
     * aujourd'hui, ou jusqu'à la dernière réservation si elle est plus tard.
     */
    public Statistiques depuisOuverture(Utilisateur gerant) {
        Autorisation.exigerGerant(gerant);
        return calculer(gerant, debutActivite(), finActivite());
    }

    /** Le détail depuis l'ouverture, année par année (la première et la dernière année sont partielles). */
    public List<Statistiques> anneeParAnnee(Utilisateur gerant) {
        Autorisation.exigerGerant(gerant);
        LocalDate debut = debutActivite();
        LocalDate fin = finActivite();
        return IntStream.rangeClosed(debut.getYear(), fin.getYear())
                .mapToObj(Year::of)
                .map(a -> calculer(gerant, max(a.atDay(1), debut), min(a.atMonth(Month.DECEMBER).atEndOfMonth(), fin)))
                .toList();
    }

    private LocalDate debutActivite() {
        return Stream.concat(reservations.trouverTous().stream().map(Reservation::getDate),
                        paiements.trouverTous().stream().map(p -> p.getDatePaiement().toLocalDate()))
                .min(Comparator.naturalOrder())
                .orElse(LocalDate.now(horloge));
    }

    private LocalDate finActivite() {
        LocalDate aujourdhui = LocalDate.now(horloge);
        return reservations.trouverTous().stream().map(Reservation::getDate)
                .filter(aujourdhui::isBefore)
                .max(Comparator.naturalOrder())
                .orElse(aujourdhui);
    }

    private static LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }

    /** UC16 : n'importe quelle période, du {@code debut} au {@code fin} inclus. */
    public Statistiques calculer(Utilisateur gerant, LocalDate debut, LocalDate fin) {
        Autorisation.exigerGerant(gerant);
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new RegleMetierException("UC16", "Période invalide");
        }
        List<Reservation> periode = reservations.trouverEntre(debut, fin);
        int annulations = (int) periode.stream().filter(r -> r.getStatut() == StatutReservation.ANNULEE).count();
        int absences = (int) periode.stream().filter(r -> r.getStatut() == StatutReservation.NO_SHOW).count();

        long minutesOccupees = periode.stream().filter(r -> OCCUPENT.contains(r.getStatut()))
                .mapToLong(Reservation::getDuree).sum();
        long jours = ChronoUnit.DAYS.between(debut, fin) + 1;
        long minutesOuvertes = jours * terrains.trouverTous().stream().filter(Terrain::isActif)
                .mapToLong(t -> Duration.between(t.getHeureOuverture(), t.getHeureFermeture()).toMinutes()).sum();
        double taux = minutesOuvertes == 0 ? 0 : Math.round(minutesOccupees * 1000.0 / minutesOuvertes) / 10.0;

        BigDecimal chiffreAffaires = BigDecimal.ZERO;
        for (Paiement p : paiements.trouverTous()) {
            LocalDate jour = p.getDatePaiement().toLocalDate();
            if (jour.isBefore(debut) || jour.isAfter(fin)) {
                continue;
            }
            chiffreAffaires = p.getType() == TypePaiement.PAIEMENT
                    ? chiffreAffaires.add(p.getMontant())
                    : chiffreAffaires.subtract(p.getMontant());
        }
        return new Statistiques(debut, fin, periode.size(), annulations, absences, taux, chiffreAffaires);
    }
}
