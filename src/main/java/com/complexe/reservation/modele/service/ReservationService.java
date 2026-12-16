package com.complexe.reservation.modele.service;

import com.complexe.reservation.modele.evenement.EvenementReservation;
import com.complexe.reservation.modele.evenement.PublicateurEvenements;
import com.complexe.reservation.modele.evenement.TypeEvenement;
import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.Paiement;
import com.complexe.reservation.modele.Recurrence;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutReservation;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypePaiement;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.repository.PaiementRepository;
import com.complexe.reservation.modele.repository.RecurrenceRepository;
import com.complexe.reservation.modele.repository.ReservationRepository;
import com.complexe.reservation.modele.repository.TerrainRepository;
import com.complexe.reservation.modele.repository.UtilisateurRepository;
import com.complexe.reservation.modele.tarif.CalculateurPrix;
import com.complexe.reservation.modele.tarif.option.Prestation;
import com.complexe.reservation.modele.util.Format;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Cycle de vie d'une réservation : UC03 disponibilités, UC04 réserver, UC05 prix, UC08 encaisser,
 * UC09 annuler, UC10 consulter, UC12 fin automatique du match, UC13 absence, UC18 récurrence, RG15 modifier.
 */
public class ReservationService {

    private final ReservationRepository reservations;
    private final TerrainRepository terrains;
    private final UtilisateurRepository utilisateurs;
    private final PaiementRepository paiements;
    private final RecurrenceRepository recurrences;
    private final CalculateurPrix calculateurPrix;
    private final PublicateurEvenements publicateur;
    private final Clock horloge;

    public ReservationService(ReservationRepository reservations, TerrainRepository terrains,
                              UtilisateurRepository utilisateurs, PaiementRepository paiements,
                              RecurrenceRepository recurrences, CalculateurPrix calculateurPrix,
                              PublicateurEvenements publicateur, Clock horloge) {
        this.reservations = reservations;
        this.terrains = terrains;
        this.utilisateurs = utilisateurs;
        this.paiements = paiements;
        this.recurrences = recurrences;
        this.calculateurPrix = calculateurPrix;
        this.publicateur = publicateur;
        this.horloge = horloge;
    }

    // ------------------------------------------------------------------ UC03 Disponibilités

    /** Terrains du type demandé, ouverts et libres sur tout le créneau. */
    public List<Terrain> terrainsDisponibles(TypeTerrain type, LocalDate date, LocalTime heure, int duree) {
        LocalDateTime debut = LocalDateTime.of(date, heure);
        LocalDateTime fin = debut.plusMinutes(duree);
        return terrains.trouverParType(type).stream()
                .filter(t -> t.estOuvert(heure, duree))
                .filter(t -> estLibre(t.getId(), debut, fin))
                .toList();
    }

    /** Vrai si au moins un terrain de ce type est ouvert sur ce créneau (libre ou non). */
    public boolean creneauOuvert(TypeTerrain type, LocalTime heure, int duree) {
        return terrains.trouverParType(type).stream().anyMatch(t -> t.estOuvert(heure, duree));
    }

    /**
     * UC03 : toutes les heures de début d'un match (90 min) sur un terrain pour une date, par pas de 30 minutes,
     * avec leur état : libre (vert), déjà réservé (rouge) ou passé.
     */
    public List<Creneau> creneaux(int terrainId, LocalDate date) {
        Terrain terrain = terrain(terrainId);
        int duree = Reservation.DUREE_MATCH;
        LocalDateTime maintenant = maintenant();
        List<Creneau> creneaux = new ArrayList<>();
        LocalTime heure = arrondirALaDemiHeure(terrain.getHeureOuverture());
        while (heure != null && terrain.estOuvert(heure, duree)) {
            LocalDateTime debut = LocalDateTime.of(date, heure);
            Creneau.Etat etat = !debut.isAfter(maintenant) ? Creneau.Etat.PASSE
                    : estLibre(terrainId, debut, debut.plusMinutes(duree)) ? Creneau.Etat.LIBRE
                    : Creneau.Etat.RESERVE;
            creneaux.add(new Creneau(heure, etat));
            LocalTime suivante = heure.plusMinutes(30);
            heure = suivante.isAfter(heure) ? suivante : null;
        }
        return creneaux;
    }

