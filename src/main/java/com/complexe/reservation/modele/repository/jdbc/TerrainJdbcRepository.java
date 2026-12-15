package com.complexe.reservation.modele.repository.jdbc;

import com.complexe.reservation.modele.Terrain;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.repository.TerrainRepository;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public class TerrainJdbcRepository extends JdbcBase<Terrain> implements TerrainRepository {

    public TerrainJdbcRepository(ConnexionBD bd) {
        super(bd);
    }

    @Override
    public Terrain sauvegarder(Terrain t) {
        if (t.getId() == null) {
            t.setId(inserer("INSERT INTO terrain (nom, type, capacite_max, heure_ouverture, heure_fermeture, "
                    + "prix_base, prix_option, actif) VALUES (?,?,?,?,?,?,?,?)", ps -> remplir(ps, t)));
        } else {
            executer("UPDATE terrain SET nom=?, type=?, capacite_max=?, heure_ouverture=?, heure_fermeture=?, "
                    + "prix_base=?, prix_option=?, actif=? WHERE id=?", ps -> {
                remplir(ps, t);
                ps.setInt(9, t.getId());
            });
        }
        return t;
    }

    private static void remplir(PreparedStatement ps, Terrain t) throws SQLException {
        ps.setString(1, t.getNom());
        ps.setString(2, t.getType().name());
        ps.setInt(3, t.getCapaciteMax());
        ps.setObject(4, t.getHeureOuverture());
        ps.setObject(5, t.getHeureFermeture());
        ps.setBigDecimal(6, t.getPrixBase());
        ps.setBigDecimal(7, t.getPrixOption());
        ps.setBoolean(8, t.isActif());
    }

    @Override
    protected Terrain lire(ResultSet rs) throws SQLException {
        return new Terrain(rs.getInt("id"), rs.getString("nom"), TypeTerrain.valueOf(rs.getString("type")),
                rs.getObject("heure_ouverture", LocalTime.class), rs.getObject("heure_fermeture", LocalTime.class),
                rs.getBigDecimal("prix_base"), rs.getBigDecimal("prix_option"), rs.getBoolean("actif"));
    }

    @Override
    public Optional<Terrain> trouverParId(int id) {
        return unique("SELECT * FROM terrain WHERE id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public List<Terrain> trouverTous() {
        return lister("SELECT * FROM terrain ORDER BY type, nom", AUCUN);
    }

    @Override
    public List<Terrain> trouverParType(TypeTerrain type) {
        return lister("SELECT * FROM terrain WHERE type = ? ORDER BY nom", ps -> ps.setString(1, type.name()));
    }
}
