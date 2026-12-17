package com.complexe.reservation.modele.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.Profil;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.support.Contexte;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** UC01, UC02, UC11, UC20. */
class CompteServiceTest {

    private final Contexte ctx = new Contexte();
    private final CompteService comptes = ctx.app.comptes();

    private static String refus(Executable action) {
        return assertThrows(RegleMetierException.class, action).getRegle();
    }

    @Test
    @DisplayName("UC01 / UC02 : créer un compte puis se connecter ; le mot de passe est haché")
    void creerEtSeConnecter() {
        Utilisateur u = comptes.creerCompte("Haddad", "Nour", " Nour@Test.tn ", null, "motdepasse", Profil.ETUDIANT);

        assertEquals("nour@test.tn", u.getEmail());
        assertNotEquals("motdepasse", u.getMotDePasseHash());
        assertEquals(u, comptes.seConnecter("NOUR@test.tn", "motdepasse"));
        assertEquals("UC02", refus(() -> comptes.seConnecter("nour@test.tn", "mauvais")));
        assertEquals("UC02", refus(() -> comptes.seConnecter("inconnu@test.tn", "motdepasse")));
    }

    @Test
    @DisplayName("UC01 : saisies invalides refusées avec un message clair")
    void saisiesInvalides() {
        assertEquals("UC01", refus(() -> comptes.creerCompte("", "Nour", "n@test.tn", null, "secret", null)));
        assertEquals("UC01", refus(() -> comptes.creerCompte("H", "Nour", "pas-un-email", null, "secret", null)));
        assertEquals("UC01", refus(() -> comptes.creerCompte("H", "Nour", "n@test.tn", null, "123", null)));
        assertEquals("UC01", refus(() -> comptes.creerCompte("H", "Nour", "sami@test.tn", null, "secret", null)));
    }

    @Test
    @DisplayName("Le gérant crée le compte d'un client (mêmes règles que l'inscription) ; un client ne le peut pas")
    void gerantCreeUnClient() {
        Utilisateur cree = comptes.creerClient(ctx.gerant, "Haddad", "Amine", "amine@test.tn", "22000000", "secret",
                Profil.ETUDIANT);
        assertFalse(cree.estGerant());
        assertEquals(Profil.ETUDIANT, cree.getProfil());
        assertEquals(cree.getId(), comptes.seConnecter("amine@test.tn", "secret").getId());

        assertEquals("UC02", refus(() -> comptes.creerClient(ctx.client, "X", "Y", "x@test.tn", null, "secret",
                Profil.NORMAL)));
        assertEquals("UC01", refus(() -> comptes.creerClient(ctx.gerant, "X", "Y", "amine@test.tn", null, "secret",
                Profil.NORMAL)), "e-mail déjà pris");
    }

    @Test
    @DisplayName("RG12 : le profil abonné reste bloqué pendant l'abonnement ; après sa fin, le client en change")
    void profilApresAbonnement() {
        Utilisateur etudiant = comptes.trouver(ctx.etudiant.getId());
        etudiant.souscrireAbonnement(LocalDate.of(2026, 3, 29)); // abonnement payé, comme après un encaissement
        ctx.app.depots().utilisateurs().sauvegarder(etudiant);
        assertEquals(Profil.ABONNE, etudiant.profilEnVigueur(LocalDate.of(2026, 3, 29)));
        assertEquals("RG12", refus(() -> comptes.modifierInformations(ctx.etudiant, "Trabelsi", "Lina",
                "lina@test.tn", null, Profil.ETUDIANT)));

        ctx.horloge.regler(LocalDateTime.of(2026, 3, 30, 9, 0)); // le lendemain de la fin
        assertEquals(Profil.NORMAL, etudiant.profilEnVigueur(LocalDate.of(2026, 3, 30)));
        comptes.modifierInformations(ctx.etudiant, "Trabelsi", "Lina", "lina@test.tn", null, Profil.ETUDIANT);
        assertEquals(Profil.ETUDIANT, comptes.trouver(ctx.etudiant.getId()).getProfil());
    }