    /** Vrai si le terrain est ouvert et libre pour un match de 90 minutes à cette date et cette heure. */
    public boolean terrainLibre(int terrainId, LocalDate date, LocalTime heure) {
        Terrain terrain = terrain(terrainId);
        LocalDateTime debut = LocalDateTime.of(date, heure);
        return terrain.estOuvert(heure, Reservation.DUREE_MATCH)
                && estLibre(terrainId, debut, debut.plusMinutes(Reservation.DUREE_MATCH));
    }

    // ------------------------------------------------------------------ UC05 Prix

    /** UC04 étape 5 : récapitulatif du prix (tarif du client + options) avant confirmation. */
    public Prestation devis(Utilisateur connecte, DemandeReservation demande) {
        Autorisation.exigerConnecte(connecte);
        Utilisateur client = aJour(connecte);
        Terrain terrain = terrain(demande.terrainId());
        return calculateurPrix.calculer(terrain, demande.date(), demande.heureDebut(), demande.duree(),
                demande.nbRaquettes(), demande.arbitre(), client.politiqueTarifaire(demande.date()));
    }

    // ------------------------------------------------------------------ UC04 Réserver

    public Reservation reserver(Utilisateur connecte, DemandeReservation demande) {
        Autorisation.exigerConnecte(connecte);
        Utilisateur client = aJour(connecte);
        Reservation reservation = construire(client, demande, null, true);
        verifierLibre(reservation);
        reservations.sauvegarder(reservation);
        publier(TypeEvenement.RESERVATION_CREEE, reservation, client, null);
        return reservation;
    }

    // ------------------------------------------------------------------ RG15 Modifier

    /**
     * RG15 : le client peut modifier sa réservation tant qu'elle n'est pas payée et que le match n'a pas
     * commencé (règle portée par l'état, pattern State). Utilisé avant d'ouvrir la fenêtre de modification.
     */
    public Reservation verifierModifiable(Utilisateur connecte, int reservationId) {
        Autorisation.exigerConnecte(connecte);
        Reservation reservation = trouver(reservationId);
        if (reservation.getClientId() != connecte.getId()) {
            throw new RegleMetierException("RG15", "Vous ne pouvez modifier que vos propres réservations");
        }
        reservation.verifierModification(maintenant());
        return reservation;
    }

    /**
     * RG15 : date, heure, durée, terrain (du même type), joueurs et option peuvent changer. Toutes les règles
     * d'une nouvelle réservation sont revérifiées (Builder, RG03 hors la réservation elle-même) et le prix est
     * recalculé (Strategy + Decorator). La réservation garde son numéro.
     */
    public Reservation modifier(Utilisateur connecte, int reservationId, DemandeReservation demande) {
        Reservation ancienne = verifierModifiable(connecte, reservationId);
        Utilisateur client = aJour(connecte);
        Reservation modifiee = preparer(client, demande).modification(ancienne).build();
        verifierLibre(modifiee);
        reservations.sauvegarder(modifiee);
        publier(TypeEvenement.RESERVATION_MODIFIEE, modifiee, client, "Ancien créneau : "
                + Format.date(ancienne.getDate()) + " à " + Format.heure(ancienne.getHeureDebut()) + ", "
                + ancienne.getDuree() + " min, " + Format.montant(ancienne.getPrixTotal()) + ".");
        return modifiee;
    }

    // ------------------------------------------------------------------ UC18 Réservation récurrente

