package com.complexe.reservation.modele.repository.jdbc;

import com.complexe.reservation.modele.Recurrence;
import com.complexe.reservation.modele.repository.RecurrenceRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public class RecurrenceJdbcRepository extends JdbcBase<Recurrence> implements RecurrenceRepository {

    public RecurrenceJdbcRepository(ConnexionBD bd) {
        super(bd);
    }

    @Override
    public Recurrence sauvegarder(Recurrence r) {
        if (r.getId() != null) {
            return r; // une récurrence n'est pas modifiée après création
        }
        r.setId(inserer("INSERT INTO recurrence (client_id, terrain_id, jour_semaine, heure_debut, duree, date_debut, "
                + "date_fin, abonnement) VALUES (?,?,?,?,?,?,?,?)", ps -> {
            ps.setInt(1, r.getClientId());
            ps.setInt(2, r.getTerrainId());
            ps.setString(3, Recurrence.jourEnFrancais(r.getJourSemaine()));
            ps.setObject(4, r.getHeureDebut());
            ps.setInt(5, r.getDuree());
            ps.setObject(6, r.getDateDebut());
            ps.setObject(7, r.getDateFin());
            ps.setBoolean(8, r.isAbonnement());
        }));
        return r;
    }

    @Override
    protected Recurrence lire(ResultSet rs) throws SQLException {
        return new Recurrence(rs.getInt("id"), rs.getInt("client_id"), rs.getInt("terrain_id"),
                Recurrence.jourDepuisFrancais(rs.getString("jour_semaine")), rs.getObject("heure_debut", LocalTime.class),
                rs.getInt("duree"), rs.getObject("date_debut", LocalDate.class), rs.getObject("date_fin", LocalDate.class),
                rs.getBoolean("abonnement"));
    }

    @Override
    public Optional<Recurrence> trouverParId(int id) {
        return unique("SELECT * FROM recurrence WHERE id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public List<Recurrence> trouverTous() {
        return lister("SELECT * FROM recurrence ORDER BY date_debut", AUCUN);
    }

    @Override
    public List<Recurrence> trouverParClient(int clientId) {
        return lister("SELECT * FROM recurrence WHERE client_id = ? ORDER BY date_debut", ps -> ps.setInt(1, clientId));
    }
}
