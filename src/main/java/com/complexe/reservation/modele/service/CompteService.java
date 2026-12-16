package com.complexe.reservation.modele.service;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.Profil;
import com.complexe.reservation.modele.Role;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.repository.UtilisateurRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** UC01 Créer un compte, UC02 S'authentifier, UC11 Souscrire un abonnement, UC20 Réactiver un compte. */
public class CompteService {

    public static final int LONGUEUR_MIN_MOT_DE_PASSE = 6;
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UtilisateurRepository utilisateurs;
    private final Clock horloge;

    public CompteService(UtilisateurRepository utilisateurs, Clock horloge) {
        this.utilisateurs = utilisateurs;
        this.horloge = horloge;
    }

    /** UC01 : un visiteur crée un compte client (profil normal ou étudiant). */
    public Utilisateur creerCompte(String nom, String prenom, String email, String telephone, String motDePasse,
                                   Profil profil) {
        if (estVide(nom) || estVide(prenom)) {
            throw new RegleMetierException("UC01", "Le nom et le prénom sont obligatoires");
        }
        String emailNormalise = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(emailNormalise).matches()) {
            throw new RegleMetierException("UC01", "Adresse e-mail invalide");
        }
        if (motDePasse == null || motDePasse.length() < LONGUEUR_MIN_MOT_DE_PASSE) {
            throw new RegleMetierException("UC01",
                    "Le mot de passe doit contenir au moins " + LONGUEUR_MIN_MOT_DE_PASSE + " caractères");
        }
        Profil profilChoisi = profil == null ? Profil.NORMAL : profil;
        if (profilChoisi == Profil.ABONNE) {
            throw new RegleMetierException("RG12", "Le profil abonné s'obtient en souscrivant un abonnement");
        }
        if (utilisateurs.trouverParEmail(emailNormalise).isPresent()) {
            throw new RegleMetierException("UC01", "Un compte existe déjà avec cette adresse e-mail");
        }
        return utilisateurs.sauvegarder(new Utilisateur(null, nom.trim(), prenom.trim(), emailNormalise,
                telephone == null ? null : telephone.trim(), MotDePasse.hacher(motDePasse), Role.CLIENT,
                profilChoisi, null, 0, false));
    }

    /**
     * Mon compte : le client modifie son nom, son prénom, son e-mail, son téléphone et son profil
     * (normal ou étudiant ; un abonné garde son abonnement). L'e-mail doit rester unique.
     * Le compte de la session est mis à jour lui aussi.
     */
    public Utilisateur modifierInformations(Utilisateur connecte, String nom, String prenom, String email,
                                           String telephone, Profil profil) {
        Autorisation.exigerConnecte(connecte);
        if (estVide(nom) || estVide(prenom)) {
            throw new RegleMetierException("COMPTE", "Le nom et le prénom sont obligatoires");
        }
        String emailNormalise = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(emailNormalise).matches()) {
            throw new RegleMetierException("COMPTE", "Adresse e-mail invalide");
        }
        boolean emailPris = utilisateurs.trouverParEmail(emailNormalise)
                .filter(u -> !u.getId().equals(connecte.getId())).isPresent();
        if (emailPris) {
            throw new RegleMetierException("COMPTE", "Un autre compte utilise déjà cette adresse e-mail");
        }
        Utilisateur compte = trouver(connecte.getId());
        Profil nouveauProfil = compte.getProfil();
        if (profil != null && profil != compte.getProfil()) {
            if (compte.estGerant() || profil == Profil.ABONNE || compte.getProfil() == Profil.ABONNE) {
                throw new RegleMetierException("RG12", "Le profil abonné s'obtient en souscrivant un abonnement "
                        + "et se garde jusqu'à sa fin");
            }
            nouveauProfil = profil;
        }
        String tel = estVide(telephone) ? null : telephone.trim();
        for (Utilisateur u : List.of(compte, connecte)) {
            u.modifierInformations(nom.trim(), prenom.trim(), emailNormalise, tel);
            u.changerProfil(nouveauProfil);
        }
        return utilisateurs.sauvegarder(compte);
    }

    /** Mon compte : changement du mot de passe, après vérification de l'ancien. */
    public Utilisateur changerMotDePasse(Utilisateur connecte, String ancien, String nouveau, String confirmation) {
        Autorisation.exigerConnecte(connecte);
        Utilisateur compte = trouver(connecte.getId());
        if (ancien == null || !MotDePasse.verifier(ancien, compte.getMotDePasseHash())) {
            throw new RegleMetierException("COMPTE", "Le mot de passe actuel est incorrect");
        }
        if (nouveau == null || nouveau.length() < LONGUEUR_MIN_MOT_DE_PASSE) {
            throw new RegleMetierException("COMPTE",
                    "Le nouveau mot de passe doit contenir au moins " + LONGUEUR_MIN_MOT_DE_PASSE + " caractères");
        }
        if (!nouveau.equals(confirmation)) {
            throw new RegleMetierException("COMPTE", "Les deux nouveaux mots de passe ne sont pas identiques");
        }
        String hash = MotDePasse.hacher(nouveau);
        compte.changerMotDePasse(hash);
        connecte.changerMotDePasse(hash);
        return utilisateurs.sauvegarder(compte);
    }

    /** UC02 : renvoie l'utilisateur connecté, ou refuse sans préciser lequel des deux champs est faux. */
    public Utilisateur seConnecter(String email, String motDePasse) {
        String emailNormalise = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        return utilisateurs.trouverParEmail(emailNormalise)
                .filter(u -> MotDePasse.verifier(motDePasse, u.getMotDePasseHash()))
                .orElseThrow(() -> new RegleMetierException("UC02", "E-mail ou mot de passe incorrect"));
    }

    /**
     * UC11 / RG12 : le client devient abonné (son profil précédent est remplacé).
     * Un abonnement encore actif est prolongé à partir de sa date de fin.
     */
    public Utilisateur souscrireAbonnement(Utilisateur connecte, int nombreMois) {
        Autorisation.exigerConnecte(connecte);
        Utilisateur client = trouver(connecte.getId()); // état à jour (absences, profil) avant modification
        if (client.estGerant()) {
            throw new RegleMetierException("UC11", "Seul un client peut souscrire un abonnement");
        }
        if (nombreMois < 1 || nombreMois > 12) {
            throw new RegleMetierException("UC11", "La durée d'abonnement doit être comprise entre 1 et 12 mois");
        }
        LocalDate aujourdhui = LocalDate.now(horloge);
        LocalDate depart = client.abonnementActif(aujourdhui) ? client.getDateFinAbonnement() : aujourdhui;
        client.souscrireAbonnement(depart.plusMonths(nombreMois));
        return utilisateurs.sauvegarder(client);
    }

    /** UC20 / RG09 : le gérant réactive un compte suspendu, le compteur d'absences repart à zéro. */
    public Utilisateur reactiverCompte(Utilisateur gerant, int clientId) {
        Autorisation.exigerGerant(gerant);
        Utilisateur client = utilisateurs.trouverParId(clientId)
                .orElseThrow(() -> new RegleMetierException("UC20", "Client introuvable"));
        if (!client.isSuspendu()) {
            throw new RegleMetierException("UC20", "Ce compte n'est pas suspendu");
        }
        client.reactiver();
        return utilisateurs.sauvegarder(client);
    }

    public Utilisateur trouver(int utilisateurId) {
        return utilisateurs.trouverParId(utilisateurId)
                .orElseThrow(() -> new RegleMetierException("UC02", "Utilisateur introuvable"));
    }

    public List<Utilisateur> comptesSuspendus(Utilisateur gerant) {
        Autorisation.exigerGerant(gerant);
        return utilisateurs.trouverTous().stream().filter(Utilisateur::isSuspendu).toList();
    }

    /** Crée le compte gérant au premier démarrage s'il n'existe pas encore. */
    public Utilisateur creerGerantSiAbsent(String nom, String prenom, String email, String motDePasse) {
        String emailNormalise = email.trim().toLowerCase(Locale.ROOT);
        return utilisateurs.trouverParEmail(emailNormalise).orElseGet(() -> utilisateurs.sauvegarder(
                new Utilisateur(null, nom, prenom, emailNormalise, null, MotDePasse.hacher(motDePasse), Role.GERANT,
                        Profil.NORMAL, null, 0, false)));
    }

    /**
     * Crée un compte client de démonstration au démarrage s'il n'existe pas encore. Comme pour le gérant,
     * la longueur minimale du mot de passe (réservée à l'inscription par l'écran) ne s'applique pas.
     */
    public Utilisateur creerClientSiAbsent(String nom, String prenom, String email, String motDePasse) {
        String emailNormalise = email.trim().toLowerCase(Locale.ROOT);
        return utilisateurs.trouverParEmail(emailNormalise).orElseGet(() -> utilisateurs.sauvegarder(
                new Utilisateur(null, nom, prenom, emailNormalise, null, MotDePasse.hacher(motDePasse), Role.CLIENT,
                        Profil.NORMAL, null, 0, false)));
    }

    private static boolean estVide(String valeur) {
        return valeur == null || valeur.isBlank();
    }
}
