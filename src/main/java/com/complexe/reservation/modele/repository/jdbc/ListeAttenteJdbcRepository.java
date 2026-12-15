package com.complexe.reservation.modele.repository.jdbc;

import com.complexe.reservation.modele.InscriptionAttente;
import com.complexe.reservation.modele.StatutAttente;
import com.complexe.reservation.modele.TypeTerrain;
import com.complexe.reservation.modele.repository.ListeAttenteRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public class ListeAttenteJdbcRepository extends JdbcBase<InscriptionAttente> implements ListeAttenteRepository {

    private static final String TRI = " ORDER BY date_inscription, id";

    public ListeAttenteJdbcRepository(ConnexionBD bd) {
        super(bd);
    }

    @Override
    public InscriptionAttente sauvegarder(InscriptionAttente i) {
        if (i.getId() == null) {
            i.setId(inserer("INSERT INTO liste_attente (client_id, type_terrain, date_creneau, heure_debut, duree, "
                    + "date_inscription, date_notification, statut) VALUES (?,?,?,?,?,?,?,?)", ps -> {
                ps.setInt(1, i.getClientId());
                ps.setString(2, i.getTypeTerrain().name());
                ps.setObject(3, i.getDateCreneau());
                ps.setObject(4, i.getHeureDebut());
                ps.setInt(5, i.getDuree());
                ps.setObject(6, i.getDateInscription());
                ps.setObject(7, i.getDateNotification());
                ps.setString(8, i.getStatut().name());
            }));
        } else {
            executer("UPDATE liste_attente SET date_notification = ?, statut = ? WHERE id = ?", ps -> {
                ps.setObject(1, i.getDateNotification());
                ps.setString(2, i.getStatut().name());
                ps.setInt(3, i.getId());
            });
        }
        return i;
    }

    @Override
    protected InscriptionAttente lire(ResultSet rs) throws SQLException {
        return new InscriptionAttente(rs.getInt("id"), rs.getInt("client_id"),
                TypeTerrain.valueOf(rs.getString("type_terrain")), rs.getObject("date_creneau", LocalDate.class),
                rs.getObject("heure_debut", LocalTime.class), rs.getInt("duree"),
                rs.getObject("date_inscription", LocalDateTime.class),
                rs.getObject("date_notification", LocalDateTime.class), StatutAttente.valueOf(rs.getString("statut")));
    }

    @Override
    public Optional<InscriptionAttente> trouverParId(int id) {
        return unique("SELECT * FROM liste_attente WHERE id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public List<InscriptionAttente> trouverTous() {
        return lister("SELECT * FROM liste_attente" + TRI, AUCUN);
    }

    @Override
    public List<InscriptionAttente> trouverActivesParJour(TypeTerrain type, LocalDate date) {
        return lister("SELECT * FROM liste_attente WHERE statut <> 'EXPIRE' AND type_terrain = ? AND date_creneau = ?"
                + TRI, ps -> {
            ps.setString(1, type.name());
            ps.setObject(2, date);
        });
    }

    @Override
    public List<InscriptionAttente> trouverActives() {
        return lister("SELECT * FROM liste_attente WHERE statut <> 'EXPIRE'" + TRI, AUCUN);
    }

    @Override
    public List<InscriptionAttente> trouverParClient(int clientId) {
        return lister("SELECT * FROM liste_attente WHERE client_id = ?" + TRI, ps -> ps.setInt(1, clientId));
    }

    @Override
    public void supprimer(int id) {
        executer("DELETE FROM liste_attente WHERE id = ?", ps -> ps.setInt(1, id));
    }
}
