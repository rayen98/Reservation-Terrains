package com.complexe.reservation;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.email.EnvoyeurEmailJournal;
import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.InscriptionAttente;
import com.complexe.reservation.modele.Paiement;
import com.complexe.reservation.modele.Profil;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.service.DemandeReservation;
import com.complexe.reservation.modele.service.StatistiquesService.Statistiques;
import com.complexe.reservation.modele.util.Format;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Démonstration en console du cœur métier, en mémoire (aucune base nécessaire).
 * Elle sera remplacée par l'interface utilisateur.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        ZoneId zone = ZoneId.systemDefault();
        Clock horloge = Clock.fixed(LocalDateTime.of(2026, 3, 2, 9, 0).atZone(zone).toInstant(), zone);
        Application app = Application.enMemoire(new EnvoyeurEmailJournal(), horloge);

        titre("Mise en place (gérant, terrains, clients)");
        Utilisateur gerant = app.comptes().creerGerantSiAbsent("Admin", "Gérant", "gerant@gmail.com", "admin123");
        Terrain padel = app.terrains().ajouter(gerant, "Terrain Padel A", TypeTerrain.PADEL, LocalTime.of(8, 0),
                LocalTime.of(23, 0), new BigDecimal("40"), new BigDecimal("5"));
        app.terrains().ajouter(gerant, "Foot 5 A", TypeTerrain.FOOT5, LocalTime.of(8, 0), LocalTime.of(23, 0),
                new BigDecimal("80"), new BigDecimal("20"));
        Utilisateur sami = app.comptes().creerCompte("Ben Ali", "Sami", "sami@exemple.tn", "20000000", "secret1",
                Profil.NORMAL);
        Utilisateur lina = app.comptes().creerCompte("Trabelsi", "Lina", "lina@exemple.tn", "21000000", "secret2",
                Profil.ETUDIANT);
        System.out.println("Maintenant : " + LocalDateTime.now(horloge) + " (lundi)");

        LocalDate demain = LocalDate.now(horloge).plusDays(1);
        DemandeReservation demande = new DemandeReservation(padel.getId(), demain, LocalTime.of(19, 0),
                Reservation.DUREE_MATCH, 4,
                4, false);

        titre("UC05 Devis pour Sami (heures pleines + 4 raquettes)");
        System.out.println(app.reservations().devis(sami, demande).description());

        titre("UC04 Réservation refusée : trop de joueurs (RG04)");
        essayer(() -> app.reservations().reserver(sami, new DemandeReservation(padel.getId(), demain,
                LocalTime.of(19, 0), Reservation.DUREE_MATCH, 5, 0, false)));

        titre("UC04 Réservation de Sami");
        Reservation reservation = app.reservations().reserver(sami, demande);
        System.out.println("Réservation n°" + reservation.getId() + " : " + reservation.getStatut().getLibelle()
                + ", " + Format.montant(reservation.getPrixTotal()));

        titre("RG03 Lina veut le même créneau, puis s'inscrit en liste d'attente (UC07)");
        essayer(() -> app.reservations().reserver(lina, demande));
        InscriptionAttente inscription = app.listeAttente().inscrire(lina, TypeTerrain.PADEL, demain,
                LocalTime.of(19, 0), Reservation.DUREE_MATCH);
        System.out.println("Lina est en position " + app.listeAttente().position(inscription));

        titre("UC08 Le gérant encaisse le paiement de Sami");
        app.reservations().encaisser(gerant, reservation.getId());
        System.out.println("Réservation : " + reservation.getStatut().getLibelle());

        titre("UC09 Sami annule : remboursement à remettre, Lina est prévenue");
        Optional<Paiement> remboursement = app.reservations().annuler(sami, reservation.getId());
        remboursement.ifPresent(p -> System.out.println("Remboursement à remettre : " + Format.montant(p.getMontant())));
        System.out.println("Statut de Lina en liste d'attente : " + inscription.getStatut());

        titre("UC17 Journal des messages");
        app.depots().notifications().trouverParDestinataire(sami.getId())
                .forEach(n -> System.out.println("Sami  <- " + n.getMessage()));
        app.depots().notifications().trouverParDestinataire(lina.getId())
                .forEach(n -> System.out.println("Lina  <- " + n.getMessage()));
        app.depots().notifications().trouverPourGerants()
                .forEach(n -> System.out.println("Gérant <- " + n.getMessage()));

        titre("UC16 Statistiques du jour de la réservation");
        Statistiques stats = app.statistiques().calculer(gerant, LocalDate.now(horloge), demain);
        System.out.println(stats.nbReservations() + " réservation(s), " + stats.nbAnnulations() + " annulation(s), "
                + stats.nbAbsences() + " absence(s), occupation " + stats.tauxOccupation() + " %, CA "
                + Format.montant(stats.chiffreAffaires()));
    }

    private static void titre(String texte) {
        System.out.println();
        System.out.println("=== " + texte + " ===");
    }

    private static void essayer(Supplier<?> action) {
        try {
            action.get();
            System.out.println("Accepté");
        } catch (RegleMetierException e) {
            System.out.println("Refusé [" + e.getRegle() + "] : " + e.getMessage());
        }
    }
}