    /**
     * RG13 : crée d'un coup une réservation par semaine, même jour et même heure, jusqu'à la date de fin.
     * La première occurrence respecte toutes les règles ; les semaines où le terrain est pris sont ignorées
     * et le client en est prévenu.
     */
    public ResultatRecurrence reserverRecurrent(Utilisateur connecte, DemandeReservation premiere,
                                                LocalDate dateFin) {
        Autorisation.exigerConnecte(connecte);
        if (dateFin == null) {
            throw new RegleMetierException("RG13", "Choisissez la date de fin de la réservation récurrente");
        }
        Utilisateur client = aJour(connecte);
        Recurrence recurrence = new Recurrence(null, client.getId(), premiere.terrainId(),
                premiere.date().getDayOfWeek(), premiere.heureDebut(), premiere.duree(), premiere.date(), dateFin);

        // Vérifie toutes les règles sur la première occurrence avant d'enregistrer quoi que ce soit.
        construire(client, premiere, null, true);

        List<LocalDate> libres = new ArrayList<>();
        List<LocalDate> ignorees = new ArrayList<>();
        for (LocalDate date : recurrence.dates()) {
            LocalDateTime debut = LocalDateTime.of(date, premiere.heureDebut());
            if (estLibre(premiere.terrainId(), debut, debut.plusMinutes(premiere.duree()))) {
                libres.add(date);
            } else {
                ignorees.add(date);
            }
        }
        if (libres.isEmpty()) {
            throw new RegleMetierException("RG13", "Le terrain est déjà pris toutes les semaines demandées");
        }

        recurrences.sauvegarder(recurrence);
        LocalDate premiereDate = recurrence.dates().getFirst();
        List<Reservation> creees = new ArrayList<>();
        for (LocalDate date : libres) {
            Reservation reservation = construire(client, premiere.pourDate(date), recurrence.getId(),
                    date.equals(premiereDate));
            reservations.sauvegarder(reservation);
            creees.add(reservation);
        }

        String detail = creees.size() + " réservation(s) créée(s), chaque "
                + Recurrence.jourEnFrancais(recurrence.getJourSemaine()).toLowerCase() + " à "
                + Format.heure(premiere.heureDebut()) + " jusqu'au " + Format.date(dateFin) + ".";
        if (!ignorees.isEmpty()) {
            detail += " Semaines non créées car le terrain est déjà pris : "
                    + ignorees.stream().map(Format::date).collect(Collectors.joining(", ")) + ".";
        }
        publier(TypeEvenement.RECURRENCE_CREEE, null, client, detail);
        return new ResultatRecurrence(recurrence, creees, ignorees);
    }

    // ------------------------------------------------------------------ UC08 Encaisser

    /** UC08 / RG07 : le gérant encaisse en espèces avant le match ; la réservation passe à Payee. */
    public Paiement encaisser(Utilisateur gerant, int reservationId) {
        Autorisation.exigerGerant(gerant);
        Reservation reservation = trouver(reservationId);
        LocalDateTime maintenant = maintenant();
        reservation.payer(maintenant);
        reservations.sauvegarder(reservation);
        Paiement paiement = paiements.sauvegarder(new Paiement(null, reservation.getId(), reservation.getPrixTotal(),
                maintenant, TypePaiement.PAIEMENT, true));
        publier(TypeEvenement.PAIEMENT_ENCAISSE, reservation, client(reservation), null);
        return paiement;
    }

    // ------------------------------------------------------------------ UC09 Annuler

    /**
     * UC09 / RG08 : annulation par le client (ses propres réservations) ou par le gérant.
     *
     * @return le remboursement à remettre au comptoir si la réservation était payée
     */
    public Optional<Paiement> annuler(Utilisateur acteur, int reservationId) {
        Autorisation.exigerConnecte(acteur);
        Reservation reservation = trouver(reservationId);
        if (!acteur.estGerant() && reservation.getClientId() != acteur.getId()) {
            throw new RegleMetierException("UC09", "Vous ne pouvez annuler que vos propres réservations");
        }
        boolean etaitPayee = reservation.getStatut() == StatutReservation.PAYEE;
        LocalDateTime maintenant = maintenant();
        reservation.annuler(maintenant);
        reservations.sauvegarder(reservation);

        Paiement remboursement = null;
        String detail = "Annulation sans frais.";
        if (etaitPayee) {
            remboursement = paiements.sauvegarder(new Paiement(null, reservation.getId(), reservation.getPrixTotal(),
                    maintenant, TypePaiement.REMBOURSEMENT, false));
            detail = "Remboursement de " + Format.montant(reservation.getPrixTotal())
                    + " à retirer en espèces au comptoir.";
        }
        publier(TypeEvenement.RESERVATION_ANNULEE, reservation, client(reservation), detail);
        return Optional.ofNullable(remboursement);
    }

