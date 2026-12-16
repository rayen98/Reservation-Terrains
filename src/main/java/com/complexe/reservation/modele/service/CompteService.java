package com.complexe.reservation.modele.service;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.Profil;
import com.complexe.reservation.modele.Role;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.repository.UtilisateurRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * UC01 Créer un compte, UC02 S'authentifier, UC11 Souscrire un abonnement, UC20 Réactiver un compte,
 * et la gestion des comptes par le gérant (liste des clients, modification, suspension, création d'un gérant).
 */
public class CompteService {

    public static final int LONGUEUR_MIN_MOT_DE_PASSE = 6;
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Comparator<Utilisateur> PAR_NOM = Comparator
            .comparing((Utilisateur u) -> u.getNom().toLowerCase(Locale.ROOT))
            .thenComparing(u -> u.getPrenom().toLowerCase(Locale.ROOT));

    private final UtilisateurRepository utilisateurs;
    private final Clock horloge;

    public CompteService(UtilisateurRepository utilisateurs, Clock horloge) {
        this.utilisateurs = utilisateurs;
        this.horloge = horloge;
    }

    /** UC01 : un visiteur crée un compte client (profil normal ou étudiant). Jamais un compte gérant. */
    public Utilisateur creerCompte(String nom, String prenom, String email, String telephone, String motDePasse,
                                   Profil profil) {
        String emailNormalise = validerNouveauCompte("UC01", nom, prenom, email, motDePasse);
        Profil profilChoisi = profil == null ? Profil.NORMAL : profil;
        if (profilChoisi == Profil.ABONNE) {
            throw new RegleMetierException("RG12", "Le profil abonné s'obtient en souscrivant un abonnement");
        }
        return utilisateurs.sauvegarder(new Utilisateur(null, nom.trim(), prenom.trim(), emailNormalise,
                nettoyer(telephone), MotDePasse.hacher(motDePasse), Role.CLIENT, profilChoisi, null, 0, false));
    }

    /**
     * Mon compte : le client modifie son nom, son prénom, son e-mail, son téléphone et son profil
     * (normal ou étudiant ; un abonné garde son abonnement). L'e-mail doit rester unique.
     * Le compte de la session est mis à jour lui aussi.
     */
    public Utilisateur modifierInformations(Utilisateur connecte, String nom, String prenom, String email,
                                           String telephone, Profil profil) {
        Autorisation.exigerConnecte(connecte);
        Utilisateur compte = trouver(connecte.getId());
        appliquerInformations(compte, nom, prenom, email, telephone, profil);
        connecte.modifierInformations(compte.getNom(), compte.getPrenom(), compte.getEmail(), compte.getTelephone());
        connecte.changerProfil(compte.getProfil());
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
        return utilisateurs.trouverParEmail(normaliser(email))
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

    // ------------------------------------------------------------------ gestion des comptes par le gérant

    /** Tous les comptes clients, triés par nom (actifs et suspendus). */
    public List<Utilisateur> listerClients(Utilisateur gerant) {
        Autorisation.exigerGerant(gerant);
        return utilisateurs.trouverTous().stream().filter(u -> !u.estGerant()).sorted(PAR_NOM).toList();
    }

    /** Les comptes gérants (consultation seulement). */
    public List<Utilisateur> listerGerants(Utilisateur gerant) {
        Autorisation.exigerGerant(gerant);
        return utilisateurs.trouverGerants().stream().sorted(PAR_NOM).toList();
    }

    public List<Utilisateur> comptesSuspendus(Utilisateur gerant) {
        return listerClients(gerant).stream().filter(Utilisateur::isSuspendu).toList();
    }

    /**
     * Le gérant corrige les informations d'un client (mêmes règles que « Mon compte ») et peut lui donner
     * un nouveau mot de passe s'il l'a oublié. Un mot de passe vide laisse l'ancien inchangé.
     */
    public Utilisateur modifierClient(Utilisateur gerant, int clientId, String nom, String prenom, String email,
                                      String telephone, Profil profil, String nouveauMotDePasse) {
        Autorisation.exigerGerant(gerant);
        Utilisateur client = trouverClient(clientId);
        boolean nouveauMdp = !estVide(nouveauMotDePasse);
        if (nouveauMdp && nouveauMotDePasse.length() < LONGUEUR_MIN_MOT_DE_PASSE) {
            throw new RegleMetierException("COMPTE",
                    "Le nouveau mot de passe doit contenir au moins " + LONGUEUR_MIN_MOT_DE_PASSE + " caractères");
        }
        appliquerInformations(client, nom, prenom, email, telephone, profil);
        if (nouveauMdp) {
            client.changerMotDePasse(MotDePasse.hacher(nouveauMotDePasse));
        }
        return utilisateurs.sauvegarder(client);
    }

    /** Le gérant suspend un compte client : le client ne peut plus réserver jusqu'à sa réactivation (UC20). */
    public Utilisateur suspendreCompte(Utilisateur gerant, int clientId) {
        Autorisation.exigerGerant(gerant);
        Utilisateur client = trouverClient(clientId);
        if (client.isSuspendu()) {
            throw new RegleMetierException("COMPTE", "Ce compte est déjà suspendu");
        }
        client.suspendre();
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

    /**
     * Un gérant connecté crée le compte d'un nouveau gérant (un employé). C'est le seul moyen d'obtenir le rôle
     * gérant : l'inscription publique ne crée que des clients, et un compte client ne change jamais de rôle.
     */
    public Utilisateur creerGerant(Utilisateur gerant, String nom, String prenom, String email, String telephone,
                                   String motDePasse) {
        Autorisation.exigerGerant(gerant);
        String emailNormalise = validerNouveauCompte("COMPTE", nom, prenom, email, motDePasse);
        return utilisateurs.sauvegarder(new Utilisateur(null, nom.trim(), prenom.trim(), emailNormalise,
                nettoyer(telephone), MotDePasse.hacher(motDePasse), Role.GERANT, Profil.NORMAL, null, 0, false));
    }

    public Utilisateur trouver(int utilisateurId) {
        return utilisateurs.trouverParId(utilisateurId)
                .orElseThrow(() -> new RegleMetierException("UC02", "Utilisateur introuvable"));
    }

    /** Crée le compte gérant au premier démarrage s'il n'existe pas encore. */
    public Utilisateur creerGerantSiAbsent(String nom, String prenom, String email, String motDePasse) {
        String emailNormalise = normaliser(email);
        return utilisateurs.trouverParEmail(emailNormalise).orElseGet(() -> utilisateurs.sauvegarder(
                new Utilisateur(null, nom, prenom, emailNormalise, null, MotDePasse.hacher(motDePasse), Role.GERANT,
                        Profil.NORMAL, null, 0, false)));
    }

    /**
     * Crée un compte client de démonstration au démarrage s'il n'existe pas encore. Comme pour le gérant,
     * la longueur minimale du mot de passe (réservée à l'inscription par l'écran) ne s'applique pas.
     */
    public Utilisateur creerClientSiAbsent(String nom, String prenom, String email, String motDePasse) {
        String emailNormalise = normaliser(email);
        return utilisateurs.trouverParEmail(emailNormalise).orElseGet(() -> utilisateurs.sauvegarder(
                new Utilisateur(null, nom, prenom, emailNormalise, null, MotDePasse.hacher(motDePasse), Role.CLIENT,
                        Profil.NORMAL, null, 0, false)));
    }

    // ------------------------------------------------------------------ outils

    /** Vérifie les champs d'un nouveau compte et renvoie l'e-mail normalisé. */
    private String validerNouveauCompte(String regle, String nom, String prenom, String email, String motDePasse) {
        if (estVide(nom) || estVide(prenom)) {
            throw new RegleMetierException(regle, "Le nom et le prénom sont obligatoires");
        }
        String emailNormalise = normaliser(email);
        if (!EMAIL.matcher(emailNormalise).matches()) {
            throw new RegleMetierException(regle, "Adresse e-mail invalide");
        }
        if (motDePasse == null || motDePasse.length() < LONGUEUR_MIN_MOT_DE_PASSE) {
            throw new RegleMetierException(regle,
                    "Le mot de passe doit contenir au moins " + LONGUEUR_MIN_MOT_DE_PASSE + " caractères");
        }
        if (utilisateurs.trouverParEmail(emailNormalise).isPresent()) {
            throw new RegleMetierException(regle, "Un compte existe déjà avec cette adresse e-mail");
        }
        return emailNormalise;
    }

    /**
     * Modifie nom, prénom, e-mail, téléphone et profil d'un compte (sans l'enregistrer).
     * RG12 : on passe de normal à étudiant ou l'inverse ; le profil abonné ne se choisit pas ici.
     */
    private void appliquerInformations(Utilisateur compte, String nom, String prenom, String email,
                                       String telephone, Profil profil) {
        if (estVide(nom) || estVide(prenom)) {
            throw new RegleMetierException("COMPTE", "Le nom et le prénom sont obligatoires");
        }
        String emailNormalise = normaliser(email);
        if (!EMAIL.matcher(emailNormalise).matches()) {
            throw new RegleMetierException("COMPTE", "Adresse e-mail invalide");
        }
        boolean emailPris = utilisateurs.trouverParEmail(emailNormalise)
                .filter(u -> !u.getId().equals(compte.getId())).isPresent();
        if (emailPris) {
            throw new RegleMetierException("COMPTE", "Un autre compte utilise déjà cette adresse e-mail");
        }
        Profil nouveauProfil = compte.getProfil();
        if (profil != null && profil != compte.getProfil()) {
            if (compte.estGerant() || profil == Profil.ABONNE || compte.getProfil() == Profil.ABONNE) {
                throw new RegleMetierException("RG12", "Le profil abonné s'obtient en souscrivant un abonnement "
                        + "et se garde jusqu'à sa fin");
            }
            nouveauProfil = profil;
        }
        compte.modifierInformations(nom.trim(), prenom.trim(), emailNormalise, nettoyer(telephone));
        compte.changerProfil(nouveauProfil);
    }

    /** Un compte client (le gérant ne modifie pas les autres gérants depuis la liste des clients). */
    private Utilisateur trouverClient(int clientId) {
        Utilisateur client = utilisateurs.trouverParId(clientId)
                .orElseThrow(() -> new RegleMetierException("COMPTE", "Client introuvable"));
        if (client.estGerant()) {
            throw new RegleMetierException("COMPTE", "Ce compte est un compte gérant, pas un compte client");
        }
        return client;
    }

    private static String normaliser(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String nettoyer(String telephone) {
        return estVide(telephone) ? null : telephone.trim();
    }

    private static boolean estVide(String valeur) {
        return valeur == null || valeur.isBlank();
    }
}
