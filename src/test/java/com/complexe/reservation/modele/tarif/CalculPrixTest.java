package com.complexe.reservation.modele.tarif;

import static com.complexe.reservation.support.Contexte.assertMontant;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.Profil;
import com.complexe.reservation.modele.repository.memoire.DepotsMemoire;
import com.complexe.reservation.support.Contexte;
import com.complexe.reservation.modele.tarif.option.OptionArbitre;
import com.complexe.reservation.modele.tarif.option.OptionRaquettes;
import com.complexe.reservation.modele.tarif.option.Prestation;
import com.complexe.reservation.modele.tarif.option.PrestationTerrain;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UC05 : patterns Strategy et Decorator, règles RG11, RG12 et RG14. Padel à 40 DT/h, raquettes à 5 DT. */
class CalculPrixTest {

    private static final LocalDate MARDI = Contexte.DEMAIN;
    private static final LocalDate SAMEDI = LocalDate.of(2026, 3, 7);
    private static final LocalTime CREUSE = LocalTime.of(10, 0);
    private static final LocalTime PLEINE = LocalTime.of(19, 0);

    private final Contexte ctx = new Contexte();
    private final CalculateurPrix calculateur = new CalculateurPrix(ctx.app.depots().tarifsSaisonniers());

    private BigDecimal prixPadel(LocalDate date, LocalTime heure, int duree, PolitiqueTarifaire politique) {
        return calculateur.calculer(ctx.padel, date, heure, duree, 0, false, politique).prix();
    }

    @Test
    @DisplayName("RG11 : heures pleines le week-end et en semaine à partir de 18 h")
    void rg11HeuresPleines() {
        assertFalse(CalculateurPrix.estHeurePleine(MARDI, LocalTime.of(17, 30)));
        assertTrue(CalculateurPrix.estHeurePleine(MARDI, LocalTime.of(18, 0)));
        assertTrue(CalculateurPrix.estHeurePleine(SAMEDI, LocalTime.of(9, 0)));
    }

    @Test
    @DisplayName("RG11 : match de 90 min = 1,5 x le prix de l'heure, +25 % en heures pleines")
    void rg11Majoration() {
        assertMontant("60.00", prixPadel(MARDI, CREUSE, 90, new TarifNormal()));
        assertMontant("75.00", prixPadel(MARDI, PLEINE, 90, new TarifNormal()));
        assertMontant("75.00", prixPadel(SAMEDI, CREUSE, 90, new TarifNormal()));
    }

    @Test
    @DisplayName("Strategy / RG11 : abonné -20 %, étudiant -10 % en heures creuses uniquement")
    void strategyRemisesParProfil() {
        assertMontant("48.00", prixPadel(MARDI, CREUSE, 90, new TarifAbonne()));
        assertMontant("60.00", prixPadel(MARDI, PLEINE, 90, new TarifAbonne()));
        assertMontant("54.00", prixPadel(MARDI, CREUSE, 90, new TarifEtudiant()));
        assertMontant("75.00", prixPadel(MARDI, PLEINE, 90, new TarifEtudiant()));
    }

    @Test
    @DisplayName("Strategy : une nouvelle offre s'ajoute sans modifier le calcul existant")
    void strategyNouvelleOffre() {
        PolitiqueTarifaire moitiePrix = (prix, heurePleine) -> prix.divide(BigDecimal.TWO, 2, RoundingMode.HALF_UP);
        assertMontant("30.00", prixPadel(MARDI, CREUSE, 90, moitiePrix));
    }

