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
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** UC16 Consulter les statistiques : occupation, annulations, absences, chiffre d'affaires. */
public class StatistiquesService {

    /** Statuts qui ont occupé le terrain (une absence a bloqué le créneau). */
    private static final Set<StatutReservation> OCCUPENT = EnumSet.of(StatutReservation.EN_ATTENTE_PAIEMENT,
            StatutReservation.PAYEE, StatutReservation.TERMINEE, StatutReservation.NO_SHOW);

    private final ReservationRepository reservations;
    private final PaiementRepository paiements;
    private final TerrainRepository terrains;

    public StatistiquesService(ReservationRepository reservations, PaiementRepository paiements,
                               TerrainRepository terrains) {
        this.reservations = reservations;
        this.paiements = paiements;
        this.terrains = terrains;
    }

    public record Statistiques(LocalDate debut, LocalDate fin, int nbReservations, int nbAnnulations,
                               int nbAbsences, double tauxOccupation, BigDecimal chiffreAffaires) {
    }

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