    @Test
    @DisplayName("UC20 : seul le gérant réactive, et seulement un compte suspendu")
    void reactivation() {
        assertEquals("UC02", refus(() -> comptes.reactiverCompte(ctx.client, ctx.etudiant.getId())));
        assertEquals("UC20", refus(() -> comptes.reactiverCompte(ctx.gerant, ctx.etudiant.getId())));
        assertTrue(comptes.comptesSuspendus(ctx.gerant).isEmpty());
    }

    @Test
    @DisplayName("Comptes de démonstration : admin et user créés une seule fois, connexion avec 1234")
    void comptesDeDemonstration() {
        Utilisateur admin = comptes.creerGerantSiAbsent("Admin", "Complexe", "admin@gmail.com", "1234");
        Utilisateur user = comptes.creerClientSiAbsent("User", "Démo", "user@gmail.com", "1234");

        assertTrue(comptes.seConnecter("admin@gmail.com", "1234").estGerant());
        assertTrue(!comptes.seConnecter("user@gmail.com", "1234").estGerant());
        assertEquals(admin.getId(), comptes.creerGerantSiAbsent("Admin", "Complexe", "admin@gmail.com", "1234").getId());
        assertEquals(user.getId(), comptes.creerClientSiAbsent("User", "Démo", "user@gmail.com", "1234").getId());
    }

    @Test
    @DisplayName("Mon compte : le client change son nom, son e-mail, son téléphone et son profil")
    void modifierMesInformations() {
        comptes.modifierInformations(ctx.client, " Ben Salah ", "Sami", "Sami.BenSalah@gmail.com", "22111222",
                Profil.ETUDIANT);

        Utilisateur relu = comptes.trouver(ctx.client.getId());
        assertEquals("Ben Salah", relu.getNom());
        assertEquals("sami.bensalah@gmail.com", relu.getEmail());
        assertEquals("22111222", relu.getTelephone());
        assertEquals(Profil.ETUDIANT, relu.getProfil());
        assertEquals("Sami Ben Salah", ctx.client.nomComplet(), "la session est à jour");
        assertEquals(ctx.client.getId(), comptes.seConnecter("sami.bensalah@gmail.com", "secret1").getId());

        assertEquals("COMPTE", refus(() -> comptes.modifierInformations(ctx.client, "Ben Salah", "Sami",
                "lina@test.tn", null, Profil.NORMAL)));
        assertEquals("COMPTE", refus(() -> comptes.modifierInformations(ctx.client, "", "Sami",
                "sami@gmail.com", null, Profil.NORMAL)));
        assertEquals("COMPTE", refus(() -> comptes.modifierInformations(ctx.client, "Ben Salah", "Sami",
                "pas-un-email", null, Profil.NORMAL)));
        assertEquals("RG12", refus(() -> comptes.modifierInformations(ctx.client, "Ben Salah", "Sami",
                "sami@gmail.com", null, Profil.ABONNE)));
    }

    @Test
    @DisplayName("Mon compte : changer de mot de passe demande l'ancien et une confirmation identique")
    void changerMonMotDePasse() {
        assertEquals("COMPTE", refus(() -> comptes.changerMotDePasse(ctx.client, "faux", "nouveau1", "nouveau1")));
        assertEquals("COMPTE", refus(() -> comptes.changerMotDePasse(ctx.client, "secret1", "court", "court")));
        assertEquals("COMPTE", refus(() -> comptes.changerMotDePasse(ctx.client, "secret1", "nouveau1", "autre12")));

        comptes.changerMotDePasse(ctx.client, "secret1", "nouveau1", "nouveau1");
        assertEquals(ctx.client.getId(), comptes.seConnecter("sami@test.tn", "nouveau1").getId());
        assertEquals("UC02", refus(() -> comptes.seConnecter("sami@test.tn", "secret1")));
    }

