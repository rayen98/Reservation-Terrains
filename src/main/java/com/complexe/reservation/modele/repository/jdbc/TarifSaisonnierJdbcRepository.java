package com.complexe.reservation.modele.repository.jdbc;

import com.complexe.reservation.modele.TarifSaisonnier;
import com.complexe.reservation.modele.repository.TarifSaisonnierRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class TarifSaisonnierJdbcRepository extends JdbcBase<TarifSaisonnier> implements TarifSaisonnierRepository {

    public TarifSaisonnierJdbcRepository(ConnexionBD bd) {
        super(bd);
    }

    @Override
    public TarifSaisonnier sauvegarder(TarifSaisonnier t) {
        if (t.getId() == null) {
            t.setId(inserer("INSERT INTO tarif_saisonnier (nom, date_debut, date_fin, pourcentage) VALUES (?,?,?,?)",
                    ps -> {
                        ps.setString(1, t.getNom());
                        ps.setObject(2, t.getDateDebut());
                        ps.setObject(3, t.getDateFin());
                        ps.setBigDecimal(4, t.getPourcentage());
                    }));
        } else {
            executer("UPDATE tarif_saisonnier SET nom=?, date_debut=?, date_fin=?, pourcentage=? WHERE id=?", ps -> {
                ps.setString(1, t.getNom());
                ps.setObject(2, t.getDateDebut());
                ps.setObject(3, t.getDateFin());
                ps.setBigDecimal(4, t.getPourcentage());
                ps.setInt(5, t.getId());
            });
        }
        return t;
    }

    @Override
    protected TarifSaisonnier lire(ResultSet rs) throws SQLException {
        return new TarifSaisonnier(rs.getInt("id"), rs.getString("nom"), rs.getObject("date_debut", LocalDate.class),
                rs.getObject("date_fin", LocalDate.class), rs.getBigDecimal("pourcentage"));
    }

    @Override
    public Optional<TarifSaisonnier> trouverParId(int id) {
        return unique("SELECT * FROM tarif_saisonnier WHERE id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public List<TarifSaisonnier> trouverTous() {
        return lister("SELECT * FROM tarif_saisonnier ORDER BY date_debut", AUCUN);
    }

    @Override
    public Optional<TarifSaisonnier> trouverActif(LocalDate date) {
        return unique("SELECT * FROM tarif_saisonnier WHERE ? BETWEEN date_debut AND date_fin",
                ps -> ps.setObject(1, date));
    }

    @Override
    public void supprimer(int id) {
        executer("DELETE FROM tarif_saisonnier WHERE id = ?", ps -> ps.setInt(1, id));
    }
}
