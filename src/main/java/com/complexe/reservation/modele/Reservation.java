package com.complexe.reservation.modele;

import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.etat.EtatEnAttentePaiement;
import com.complexe.reservation.modele.etat.EtatReservation;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;
import java.util.Set;

/**
 * Réservation d'un terrain, au centre des 5 patterns :
 * <ul>
 *   <li>Builder : seule façon de créer une réservation, {@link Builder#build()} vérifie toutes les règles ;</li>
 *   <li>Strategy + Decorator : calculent le prix passé au Builder ;</li>
 *   <li>State : {@link EtatReservation} porte les règles de chaque état ;</li>
 *   <li>Observer : les services publient les événements de la réservation.</li>
 * </ul>
 * Les données sont immuables : une modification (RG15) passe à nouveau par le Builder, qui crée une
 * réservation corrigée gardant le même numéro ({@link Builder#modification(Reservation)}).
 */
public final class Reservation {

    /** RG01 : un match dure toujours 90 minutes. */
    public static final int DUREE_MATCH = 90;
    /** RG01 */
    public static final Set<Integer> DUREES_AUTORISEES = Set.of(DUREE_MATCH);
    /** RG06 */
    public static final int JOURS_RESERVATION_MAX = 14;

    private Integer id;
    private final int clientId;
    private final int terrainId;
    private final TypeTerrain typeTerrain;
    private final LocalDate date;
    private final LocalTime heureDebut;
    private final int duree;
    private final int nbJoueurs;
    /** Nombre de raquettes louées (padel), une par joueur au plus. */
    private final int nbRaquettes;
    private final boolean avecArbitre;
    private final BigDecimal prixTotal;
    private final LocalDateTime dateCreation;
    private final Integer recurrenceId;
    private EtatReservation etat;

    private Reservation(Integer id, int clientId, int terrainId, TypeTerrain typeTerrain, LocalDate date,
                        LocalTime heureDebut, int duree, int nbJoueurs, int nbRaquettes, boolean avecArbitre,
                        BigDecimal prixTotal, LocalDateTime dateCreation, Integer recurrenceId, EtatReservation etat) {
        this.id = id;
        this.clientId = clientId;
        this.terrainId = terrainId;
        this.typeTerrain = typeTerrain;
        this.date = date;
        this.heureDebut = heureDebut;
        this.duree = duree;
        this.nbJoueurs = nbJoueurs;
        this.nbRaquettes = nbRaquettes;
        this.avecArbitre = avecArbitre;
        this.prixTotal = prixTotal;
        this.dateCreation = dateCreation;
        this.recurrenceId = recurrenceId;
        this.etat = etat;
    }

    public static Builder builder(Clock horloge) {
        return new Builder(horloge);
    }

    /**
     * Recrée une réservation déjà enregistrée (lecture en base). Les règles de création ne sont pas
     * revérifiées : une réservation passée reste valide une fois créée.
     */
    public static Reservation reconstituer(int id, int clientId, int terrainId, TypeTerrain typeTerrain,
                                           LocalDate date, LocalTime heureDebut, int duree, int nbJoueurs,
                                           int nbRaquettes, boolean avecArbitre, StatutReservation statut,
                                           BigDecimal prixTotal, LocalDateTime dateCreation, Integer recurrenceId) {
        return new Reservation(id, clientId, terrainId, typeTerrain, date, heureDebut, duree, nbJoueurs,
                nbRaquettes, avecArbitre, prixTotal, dateCreation, recurrenceId, EtatReservation.depuis(statut));
    }

    // ---- Pattern State : chaque action est déléguée à l'état courant, qui renvoie l'état suivant ----

    public void payer(LocalDateTime maintenant) {
        etat = etat.payer(this, maintenant);
    }

    public void annuler(LocalDateTime maintenant) {
        etat = etat.annuler(this, maintenant);
    }

    /** UC12 automatisé : au début du match, une réservation payée passe à Terminee. */
    public void terminer(LocalDateTime maintenant) {
        etat = etat.terminer(this, maintenant);
    }

    /** RG15 : refuse la modification si la réservation est payée, finie ou si le match a commencé. */
    public void verifierModification(LocalDateTime maintenant) {
        etat.verifierModification(this, maintenant);
    }

