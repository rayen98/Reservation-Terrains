package com.complexe.reservation.modele.repository.jdbc;

import com.complexe.reservation.modele.Notification;
import com.complexe.reservation.modele.repository.NotificationRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class NotificationJdbcRepository extends JdbcBase<Notification> implements NotificationRepository {

    private static final String TRI = " ORDER BY date_envoi DESC, id DESC";

    public NotificationJdbcRepository(ConnexionBD bd) {
        super(bd);
    }

    @Override
    public Notification sauvegarder(Notification n) {
        if (n.getId() != null) {
            return n; // un message du journal n'est jamais modifié
        }
        n.setId(inserer("INSERT INTO notification (utilisateur_id, message, date_envoi) VALUES (?,?,?)", ps -> {
            entierOuNull(ps, 1, n.getDestinataireId());
            ps.setString(2, n.getMessage());
            ps.setObject(3, n.getDateEnvoi());
        }));
        return n;
    }

    @Override
    protected Notification lire(ResultSet rs) throws SQLException {
        return new Notification(rs.getInt("id"), entierOuNull(rs, "utilisateur_id"), rs.getString("message"),
                rs.getObject("date_envoi", LocalDateTime.class));
    }

    @Override
    public Optional<Notification> trouverParId(int id) {
        return unique("SELECT * FROM notification WHERE id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public List<Notification> trouverTous() {
        return lister("SELECT * FROM notification" + TRI, AUCUN);
    }

    @Override
    public List<Notification> trouverParDestinataire(int utilisateurId) {
        return lister("SELECT * FROM notification WHERE utilisateur_id = ?" + TRI, ps -> ps.setInt(1, utilisateurId));
    }

    @Override
    public List<Notification> trouverPourGerants() {
        return lister("SELECT * FROM notification WHERE utilisateur_id IS NULL" + TRI, AUCUN);
    }
}
