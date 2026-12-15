package com.complexe.reservation.modele.service;

import com.complexe.reservation.modele.evenement.EvenementReservation;
import com.complexe.reservation.modele.evenement.PublicateurEvenements;
import com.complexe.reservation.modele.evenement.TypeEvenement;
import com.complexe.reservation.modele.exception.RegleMetierException;
import com.complexe.reservation.modele.InscriptionAttente;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutAttente;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.repository.ListeAttenteRepository;
import com.complexe.reservation.modele.repository.UtilisateurRepository;
import com.complexe.reservation.modele.util.Format;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * UC07 S'inscrire en liste d'attente, RG10 premier inscrit premier prévenu, 30 minutes pour réserver.
 * Une inscription porte sur un type de terrain et un créneau précis (date, heure de début, durée).
 */
public class ListeAttenteService {

    private final ListeAttenteRepository listeAttente;
    private final ReservationService reservationService;
    private final UtilisateurRepository utilisateurs;
    private final PublicateurEvenements publicateur;
    private final Clock horloge;

    public ListeAttenteService(ListeAttenteRepository listeAttente, ReservationService reservationService,
                               UtilisateurRepository utilisateurs, PublicateurEvenements publicateur, Clock horloge) {
        this.listeAttente = listeAttente;
        this.reservationService = reservationService;
        this.utilisateurs = utilisateurs;
        this.publicateur = publicateur;
        this.horloge = horloge;
    }

    /** UC07 : inscription en dernière position, seulement si tous les terrains du type sont pris. */
    public InscriptionAttente inscrire(Utilisateur client, TypeTerrain type, LocalDate date, LocalTime heure,
                                       int duree) {
        Autorisation.exigerConnecte(client);
        if (type == null || date == null || heure == null) {
            throw new RegleMetierException("UC07", "Choisissez un type de terrain, une date et une heure");
        }
        boolean suspendu = utilisateurs.trouverParId(client.getId()).map(Utilisateur::isSuspendu)
                .orElse(client.isSuspendu());
        if (suspendu) {
            throw new RegleMetierException("RG09", "Votre compte est suspendu : adressez-vous au gérant");
        }
        if (!LocalDateTime.of(date, heure).isAfter(maintenant())) {
            throw new RegleMetierException("RG06", "Le créneau doit être dans le futur");
        }
        if (!reservationService.creneauOuvert(type, heure, duree)) {
            throw new RegleMetierException("RG02", "Aucun terrain de ce type n'est ouvert sur ce créneau");
        }
        if (!reservationService.terrainsDisponibles(type, date, heure, duree).isEmpty()) {
            throw new RegleMetierException("UC07", "Un terrain est encore libre sur ce créneau : réservez-le directement");
        }
        boolean dejaInscrit = inscriptionsDuCreneau(type, date, heure, duree).stream()
                .anyMatch(i -> i.getClientId() == client.getId());
        if (dejaInscrit) {
            throw new RegleMetierException("UC07", "Vous êtes déjà inscrit en liste d'attente sur ce créneau");
        }
        return listeAttente.sauvegarder(new InscriptionAttente(null, client.getId(), type, date, heure, duree,
                maintenant(), null, StatutAttente.EN_ATTENTE));
    }

    /** UC07 étape 3 : position dans la file (1 = premier). */
    public int position(InscriptionAttente inscription) {
        List<InscriptionAttente> file = inscriptionsDuCreneau(inscription.getTypeTerrain(),
                inscription.getDateCreneau(), inscription.getHeureDebut(), inscription.getDuree());
        for (int i = 0; i < file.size(); i++) {
            if (file.get(i).getId().equals(inscription.getId())) {
                return i + 1;
            }
        }
        return 0;
    }

    public List<InscriptionAttente> inscriptionsDuClient(Utilisateur client) {
        Autorisation.exigerConnecte(client);
        return listeAttente.trouverParClient(client.getId());
    }