    @Test
    @DisplayName("Gérant : liste des clients, modification, suspension puis réactivation")
    void gererLesClients() {
        assertEquals(List.of("Sami Ben Ali", "Lina Trabelsi"),
                comptes.listerClients(ctx.gerant).stream().map(Utilisateur::nomComplet).toList());
        assertEquals("UC02", refus(() -> comptes.listerClients(ctx.client)));

        comptes.modifierClient(ctx.gerant, ctx.client.getId(), "Ben Ali", "Sami", "sami.pro@gmail.com", "",
                Profil.ETUDIANT, "nouveau1");
        Utilisateur relu = comptes.trouver(ctx.client.getId());
        assertEquals("sami.pro@gmail.com", relu.getEmail());
        assertEquals(Profil.ETUDIANT, relu.getProfil());
        assertEquals(null, relu.getTelephone());
        assertEquals(relu.getId(), comptes.seConnecter("sami.pro@gmail.com", "nouveau1").getId());

        // Mot de passe vide : l'ancien est gardé ; trop court : refusé ; e-mail d'un autre compte : refusé.
        comptes.modifierClient(ctx.gerant, ctx.client.getId(), "Ben Ali", "Sami", "sami.pro@gmail.com", null,
                Profil.ETUDIANT, "");
        assertEquals(relu.getId(), comptes.seConnecter("sami.pro@gmail.com", "nouveau1").getId());
        assertEquals("COMPTE", refus(() -> comptes.modifierClient(ctx.gerant, ctx.client.getId(), "Ben Ali", "Sami",
                "sami.pro@gmail.com", null, Profil.NORMAL, "123")));
        assertEquals("COMPTE", refus(() -> comptes.modifierClient(ctx.gerant, ctx.client.getId(), "Ben Ali", "Sami",
                "lina@test.tn", null, Profil.NORMAL, null)));
        assertEquals("UC02", refus(() -> comptes.modifierClient(ctx.etudiant, ctx.client.getId(), "X", "Y",
                "x@test.tn", null, Profil.NORMAL, null)));

        comptes.suspendreCompte(ctx.gerant, ctx.client.getId());
        assertEquals(List.of(ctx.client.getId()),
                comptes.comptesSuspendus(ctx.gerant).stream().map(Utilisateur::getId).toList());
        assertEquals("COMPTE", refus(() -> comptes.suspendreCompte(ctx.gerant, ctx.client.getId())));
        comptes.reactiverCompte(ctx.gerant, ctx.client.getId());
        assertTrue(comptes.comptesSuspendus(ctx.gerant).isEmpty());
    }

    @Test
    @DisplayName("Rôle gérant : seul un gérant connecté crée un gérant ; les comptes gérants restent hors de la liste")
    void creerUnCompteGerant() {
        Utilisateur nouveau = comptes.creerGerant(ctx.gerant, "Jaziri", "Omar", "Omar@gmail.com", "22333444",
                "gerant2");

        assertTrue(comptes.seConnecter("omar@gmail.com", "gerant2").estGerant());
        assertEquals(2, comptes.listerGerants(ctx.gerant).size());
        assertTrue(comptes.listerClients(ctx.gerant).stream().noneMatch(Utilisateur::estGerant));
        assertEquals("UC02", refus(() -> comptes.creerGerant(ctx.client, "Pirate", "Pirate", "p@gmail.com", null,
                "pirate1")));
        assertEquals("COMPTE", refus(() -> comptes.creerGerant(ctx.gerant, "Autre", "Omar", "omar@gmail.com", null,
                "gerant3")));
        assertEquals("COMPTE", refus(() -> comptes.creerGerant(ctx.gerant, "Court", "Mdp", "c@gmail.com", null,
                "123")));
        // Un gérant ne se modifie ni ne se suspend depuis la liste des clients.
        assertEquals("COMPTE", refus(() -> comptes.suspendreCompte(ctx.gerant, nouveau.getId())));
        assertEquals("COMPTE", refus(() -> comptes.modifierClient(ctx.gerant, nouveau.getId(), "Jaziri", "Omar",
                "omar@gmail.com", null, null, null)));
        // L'inscription publique crée toujours un client.
        assertTrue(!comptes.creerCompte("Visiteur", "Ali", "ali@gmail.com", null, "secret", null).estGerant());
    }
}
