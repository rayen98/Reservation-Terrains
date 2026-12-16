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
import com.complexe.reservation.modele.tarif.PolitiqueTarifaire;
import com.complexe.reservation.modele.tarif.TarifAbonne;
import com.complexe.reservation.modele.tarif.option.Prestation;
import com.complexe.reservation.modele.util.Format;
import java.math.BigDecimal;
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
 * UC09 annuler, UC10 consulter, UC11 abonnement, UC12 fin automatique du match, UC13 absence, UC18 récurrence,
 * RG15 modifier.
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
        if (abonnementDe(reservation).isPresent()) {
            throw new RegleMetierException("UC11", "Les matchs d'un abonnement ne peuvent pas être modifiés : "
                    + "le créneau est le même chaque semaine");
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

    // ------------------------------------------------------------------ UC11 Abonnement

    /**
     * UC11 : aperçu avant confirmation. Les 4 matchs de l'abonnement (même terrain, même jour, même heure,
     * 4 semaines de suite) au tarif abonné, avec toutes les règles vérifiées, mais rien n'est enregistré.
     */
    public List<Reservation> devisAbonnement(Utilisateur connecte, DemandeReservation premierMatch) {
        Autorisation.exigerConnecte(connecte);
        return matchsAbonnement(aJour(connecte), premierMatch, null);
    }

    /**
     * UC11 : un abonnement garantit un match par semaine pendant un mois (4 semaines). Les 4 matchs sont réservés
     * d'un coup, en attente de paiement : le client paie le mois entier au comptoir et l'abonnement devient actif
     * à l'encaissement. Pour renouveler, le client choisit un nouveau créneau après la fin de son abonnement.
     *
     * @return les 4 matchs, dans l'ordre
     */
    public List<Reservation> souscrireAbonnement(Utilisateur connecte, DemandeReservation premierMatch) {
        Autorisation.exigerConnecte(connecte);
        Utilisateur client = aJour(connecte);
        matchsAbonnement(client, premierMatch, null); // tout est vérifié avant d'enregistrer quoi que ce soit
        Recurrence abonnement = recurrences.sauvegarder(Recurrence.abonnement(client.getId(), premierMatch.terrainId(),
                premierMatch.date(), premierMatch.heureDebut(), premierMatch.duree()));
        List<Reservation> matchs = matchsAbonnement(client, premierMatch, abonnement.getId());
        matchs.forEach(reservations::sauvegarder);
        publier(TypeEvenement.ABONNEMENT_RESERVE, matchs.getFirst(), client, resumeAbonnement(matchs));
        return matchs;
    }

    /** UC11 : résumé d'un abonnement (ses matchs dans l'ordre), montré au client avant et après la souscription. */
    public static String resumeAbonnement(List<Reservation> matchs) {
        Reservation premier = matchs.getFirst();
        BigDecimal total = matchs.stream().map(Reservation::getPrixTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return matchs.size() + " matchs de " + premier.getTypeTerrain().getLibelle().toLowerCase() + ", chaque "
                + Recurrence.jourEnFrancais(premier.getDate().getDayOfWeek()).toLowerCase() + " à "
                + Format.heure(premier.getHeureDebut()) + " : "
                + matchs.stream().map(r -> Format.date(r.getDate())).collect(Collectors.joining(", ")) + ".\n"
                + "Total au tarif abonné (-20 %) : " + Format.montant(total) + ", à régler en une fois, en espèces, "
                + "au comptoir, avant le premier match. L'abonnement est actif dès le paiement.";
    }

    /** Mon compte : matchs d'abonnement réservés mais pas encore payés (vide si rien n'est à payer). */
    public List<Reservation> abonnementAPayer(Utilisateur connecte) {
        Autorisation.exigerConnecte(connecte);
        LocalDateTime maintenant = maintenant();
        return reservationsDuClient(connecte).stream()
                .filter(r -> r.getStatut() == StatutReservation.EN_ATTENTE_PAIEMENT && r.debut().isAfter(maintenant))
                .filter(r -> abonnementDe(r).isPresent())
                .toList();
    }

    /**
     * Les matchs d'un abonnement, construits mais pas enregistrés. Le premier respecte toutes les règles d'une
     * réservation (dont les 14 jours) ; tous sont au tarif abonné. Tout ou rien : si une seule semaine est
     * prise, l'abonnement est refusé et le client choisit un autre créneau.
     */
    private List<Reservation> matchsAbonnement(Utilisateur client, DemandeReservation premierMatch,
                                               Integer abonnementId) {
        if (client.estGerant()) {
            throw new RegleMetierException("UC11", "Seul un client peut s'abonner");
        }
        verifierUnSeulAbonnement(client, premierMatch.date());
        Recurrence mois = Recurrence.abonnement(client.getId(), premierMatch.terrainId(), premierMatch.date(),
                premierMatch.heureDebut(), premierMatch.duree());
        List<Reservation> matchs = new ArrayList<>();
        for (LocalDate date : mois.dates()) {
            matchs.add(preparer(client, premierMatch.pourDate(date), new TarifAbonne())
                    .recurrence(abonnementId, date.equals(premierMatch.date()))
                    .build());
        }
        List<String> prises = matchs.stream()
                .filter(m -> !estLibre(m.getTerrainId(), m.debut(), m.fin()))
                .map(m -> Format.date(m.getDate()))
                .toList();
        if (!prises.isEmpty()) {
            throw new RegleMetierException("UC11", "Abonnement impossible : ce terrain est déjà réservé à cette heure "
                    + "le " + String.join(", ", prises) + ". Choisissez un créneau libre les 4 semaines.");
        }
        return matchs;
    }

    /**
     * UC11 : un seul abonnement à la fois. Le renouvellement commence après la fin du mois en cours ; un
     * abonnement dont tous les matchs ont été annulés ne compte plus.
     */
    private void verifierUnSeulAbonnement(Utilisateur client, LocalDate premierMatch) {
        recurrences.trouverParClient(client.getId()).stream()
                .filter(Recurrence::isAbonnement)
                .filter(a -> !premierMatch.isAfter(a.finAbonnement()))
                .filter(a -> matchsDe(a).stream().anyMatch(r -> r.getStatut() != StatutReservation.ANNULEE))
                .findFirst()
                .ifPresent(a -> {
                    throw new RegleMetierException("UC11", "Vous avez déjà un abonnement jusqu'au "
                            + Format.date(a.finAbonnement()) + " : pour le renouveler, choisissez un premier match "
                            + "à partir du " + Format.date(a.finAbonnement().plusDays(1)));
                });
    }

    private Optional<Recurrence> abonnementDe(Reservation reservation) {
        return Optional.ofNullable(reservation.getRecurrenceId())
                .flatMap(recurrences::trouverParId)
                .filter(Recurrence::isAbonnement);
    }

    private List<Reservation> matchsDe(Recurrence recurrence) {
        return reservations.trouverParClient(recurrence.getClientId()).stream()
                .filter(r -> recurrence.getId().equals(r.getRecurrenceId()))
                .sorted(Comparator.comparing(Reservation::debut))
                .toList();
    }

    // ------------------------------------------------------------------ UC08 Encaisser

    /**
     * UC08 : ce que le gérant encaisse en choisissant cette réservation. D'habitude elle seule ; pour un match
     * d'abonnement pas encore payé, tous les matchs du mois encore à payer (UC11 : le mois se paie en une fois).
     */
    public List<Reservation> aEncaisser(Utilisateur gerant, int reservationId) {
        Autorisation.exigerGerant(gerant);
        Reservation reservation = trouver(reservationId);
        if (reservation.getStatut() != StatutReservation.EN_ATTENTE_PAIEMENT) {
            return List.of(reservation); // l'état refusera le paiement avec le bon message
        }
        return abonnementDe(reservation)
                .map(a -> matchsDe(a).stream()
                        .filter(r -> r.getStatut() == StatutReservation.EN_ATTENTE_PAIEMENT)
                        .toList())
                .orElse(List.of(reservation));
    }

    /**
     * UC08 / RG07 : le gérant encaisse en espèces avant le match ; la réservation passe à Payee. Pour un
     * abonnement, tout le mois est encaissé et l'abonnement devient actif : -20 % sur toutes les réservations
     * du client jusqu'à sa fin.
     *
     * @return un paiement par réservation encaissée
     */
    public List<Paiement> encaisser(Utilisateur gerant, int reservationId) {
        List<Reservation> lot = aEncaisser(gerant, reservationId);
        LocalDateTime maintenant = maintenant();
        for (Reservation reservation : lot) {
            reservation.payer(maintenant); // dans l'ordre des dates : si le premier match a commencé, rien n'est payé
        }
        List<Paiement> recus = new ArrayList<>();
        for (Reservation reservation : lot) {
            reservations.sauvegarder(reservation);
            recus.add(paiements.sauvegarder(new Paiement(null, reservation.getId(), reservation.getPrixTotal(),
                    maintenant, TypePaiement.PAIEMENT, true)));
        }

        Reservation premiere = lot.getFirst();
        Utilisateur client = client(premiere);
        Optional<Recurrence> abonnement = abonnementDe(premiere);
        if (abonnement.isPresent()) {
            LocalDate fin = abonnement.get().finAbonnement();
            client.souscrireAbonnement(client.abonnementActif(fin) ? client.getDateFinAbonnement() : fin);
            utilisateurs.sauvegarder(client);
            BigDecimal total = recus.stream().map(Paiement::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);
            publier(TypeEvenement.ABONNEMENT_PAYE, premiere, client, "Montant reçu : " + Format.montant(total)
                    + ". Vous avez -20 % sur toutes vos réservations jusqu'au " + Format.date(fin) + ".");
        } else {
            publier(TypeEvenement.PAIEMENT_ENCAISSE, premiere, client, null);
        }
        return recus;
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
        if (!acteur.estGerant() && abonnementDe(reservation).isPresent()) {
            throw new RegleMetierException("UC11", "Les matchs d'un abonnement ne peuvent pas être annulés");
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
        return preparer(client, demande, client.politiqueTarifaire(demande.date()));
    }

    private Reservation.Builder preparer(Utilisateur client, DemandeReservation demande, PolitiqueTarifaire tarif) {
        Terrain terrain = terrain(demande.terrainId());
        Prestation prestation = calculateurPrix.calculer(terrain, demande.date(), demande.heureDebut(),
                demande.duree(), demande.nbRaquettes(), demande.arbitre(), tarif);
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
