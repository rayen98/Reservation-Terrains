package com.complexe.reservation.modele.repository.jdbc;

import com.complexe.reservation.modele.Paiement;
import com.complexe.reservation.modele.TypePaiement;
import com.complexe.reservation.modele.repository.PaiementRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class PaiementJdbcRepository extends JdbcBase<Paiement> implements PaiementRepository {

    public PaiementJdbcRepository(ConnexionBD bd) {
        super(bd);
    }

    @Override
    public Paiement sauvegarder(Paiement p) {
        if (p.getId() == null) {
            p.setId(inserer("INSERT INTO paiement (reservation_id, montant, date_paiement, type, remis) "
                    + "VALUES (?,?,?,?,?)", ps -> {
                ps.setInt(1, p.getReservationId());
                ps.setBigDecimal(2, p.getMontant());
                ps.setObject(3, p.getDatePaiement());
                ps.setString(4, p.getType().name());
                ps.setBoolean(5, p.isRemis());
            }));
        } else {
            executer("UPDATE paiement SET remis = ? WHERE id = ?", ps -> {
                ps.setBoolean(1, p.isRemis());
                ps.setInt(2, p.getId());
            });
        }
        return p;
    }

    @Override
    protected Paiement lire(ResultSet rs) throws SQLException {
        return new Paiement(rs.getInt("id"), rs.getInt("reservation_id"), rs.getBigDecimal("montant"),
                rs.getObject("date_paiement", LocalDateTime.class), TypePaiement.valueOf(rs.getString("type")),
                rs.getBoolean("remis"));
    }

    @Override
    public Optional<Paiement> trouverParId(int id) {
        return unique("SELECT * FROM paiement WHERE id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public List<Paiement> trouverTous() {
        return lister("SELECT * FROM paiement ORDER BY date_paiement", AUCUN);
    }

    @Override
    public List<Paiement> trouverParReservation(int reservationId) {
        return lister("SELECT * FROM paiement WHERE reservation_id = ? ORDER BY date_paiement",
                ps -> ps.setInt(1, reservationId));
    }

    @Override
    public List<Paiement> trouverRemboursementsARemettre() {
        return lister("SELECT * FROM paiement WHERE type = 'REMBOURSEMENT' AND remis = FALSE ORDER BY date_paiement",
                AUCUN);
    }
}