    /** UC09 étape 5 : le gérant a remis le remboursement en espèces. */
    public Paiement marquerRemboursementRemis(Utilisateur gerant, int paiementId) {
        Autorisation.exigerGerant(gerant);
        Paiement paiement = paiements.trouverParId(paiementId)
                .filter(p -> p.getType() == TypePaiement.REMBOURSEMENT)
                .orElseThrow(() -> new RegleMetierException("UC09", "Remboursement introuvable"));
        paiement.marquerRemis();
        return paiements.sauvegarder(paiement);
    }

    public List<Paiement> remboursementsARemettre(Utilisateur gerant) {
        Autorisation.exigerGerant(gerant);
        return paiements.trouverRemboursementsARemettre();
    }

    // ------------------------------------------------------------------ UC12 / UC13 Fin du match et absence

    /**
     * UC12 automatisé : toute réservation payée dont le match a commencé passe à Terminee, sans action du
     * gérant. Appelé au démarrage puis chaque minute par l'application (comme les listes d'attente).
     *
     * @return les réservations terminées par cet appel
     */
    public List<Reservation> terminerMatchsCommences() {
        LocalDateTime maintenant = maintenant();
        List<Reservation> terminees = reservations.trouverParStatut(StatutReservation.PAYEE).stream()
                .filter(r -> !maintenant.isBefore(r.debut()))
                .toList();
        for (Reservation reservation : terminees) {
            reservation.terminer(maintenant);
            reservations.sauvegarder(reservation);
            publier(TypeEvenement.RESERVATION_TERMINEE, reservation, client(reservation), null);
        }
        return terminees;
    }

    /** UC13 / RG09 : réservation non payée, client absent : NoShow ; 3 absences suspendent le compte. */
    public Reservation declarerAbsence(Utilisateur gerant, int reservationId) {
        Autorisation.exigerGerant(gerant);
        Reservation reservation = trouver(reservationId);
        reservation.declarerAbsence(maintenant());
        reservations.sauvegarder(reservation);

        Utilisateur client = client(reservation);
        boolean suspendu = client.enregistrerAbsence();
        utilisateurs.sauvegarder(client);

        String detail = "Absences : " + client.getNbAbsences() + "/" + Utilisateur.ABSENCES_AVANT_SUSPENSION + ".";
        if (suspendu) {
            detail += " Le compte est suspendu : il doit être réactivé par le gérant.";
        }
        publier(TypeEvenement.ABSENCE_DECLAREE, reservation, client, detail);
        return reservation;
    }

    // ------------------------------------------------------------------ UC10 Consulter

    public List<Reservation> reservationsDuClient(Utilisateur client) {
        Autorisation.exigerConnecte(client);
        return reservations.trouverParClient(client.getId()).stream()
                .sorted(Comparator.comparing(Reservation::debut))
                .toList();
    }

    /** Liste des clients du gérant : nombre de réservations de chaque client (hors annulées), par identifiant. */
    public java.util.Map<Integer, Long> nombreReservationsParClient(Utilisateur gerant) {
        Autorisation.exigerGerant(gerant);
        return reservations.trouverTous().stream()
                .filter(r -> r.getStatut() != StatutReservation.ANNULEE)
                .collect(Collectors.groupingBy(Reservation::getClientId, Collectors.counting()));
    }

    /** Planning du gérant : les réservations d'aujourd'hui et des jours suivants, par date, heure puis terrain. */
    public List<Reservation> planning(Utilisateur gerant) {
        Autorisation.exigerGerant(gerant);
        LocalDate aujourdhui = maintenant().toLocalDate();
        return reservations.trouverTous().stream()
                .filter(r -> !r.getDate().isBefore(aujourdhui))
                .sorted(Comparator.comparing(Reservation::debut).thenComparing(Reservation::getTerrainId))
                .toList();
    }

    /**
     * Historique du gérant : les réservations des jours passés, le jour le plus récent en premier
     * (dans un même jour, par heure puis terrain).
     */
    public List<Reservation> historique(Utilisateur gerant) {
        Autorisation.exigerGerant(gerant);
        LocalDate aujourdhui = maintenant().toLocalDate();
        return reservations.trouverTous().stream()
                .filter(r -> r.getDate().isBefore(aujourdhui))
                .sorted(Comparator.comparing(Reservation::getDate).reversed()
                        .thenComparing(Reservation::getHeureDebut)
                        .thenComparing(Reservation::getTerrainId))
                .toList();
    }