    @Test
    @DisplayName("Strategy / RG12 : chaque client porte la politique de son profil, un seul à la fois")
    void rg12UnSeulProfil() {
        assertInstanceOf(TarifNormal.class, ctx.client.politiqueTarifaire(MARDI));
        assertInstanceOf(TarifEtudiant.class, ctx.etudiant.politiqueTarifaire(MARDI));

        ctx.etudiant.souscrireAbonnement(MARDI.plusWeeks(4)); // abonnement payé
        assertEquals(Profil.ABONNE, ctx.etudiant.getProfil());
        assertInstanceOf(TarifAbonne.class, ctx.etudiant.politiqueTarifaire(MARDI));
        // abonnement expiré : retour au tarif normal, pas au tarif étudiant
        assertInstanceOf(TarifNormal.class, ctx.etudiant.politiqueTarifaire(MARDI.plusMonths(2)));

        assertThrows(RegleMetierException.class, () -> ctx.app.comptes().creerCompte("X", "Y", "y@test.tn", null,
                "secret", Profil.ABONNE));
    }

    @Test
    @DisplayName("Decorator : chaque option enveloppe la prestation et ajoute son prix")
    void decoratorOptions() {
        Prestation padel = calculateur.calculer(ctx.padel, MARDI, CREUSE, 90, 4, false, new TarifNormal());
        assertInstanceOf(OptionRaquettes.class, padel);
        assertMontant("80.00", padel.prix()); // 60 + 4 raquettes x 5 DT
        assertTrue(padel.description().contains("Location de 4 raquettes : 20"), padel.description());

        Prestation foot = calculateur.calculer(ctx.foot, MARDI, CREUSE, 90, 0, true, new TarifNormal());
        assertMontant("140.00", foot.prix()); // 120 + arbitre 20 DT
    }

    @Test
    @DisplayName("Decorator : les options se combinent librement")
    void decoratorCombinaison() {
        Prestation p = new OptionArbitre(new OptionRaquettes(new PrestationTerrain("Terrain", BigDecimal.TEN),
                new BigDecimal("5"), 2), new BigDecimal("20"));
        assertMontant("40.00", p.prix());
    }

    @Test
    @DisplayName("Les remises ne portent pas sur les options")
    void remiseSansLesOptions() {
        Prestation p = calculateur.calculer(ctx.padel, MARDI, CREUSE, 90, 4, false, new TarifAbonne());
        assertMontant("68.00", p.prix()); // 60 x 0,8 + 4 x 5
    }

    @Test
    @DisplayName("RG14 : un tarif saisonnier modifie le prix pendant sa période")
    void rg14TarifSaisonnier() {
        ctx.app.tarifs().ajouterTarifSaisonnier(ctx.gerant, "Ramadan", LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 31), new BigDecimal("10"));

        assertMontant("66.00", prixPadel(MARDI, CREUSE, 90, new TarifNormal()));
        assertMontant("66.00", prixPadel(MARDI, PLEINE, 90, new TarifAbonne())); // 60 x 1,25 x 1,1 x 0,8
        assertMontant("60.00", prixPadel(LocalDate.of(2026, 4, 7), CREUSE, 90, new TarifNormal()));
    }

    @Test
    @DisplayName("RG14 : deux périodes de tarif saisonnier ne peuvent pas se chevaucher")
    void rg14PasDeChevauchement() {
        ctx.app.tarifs().ajouterTarifSaisonnier(ctx.gerant, "Été", LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 8, 31), new BigDecimal("15"));

        RegleMetierException e = assertThrows(RegleMetierException.class, () -> ctx.app.tarifs()
                .ajouterTarifSaisonnier(ctx.gerant, "Rentrée", LocalDate.of(2026, 8, 31), LocalDate.of(2026, 9, 15),
                        new BigDecimal("-10")));
        assertEquals("RG14", e.getRegle());
        ctx.app.tarifs().ajouterTarifSaisonnier(ctx.gerant, "Rentrée", LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 15), new BigDecimal("-10"));
        assertEquals(2, ctx.app.tarifs().listerTarifsSaisonniers().size());
    }

    @Test
    @DisplayName("Sans tarif saisonnier, le dépôt n'en renvoie aucun")
    void aucunTarifSaisonnier() {
        assertTrue(new DepotsMemoire.TarifsSaisonniers().trouverActif(MARDI).isEmpty());
    }
}
