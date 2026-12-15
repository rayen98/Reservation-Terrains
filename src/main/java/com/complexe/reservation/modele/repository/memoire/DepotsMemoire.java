package com.complexe.reservation.modele.repository.memoire;

import com.complexe.reservation.modele.InscriptionAttente;
import com.complexe.reservation.modele.Notification;
import com.complexe.reservation.modele.Paiement;
import com.complexe.reservation.modele.Recurrence;
import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutReservation;
import com.complexe.reservation.modele.TarifSaisonnier;
import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.repository.ListeAttenteRepository;
import com.complexe.reservation.modele.repository.NotificationRepository;
import com.complexe.reservation.modele.repository.PaiementRepository;
import com.complexe.reservation.modele.repository.RecurrenceRepository;
import com.complexe.reservation.modele.repository.ReservationRepository;
import com.complexe.reservation.modele.repository.TarifSaisonnierRepository;
import com.complexe.reservation.modele.repository.TerrainRepository;
import com.complexe.reservation.modele.repository.UtilisateurRepository;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Implémentations en mémoire de tous les repositories. */
public final class DepotsMemoire {

    private DepotsMemoire() {
    }

    public static class Utilisateurs extends DepotMemoire<Utilisateur> implements UtilisateurRepository {
        @Override
        protected Integer idDe(Utilisateur e) {
            return e.getId();
        }

        @Override
        protected void attribuerId(Utilisateur e, int id) {
            e.setId(id);
        }

        @Override
        public Optional<Utilisateur> trouverParEmail(String email) {
            return filtrer(u -> u.getEmail().equalsIgnoreCase(email)).stream().findFirst();
        }
    }

    public static class Terrains extends DepotMemoire<Terrain> implements TerrainRepository {
        @Override
        protected Integer idDe(Terrain e) {
            return e.getId();
        }

        @Override
        protected void attribuerId(Terrain e, int id) {
            e.setId(id);
        }
    }

    public static class Reservations extends DepotMemoire<Reservation> implements ReservationRepository {
        @Override
        protected Integer idDe(Reservation e) {
            return e.getId();
        }

        @Override
        protected void attribuerId(Reservation e, int id) {
            e.setId(id);
        }

        @Override
        public List<Reservation> trouverParClient(int clientId) {
            return filtrer(r -> r.getClientId() == clientId);
        }

        @Override
        public List<Reservation> trouverParStatut(StatutReservation statut) {
            return filtrer(r -> r.getStatut() == statut);
        }

        @Override
        public List<Reservation> trouverParTerrainEtDate(int terrainId, LocalDate date) {
            return filtrer(r -> r.getTerrainId() == terrainId && r.getDate().equals(date));
        }

        @Override
        public List<Reservation> trouverEntre(LocalDate debut, LocalDate fin) {
            return filtrer(r -> !r.getDate().isBefore(debut) && !r.getDate().isAfter(fin));
        }
    }

    public static class Paiements extends DepotMemoire<Paiement> implements PaiementRepository {
        @Override
        protected Integer idDe(Paiement e) {
            return e.getId();
        }

        @Override
        protected void attribuerId(Paiement e, int id) {
            e.setId(id);
        }

        @Override
        public List<Paiement> trouverParReservation(int reservationId) {
            return filtrer(p -> p.getReservationId() == reservationId);
        }
    }

    public static class ListeAttente extends DepotMemoire<InscriptionAttente> implements ListeAttenteRepository {
        private static final Comparator<InscriptionAttente> ORDRE_ARRIVEE =
                Comparator.comparing(InscriptionAttente::getDateInscription).thenComparing(InscriptionAttente::getId);

        @Override
        protected Integer idDe(InscriptionAttente e) {
            return e.getId();
        }

        @Override
        protected void attribuerId(InscriptionAttente e, int id) {
            e.setId(id);
        }

        @Override
        public List<InscriptionAttente> trouverActivesParJour(TypeTerrain type, LocalDate date) {
            return filtrer(i -> i.estActive() && i.getTypeTerrain() == type && i.getDateCreneau().equals(date))
                    .stream().sorted(ORDRE_ARRIVEE).toList();
        }

        @Override
        public List<InscriptionAttente> trouverActives() {
            return filtrer(InscriptionAttente::estActive).stream().sorted(ORDRE_ARRIVEE).toList();
        }

        @Override
        public List<InscriptionAttente> trouverParClient(int clientId) {
            return filtrer(i -> i.getClientId() == clientId);
        }
    }

    public static class TarifsSaisonniers extends DepotMemoire<TarifSaisonnier> implements TarifSaisonnierRepository {
        @Override
        protected Integer idDe(TarifSaisonnier e) {
            return e.getId();
        }

        @Override
        protected void attribuerId(TarifSaisonnier e, int id) {
            e.setId(id);
        }
    }

    public static class Recurrences extends DepotMemoire<Recurrence> implements RecurrenceRepository {
        @Override
        protected Integer idDe(Recurrence e) {
            return e.getId();
        }

        @Override
        protected void attribuerId(Recurrence e, int id) {
            e.setId(id);
        }
    }

    public static class Notifications extends DepotMemoire<Notification> implements NotificationRepository {
        private static final Comparator<Notification> PLUS_RECENTES =
                Comparator.comparing(Notification::getDateEnvoi).thenComparing(Notification::getId).reversed();

        @Override
        protected Integer idDe(Notification e) {
            return e.getId();
        }

        @Override
        protected void attribuerId(Notification e, int id) {
            e.setId(id);
        }

        @Override
        public List<Notification> trouverParDestinataire(int utilisateurId) {
            return filtrer(n -> n.getDestinataireId() != null && n.getDestinataireId() == utilisateurId)
                    .stream().sorted(PLUS_RECENTES).toList();
        }

        @Override
        public List<Notification> trouverPourGerants() {
            return filtrer(Notification::estPourGerants).stream().sorted(PLUS_RECENTES).toList();
        }
    }
}