    /** UC09 étape 6 : une réservation annulée libère un créneau, le premier inscrit est prévenu. */
    public void creneauLibere(Reservation annulee) {
        if (annulee.debut().isAfter(maintenant())) {
            prevenirSiPlaceLibre(annulee.getTypeTerrain(), annulee.getDate());
        }
    }

    /** Le client a réservé : son inscription sur ce créneau n'a plus lieu d'être. */
    public void retirerApresReservation(Reservation reservation) {
        listeAttente.trouverActivesParJour(reservation.getTypeTerrain(), reservation.getDate()).stream()
                .filter(i -> i.getClientId() == reservation.getClientId())
                .filter(i -> i.getHeureDebut().equals(reservation.getHeureDebut()))
                .forEach(i -> listeAttente.supprimer(i.getId()));
    }

    /**
     * RG10 / UC07-A2, à appeler régulièrement (ex. chaque minute) :
     * expire les inscriptions des créneaux passés et celles dont le délai de 30 minutes est écoulé,
     * puis prévient le suivant si la place est toujours libre.
     */
    public void traiterExpirations() {
        LocalDateTime maintenant = maintenant();
        Set<Map.Entry<TypeTerrain, LocalDate>> jours = new LinkedHashSet<>();
        for (InscriptionAttente inscription : listeAttente.trouverActives()) {
            if (!inscription.debutCreneau().isAfter(maintenant) || inscription.delaiExpire(maintenant)) {
                inscription.expirer();
                listeAttente.sauvegarder(inscription);
            }
            jours.add(Map.entry(inscription.getTypeTerrain(), inscription.getDateCreneau()));
        }
        jours.forEach(jour -> prevenirSiPlaceLibre(jour.getKey(), jour.getValue()));
    }

    /**
     * Pour chaque créneau en attente ce jour-là : si un terrain est libre et que personne n'est déjà prévenu,
     * le premier inscrit est prévenu (RG10).
     */
    private void prevenirSiPlaceLibre(TypeTerrain type, LocalDate date) {
        LocalDateTime maintenant = maintenant();
        Map<String, List<InscriptionAttente>> parCreneau = listeAttente.trouverActivesParJour(type, date).stream()
                .filter(i -> i.debutCreneau().isAfter(maintenant))
                .collect(Collectors.groupingBy(i -> i.getHeureDebut() + "/" + i.getDuree(), LinkedHashMap::new,
                        Collectors.toList()));

        for (List<InscriptionAttente> file : parCreneau.values()) {
            boolean quelquUnPrevenu = file.stream().anyMatch(i -> i.getStatut() == StatutAttente.PREVENU);
            InscriptionAttente premiere = file.getFirst();
            boolean placeLibre = !reservationService.terrainsDisponibles(type, date, premiere.getHeureDebut(),
                    premiere.getDuree()).isEmpty();
            if (quelquUnPrevenu || !placeLibre) {
                continue;
            }
            file.stream().filter(i -> i.getStatut() == StatutAttente.EN_ATTENTE).findFirst().ifPresent(suivant -> {
                suivant.prevenir(maintenant);
                listeAttente.sauvegarder(suivant);
                utilisateurs.trouverParId(suivant.getClientId()).ifPresent(client ->
                        publicateur.publier(new EvenementReservation(TypeEvenement.PLACE_LIBEREE, null, client,
                                "Créneau : " + type.getLibelle() + " le " + Format.date(date) + " à "
                                        + Format.heure(suivant.getHeureDebut()) + " (" + suivant.getDuree() + " min).",
                                maintenant)));
            });
        }
    }

    private List<InscriptionAttente> inscriptionsDuCreneau(TypeTerrain type, LocalDate date, LocalTime heure,
                                                           int duree) {
        return listeAttente.trouverActivesParJour(type, date).stream()
                .filter(i -> i.concerne(type, date, heure) && i.getDuree() == duree)
                .toList();
    }

    private LocalDateTime maintenant() {
        return LocalDateTime.now(horloge);
    }
}
