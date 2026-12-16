package com.complexe.reservation.modele.repository.jdbc;

import com.complexe.reservation.modele.Reservation;
import com.complexe.reservation.modele.StatutReservation;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.repository.ReservationRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public class ReservationJdbcRepository extends JdbcBase<Reservation> implements ReservationRepository {

    private static final String SELECT = "SELECT r.*, t.type AS type_terrain FROM reservation r "
            + "JOIN terrain t ON t.id = r.terrain_id ";
    private static final String TRI = " ORDER BY r.date_reservation, r.heure_debut";

    public ReservationJdbcRepository(ConnexionBD bd) {
        super(bd);
    }

    @Override
    public Reservation sauvegarder(Reservation r) {
        if (r.getId() == null) {
            r.setId(inserer("INSERT INTO reservation (client_id, terrain_id, recurrence_id, date_reservation, "
                    + "heure_debut, duree, nb_joueurs, nb_raquettes, avec_raquettes, avec_arbitre, etat, prix_total, "
                    + "date_creation) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)", ps -> {
                ps.setInt(1, r.getClientId());
                ps.setInt(2, r.getTerrainId());
                entierOuNull(ps, 3, r.getRecurrenceId());
                ps.setObject(4, r.getDate());
                ps.setObject(5, r.getHeureDebut());
                ps.setInt(6, r.getDuree());
                ps.setInt(7, r.getNbJoueurs());
                ps.setInt(8, r.getNbRaquettes());
                ps.setBoolean(9, r.isAvecRaquettes());
                ps.setBoolean(10, r.isAvecArbitre());
                ps.setString(11, r.getStatut().name());
                ps.setBigDecimal(12, r.getPrixTotal());
                ps.setObject(13, r.getDateCreation());
            }));
        } else {
            // Changement d'état (pattern State) ou modification par le client (RG15).
            executer("UPDATE reservation SET terrain_id = ?, date_reservation = ?, heure_debut = ?, duree = ?, "
                    + "nb_joueurs = ?, nb_raquettes = ?, avec_raquettes = ?, avec_arbitre = ?, etat = ?, prix_total = ? "
                    + "WHERE id = ?",
                    ps -> {
                        ps.setInt(1, r.getTerrainId());
                        ps.setObject(2, r.getDate());
                        ps.setObject(3, r.getHeureDebut());
                        ps.setInt(4, r.getDuree());
                        ps.setInt(5, r.getNbJoueurs());
                        ps.setInt(6, r.getNbRaquettes());
                        ps.setBoolean(7, r.isAvecRaquettes());
                        ps.setBoolean(8, r.isAvecArbitre());
                        ps.setString(9, r.getStatut().name());
                        ps.setBigDecimal(10, r.getPrixTotal());
                        ps.setInt(11, r.getId());
                    });
        }
        return r;
    }

    @Override
    protected Reservation lire(ResultSet rs) throws SQLException {
        return Reservation.reconstituer(rs.getInt("id"), rs.getInt("client_id"), rs.getInt("terrain_id"),
                TypeTerrain.valueOf(rs.getString("type_terrain")),
                rs.getObject("date_reservation", LocalDate.class), rs.getObject("heure_debut", LocalTime.class),
                rs.getInt("duree"), rs.getInt("nb_joueurs"), rs.getInt("nb_raquettes"),
                rs.getBoolean("avec_arbitre"), StatutReservation.valueOf(rs.getString("etat")),
                rs.getBigDecimal("prix_total"), rs.getObject("date_creation", LocalDateTime.class),
                entierOuNull(rs, "recurrence_id"));
    }

    @Override
    public Optional<Reservation> trouverParId(int id) {
        return unique(SELECT + "WHERE r.id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public List<Reservation> trouverTous() {
        return lister(SELECT + TRI, AUCUN);
    }

    @Override
    public List<Reservation> trouverParClient(int clientId) {
        return lister(SELECT + "WHERE r.client_id = ?" + TRI, ps -> ps.setInt(1, clientId));
    }

    @Override
    public List<Reservation> trouverParStatut(StatutReservation statut) {
        return lister(SELECT + "WHERE r.etat = ?" + TRI, ps -> ps.setString(1, statut.name()));
    }

    @Override
    public List<Reservation> trouverParTerrainEtDate(int terrainId, LocalDate date) {
        return lister(SELECT + "WHERE r.terrain_id = ? AND r.date_reservation = ?" + TRI, ps -> {
            ps.setInt(1, terrainId);
            ps.setObject(2, date);
        });
    }

    @Override
    public List<Reservation> trouverEntre(LocalDate debut, LocalDate fin) {
        return lister(SELECT + "WHERE r.date_reservation BETWEEN ? AND ?" + TRI, ps -> {
            ps.setObject(1, debut);
            ps.setObject(2, fin);
        });
    }
}
