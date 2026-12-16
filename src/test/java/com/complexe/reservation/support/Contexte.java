package com.complexe.reservation.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.complexe.reservation.modele.Application;
import com.complexe.reservation.modele.Profil;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.service.DemandeReservation;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Jeu de données commun aux tests, en mémoire.
 * Maintenant = lundi 2 mars 2026 à 9 h. Un terrain de padel (40 DT/h, raquettes 5 DT)
 * et un terrain de foot 5 (80 DT/h, arbitre 20 DT), ouverts de 8 h à 23 h.
 */
public class Contexte {

    public static final LocalDateTime MAINTENANT = LocalDateTime.of(2026, 3, 2, 9, 0);
    /** Mardi 3 mars 2026. */
    public static final LocalDate DEMAIN = MAINTENANT.toLocalDate().plusDays(1);

    public final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    public final EnvoyeurEmailMemoire emails = new EnvoyeurEmailMemoire();
    public final Application app = Application.enMemoire(emails, horloge);

    public final Utilisateur gerant;
    public final Utilisateur client;
    public final Utilisateur etudiant;
    public final Terrain padel;
    public final Terrain foot;

    public Contexte() {
        gerant = app.comptes().creerGerantSiAbsent("Admin", "Gérant", "gerant@gmail.com", "admin123");
        client = app.comptes().creerCompte("Ben Ali", "Sami", "sami@test.tn", "20000000", "secret1", Profil.NORMAL);
        etudiant = app.comptes().creerCompte("Trabelsi", "Lina", "lina@test.tn", "21000000", "secret2",
                Profil.ETUDIANT);
        padel = app.terrains().ajouter(gerant, "Terrain Padel A", TypeTerrain.PADEL, LocalTime.of(8, 0), LocalTime.of(23, 0),
                new BigDecimal("40"), new BigDecimal("5"));
        foot = app.terrains().ajouter(gerant, "Foot 5 A", TypeTerrain.FOOT5, LocalTime.of(8, 0), LocalTime.of(23, 0),
                new BigDecimal("80"), new BigDecimal("20"));
    }

    public Utilisateur nouveauClient(String prenom) {
        return app.comptes().creerCompte("Test", prenom, prenom.toLowerCase() + "@test.tn", null, "secret",
                Profil.NORMAL);
    }

    public DemandeReservation padel(LocalDate date, LocalTime heure, int duree) {
        return new DemandeReservation(padel.getId(), date, heure, duree, 4, 0, false);
    }

    public Reservation reserverPadel(Utilisateur qui, LocalDate date, LocalTime heure, int duree) {
        return app.reservations().reserver(qui, padel(date, heure, duree));
    }

    public static void assertMontant(String attendu, BigDecimal obtenu) {
        assertEquals(0, new BigDecimal(attendu).compareTo(obtenu), "attendu " + attendu + ", obtenu " + obtenu);
    }
}
