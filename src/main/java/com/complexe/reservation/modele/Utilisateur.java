package com.complexe.reservation.modele;

import com.complexe.reservation.modele.tarif.PolitiqueTarifaire;
import com.complexe.reservation.modele.tarif.TarifAbonne;
import com.complexe.reservation.modele.tarif.TarifEtudiant;
import com.complexe.reservation.modele.tarif.TarifNormal;
import java.time.LocalDate;

/** Client ou gérant du complexe. Un visiteur n'a pas de compte, donc pas d'objet Utilisateur. */
public class Utilisateur {

    /** RG09 : 3 absences suspendent le compte. */
    public static final int ABSENCES_AVANT_SUSPENSION = 3;

    private Integer id;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private String motDePasseHash;
    private final Role role;
    private Profil profil;
    private LocalDate dateFinAbonnement;
    private int nbAbsences;
    private boolean suspendu;

    public Utilisateur(Integer id, String nom, String prenom, String email, String telephone, String motDePasseHash,
                       Role role, Profil profil, LocalDate dateFinAbonnement, int nbAbsences, boolean suspendu) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.telephone = telephone;
        this.motDePasseHash = motDePasseHash;
        this.role = role;
        this.profil = profil == null ? Profil.NORMAL : profil;
        this.dateFinAbonnement = dateFinAbonnement;
        this.nbAbsences = nbAbsences;
        this.suspendu = suspendu;
    }

    public boolean estGerant() {
        return role == Role.GERANT;
    }

    public boolean abonnementActif(LocalDate date) {
        return profil == Profil.ABONNE && dateFinAbonnement != null && !date.isAfter(dateFinAbonnement);
    }

    /** Profil qui s'applique à cette date : un abonnement terminé revient au profil normal. */
    public Profil profilEnVigueur(LocalDate date) {
        return profil == Profil.ABONNE && !abonnementActif(date) ? Profil.NORMAL : profil;
    }

    /** Pattern Strategy : chaque client porte sa politique tarifaire, choisie selon son profil à cette date. */
    public PolitiqueTarifaire politiqueTarifaire(LocalDate dateCreneau) {
        return switch (profilEnVigueur(dateCreneau)) {
            case NORMAL -> new TarifNormal();
            case ETUDIANT -> new TarifEtudiant();
            case ABONNE -> new TarifAbonne();
        };
    }

    /**
     * UC11 / RG12 : l'abonnement payé remplace le profil précédent (un seul profil à la fois) jusqu'à
     * {@code dateFin} ; ensuite le client paie le tarif normal et peut redevenir étudiant.
     */
    public void souscrireAbonnement(LocalDate dateFin) {
        this.profil = Profil.ABONNE;
        this.dateFinAbonnement = dateFin;
    }

    /** RG09 : ajoute une absence ; renvoie true si le compte vient d'être (ou était déjà) suspendu. */
    public boolean enregistrerAbsence() {
        nbAbsences++;
        if (nbAbsences >= ABSENCES_AVANT_SUSPENSION) {
            suspendu = true;
        }
        return suspendu;
    }

    /** RG09 : la réactivation remet le compteur d'absences à zéro. */
    public void reactiver() {
        suspendu = false;
        nbAbsences = 0;
    }

    /** Le gérant suspend un compte client (comportement abusif, impayés...) ; il le réactivera plus tard. */
    public void suspendre() {
        suspendu = true;
    }

    /** Mon compte : le client met à jour ses informations (déjà vérifiées par CompteService). */
    public void modifierInformations(String nom, String prenom, String email, String telephone) {
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.telephone = telephone;
    }

    public void changerMotDePasse(String nouveauHash) {
        this.motDePasseHash = nouveauHash;
    }

    /** RG12 : le client passe de normal à étudiant (ou l'inverse) ; un seul profil à la fois. */
    public void changerProfil(Profil nouveauProfil) {
        this.profil = nouveauProfil;
    }

    public String nomComplet() {
        return prenom + " " + nom;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getEmail() {
        return email;
    }

    public String getTelephone() {
        return telephone;
    }

    public String getMotDePasseHash() {
        return motDePasseHash;
    }

    public Role getRole() {
        return role;
    }

    public Profil getProfil() {
        return profil;
    }

    public LocalDate getDateFinAbonnement() {
        return dateFinAbonnement;
    }

    public int getNbAbsences() {
        return nbAbsences;
    }

    public boolean isSuspendu() {
        return suspendu;
    }

    @Override
    public String toString() {
        return nomComplet() + " <" + email + ">";
    }
}