    public Reservation trouver(int reservationId) {
        return reservations.trouverParId(reservationId)
                .orElseThrow(() -> new RegleMetierException("UC10", "Réservation introuvable"));
    }

    // ------------------------------------------------------------------ outils

    private Reservation construire(Utilisateur client, DemandeReservation demande, Integer recurrenceId,
                                   boolean premiereOccurrence) {
        Reservation.Builder builder = preparer(client, demande);
        if (recurrenceId != null) {
            builder.recurrence(recurrenceId, premiereOccurrence);
        }
        return builder.build();
    }

    /** Builder rempli avec la saisie du client et le prix calculé (Strategy + Decorator). */
    private Reservation.Builder preparer(Utilisateur client, DemandeReservation demande) {
        Terrain terrain = terrain(demande.terrainId());
        Prestation prestation = calculateurPrix.calculer(terrain, demande.date(), demande.heureDebut(),
                demande.duree(), demande.nbRaquettes(), demande.arbitre(), client.politiqueTarifaire(demande.date()));
        return Reservation.builder(horloge)
                .client(client)
                .terrain(terrain)
                .creneau(demande.date(), demande.heureDebut(), demande.duree())
                .joueurs(demande.nbJoueurs())
                .raquettes(demande.nbRaquettes())
                .avecArbitre(demande.arbitre())
                .prix(prestation.prix());
    }

    /**
     * RG03 : pas deux réservations actives qui se chevauchent sur le même terrain. Une réservation modifiée
     * ne se gêne pas elle-même : son ancien créneau est ignoré.
     */
    private void verifierLibre(Reservation reservation) {
        if (!estLibre(reservation.getTerrainId(), reservation.debut(), reservation.fin(), reservation.getId())) {
            throw new RegleMetierException("RG03", "Ce terrain est déjà réservé sur ce créneau : choisissez un autre "
                    + "horaire ou inscrivez-vous en liste d'attente");
        }
    }

    private boolean estLibre(int terrainId, LocalDateTime debut, LocalDateTime fin) {
        return estLibre(terrainId, debut, fin, null);
    }

    private boolean estLibre(int terrainId, LocalDateTime debut, LocalDateTime fin, Integer reservationIgnoree) {
        return reservations.trouverParTerrainEtDate(terrainId, debut.toLocalDate()).stream()
                .filter(Reservation::estActive)
                .filter(r -> !Objects.equals(r.getId(), reservationIgnoree))
                .noneMatch(r -> r.chevauche(debut, fin));
    }

    private static LocalTime arrondirALaDemiHeure(LocalTime heure) {
        LocalTime arrondie = heure.withSecond(0).withNano(0);
        if (!arrondie.equals(heure)) {
            arrondie = arrondie.plusMinutes(1);
        }
        int minute = arrondie.getMinute();
        if (minute == 0 || minute == 30) {
            return arrondie;
        }
        return minute < 30 ? arrondie.withMinute(30) : arrondie.plusHours(1).withMinute(0);
    }

    private Terrain terrain(int terrainId) {
        return terrains.trouverParId(terrainId)
                .orElseThrow(() -> new RegleMetierException("UC04", "Terrain introuvable"));
    }

    /** Relit le compte : l'objet de session peut être périmé (suspension, abonnement modifiés entre-temps). */
    private Utilisateur aJour(Utilisateur utilisateur) {
        return utilisateurs.trouverParId(utilisateur.getId())
                .orElseThrow(() -> new RegleMetierException("UC02", "Compte introuvable"));
    }

    private Utilisateur client(Reservation reservation) {
        return utilisateurs.trouverParId(reservation.getClientId())
                .orElseThrow(() -> new IllegalStateException("Client introuvable : " + reservation.getClientId()));
    }

    private LocalDateTime maintenant() {
        return LocalDateTime.now(horloge);
    }

    private void publier(TypeEvenement type, Reservation reservation, Utilisateur client, String detail) {
        publicateur.publier(new EvenementReservation(type, reservation, client, detail, maintenant()));
    }
}
