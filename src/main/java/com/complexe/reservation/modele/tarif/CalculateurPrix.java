package com.complexe.reservation.modele.tarif;

import com.complexe.reservation.modele.TarifSaisonnier;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.repository.TarifSaisonnierRepository;
import com.complexe.reservation.modele.tarif.option.OptionArbitre;
import com.complexe.reservation.modele.tarif.option.OptionRaquettes;
import com.complexe.reservation.modele.tarif.option.Prestation;
import com.complexe.reservation.modele.tarif.option.PrestationTerrain;
import com.complexe.reservation.modele.util.Format;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

/**
 * UC05 : calcule le prix d'une réservation.
 * Ordre de calcul : prix de base du terrain, majoration heures pleines (RG11), tarif saisonnier (RG14),
 * remise du profil (Strategy), puis ajout des options (Decorator). Les remises ne portent pas sur les options.
 */
public class CalculateurPrix {

    public static final BigDecimal MAJORATION_HEURE_PLEINE = new BigDecimal("1.25");
    public static final LocalTime DEBUT_HEURES_PLEINES = LocalTime.of(18, 0);

    private final TarifSaisonnierRepository tarifsSaisonniers;

    public CalculateurPrix(TarifSaisonnierRepository tarifsSaisonniers) {
        this.tarifsSaisonniers = tarifsSaisonniers;
    }

    /** RG11 : heures pleines = le week-end, ou en semaine pour un créneau qui commence à 18 h ou après. */
    public static boolean estHeurePleine(LocalDate date, LocalTime debut) {
        DayOfWeek jour = date.getDayOfWeek();
        return jour == DayOfWeek.SATURDAY || jour == DayOfWeek.SUNDAY || !debut.isBefore(DEBUT_HEURES_PLEINES);
    }

    public Prestation calculer(Terrain terrain, LocalDate date, LocalTime debut, int duree,
                               int nbRaquettes, boolean arbitre, PolitiqueTarifaire politique) {
        boolean heurePleine = estHeurePleine(date, debut);
        BigDecimal prix = terrain.calculerPrixBase(duree);
        StringBuilder detail = new StringBuilder(terrain.getNom() + ", " + duree + " min");

        if (heurePleine) {
            prix = prix.multiply(MAJORATION_HEURE_PLEINE);
            detail.append(", heures pleines +25 %");
        }

        Optional<TarifSaisonnier> saison = tarifsSaisonniers.trouverActif(date);
        if (saison.isPresent()) {
            prix = saison.get().appliquer(prix);
            detail.append(", ").append(saison.get().getNom()).append(' ')
                    .append(Format.pourcentage(saison.get().getPourcentage()));
        }

        prix = politique.appliquer(prix, heurePleine).setScale(2, RoundingMode.HALF_UP);
        detail.append(", tarif ").append(politique.libelle());

        Prestation prestation = new PrestationTerrain(detail.toString(), prix);
        if (nbRaquettes > 0) {
            prestation = new OptionRaquettes(prestation, terrain.getPrixOption(), nbRaquettes);
        }
        if (arbitre) {
            prestation = new OptionArbitre(prestation, terrain.getPrixOption());
        }
        return prestation;
    }
}