    public void declarerAbsence(LocalDateTime maintenant) {
        etat = etat.declarerAbsence(this, maintenant);
    }

    // ---- Créneau ----

    public LocalDateTime debut() {
        return LocalDateTime.of(date, heureDebut);
    }

    public LocalDateTime fin() {
        return debut().plusMinutes(duree);
    }

    public boolean chevauche(LocalDateTime autreDebut, LocalDateTime autreFin) {
        return debut().isBefore(autreFin) && autreDebut.isBefore(fin());
    }

    /** RG03 : seules les réservations EnAttentePaiement ou Payee bloquent le terrain. */
    public boolean estActive() {
        return etat.estActive();
    }

    public StatutReservation getStatut() {
        return etat.statut();
    }

    public void setId(int id) {
        if (this.id != null) {
            throw new IllegalStateException("La réservation a déjà un identifiant");
        }
        this.id = id;
    }

    public Integer getId() {
        return id;
    }

    public int getClientId() {
        return clientId;
    }

    public int getTerrainId() {
        return terrainId;
    }

    public TypeTerrain getTypeTerrain() {
        return typeTerrain;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getHeureDebut() {
        return heureDebut;
    }

    public int getDuree() {
        return duree;
    }

    public int getNbJoueurs() {
        return nbJoueurs;
    }

    public boolean isAvecRaquettes() {
        return nbRaquettes > 0;
    }

    public int getNbRaquettes() {
        return nbRaquettes;
    }

    public boolean isAvecArbitre() {
        return avecArbitre;
    }

    public BigDecimal getPrixTotal() {
        return prixTotal;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public Integer getRecurrenceId() {
        return recurrenceId;
    }

    /**
     * Pattern Builder : 3 éléments obligatoires (client, terrain, créneau) et des éléments optionnels
     * (joueurs, raquettes, arbitre). {@link #build()} refuse toute réservation invalide.
     */
    public static final class Builder {

        private final Clock horloge;
        private Utilisateur client;
        private Terrain terrain;
        private LocalDate date;
        private LocalTime heureDebut;
        private int duree;
        private int nbJoueurs = 1;
        private int nbRaquettes;
        private boolean avecArbitre;
        private BigDecimal prixTotal;
        private Integer recurrenceId;
        private boolean limiteAvanceIgnoree;
        private Reservation origine;

        private Builder(Clock horloge) {
            this.horloge = Objects.requireNonNull(horloge, "horloge");
        }

        public Builder client(Utilisateur client) {
            this.client = client;
            return this;
        }

        public Builder terrain(Terrain terrain) {
            this.terrain = terrain;
            return this;
        }

        public Builder creneau(LocalDate date, LocalTime heureDebut, int dureeMinutes) {
            this.date = date;
            this.heureDebut = heureDebut;
            this.duree = dureeMinutes;
            return this;
        }

        public Builder joueurs(int nbJoueurs) {
            this.nbJoueurs = nbJoueurs;
            return this;
        }

        /** RG05 : nombre de raquettes louées (padel), une par joueur au plus ; 0 = aucune. */
        public Builder raquettes(int nombre) {
            this.nbRaquettes = nombre;
            return this;
        }

        public Builder avecArbitre(boolean avecArbitre) {
            this.avecArbitre = avecArbitre;
            return this;
        }

        public Builder prix(BigDecimal prixTotal) {
            this.prixTotal = prixTotal;
            return this;
        }

        /**
         * RG13 : la limite des 14 jours ne s'applique qu'à la première occurrence d'une récurrence.
         * {@code recurrenceId} est null pour un aperçu, quand la récurrence n'est pas encore enregistrée.
         */
        public Builder recurrence(Integer recurrenceId, boolean premiereOccurrence) {
            this.recurrenceId = recurrenceId;
            this.limiteAvanceIgnoree = !premiereOccurrence;
            return this;
        }

        /**
         * RG15 : la réservation construite remplace {@code ancienne} ; elle garde son numéro, sa date de création
         * et sa récurrence. Toutes les règles sont revérifiées ; pour une occurrence de récurrence dont la date
         * ne change pas, la limite des 14 jours reste levée.
         */
        public Builder modification(Reservation ancienne) {
            this.origine = ancienne;
            this.recurrenceId = ancienne.getRecurrenceId();
            return this;
        }

        public Reservation build() {
            exiger(client != null, "UC04", "Le client est obligatoire");
            exiger(terrain != null, "UC04", "Le terrain est obligatoire");
            exiger(date != null && heureDebut != null, "UC04", "Le créneau (date et heure) est obligatoire");
            exiger(client.getId() != null && terrain.getId() != null, "UC04",
                    "Le client et le terrain doivent être enregistrés");
            exiger(!client.isSuspendu(), "RG09",
                    "Votre compte est suspendu après 3 absences : adressez-vous au gérant pour le réactiver");

            // RG15 : une modification reste la réservation du même client, pour le même sport
            if (origine != null) {
                exiger(origine.getClientId() == client.getId(), "RG15",
                        "Vous ne pouvez modifier que vos propres réservations");
                exiger(origine.getTypeTerrain() == terrain.getType(), "RG15",
                        "Une réservation de " + origine.getTypeTerrain().getLibelle().toLowerCase()
                                + " ne peut pas devenir une réservation de " + terrain.getType().getLibelle()
                                .toLowerCase() + " : annulez-la puis réservez à nouveau");
            }

            // RG01
            exiger(DUREES_AUTORISEES.contains(duree), "RG01", "Un match dure " + DUREE_MATCH + " minutes");
            exiger((heureDebut.getMinute() == 0 || heureDebut.getMinute() == 30)
                            && heureDebut.getSecond() == 0 && heureDebut.getNano() == 0,
                    "RG01", "Un créneau commence à l'heure pile ou à la demi-heure");

            // RG02
            exiger(terrain.isActif(), "RG02", "Ce terrain est actuellement fermé");
            exiger(terrain.estOuvert(heureDebut, duree), "RG02",
                    "Le créneau doit commencer et finir pendant les horaires d'ouverture du terrain ("
                            + terrain.getHeureOuverture() + " - " + terrain.getHeureFermeture() + ")");

            // RG04
            TypeTerrain type = terrain.getType();
            exiger(nbJoueurs >= type.getJoueursMin() && nbJoueurs <= type.getCapaciteMax(), "RG04",
                    "Au " + type.getLibelle().toLowerCase() + ", un match se joue à " + type.joueursAcceptes());

            // RG05
            exiger(nbRaquettes == 0 || type == TypeTerrain.PADEL, "RG05", "Les raquettes ne se louent qu'au padel");
            exiger(nbRaquettes >= 0 && nbRaquettes <= nbJoueurs, "RG05",
                    "Une raquette par joueur au plus : entre 0 et " + nbJoueurs + " raquettes");
            exiger(!avecArbitre || terrain.getType() == TypeTerrain.FOOT5, "RG05",
                    "L'arbitre ne se réserve qu'au foot 5");

            // RG06
            LocalDateTime maintenant = LocalDateTime.now(horloge);
            exiger(LocalDateTime.of(date, heureDebut).isAfter(maintenant), "RG06",
                    "Le créneau doit être dans le futur");
            boolean occurrenceInchangee = origine != null && recurrenceId != null && date.equals(origine.getDate());
            exiger(limiteAvanceIgnoree || occurrenceInchangee
                            || !date.isAfter(maintenant.toLocalDate().plusDays(JOURS_RESERVATION_MAX)),
                    "RG06", "On ne peut pas réserver plus de " + JOURS_RESERVATION_MAX + " jours à l'avance");

            exiger(prixTotal != null && prixTotal.signum() >= 0, "UC05",
                    "Le prix doit être calculé avant de créer la réservation");

            return new Reservation(origine == null ? null : origine.getId(), client.getId(), terrain.getId(),
                    terrain.getType(), date, heureDebut, duree, nbJoueurs, nbRaquettes, avecArbitre, prixTotal,
                    origine == null ? maintenant : origine.getDateCreation(), recurrenceId,
                    new EtatEnAttentePaiement());
        }

        private static void exiger(boolean condition, String regle, String message) {
            if (!condition) {
                throw new RegleMetierException(regle, message);
            }
        }
    }
}
