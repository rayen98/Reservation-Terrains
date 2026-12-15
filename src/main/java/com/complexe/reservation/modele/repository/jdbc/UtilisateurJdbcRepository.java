package com.complexe.reservation.modele.repository.jdbc;

import com.complexe.reservation.modele.Profil;
import com.complexe.reservation.modele.Role;
import com.complexe.reservation.modele.Utilisateur;
import com.complexe.reservation.modele.repository.UtilisateurRepository;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class UtilisateurJdbcRepository extends JdbcBase<Utilisateur> implements UtilisateurRepository {

    private static final String COLONNES = "nom, prenom, email, telephone, mot_de_passe_hash, role, profil, "
            + "date_fin_abonnement, nb_absences, suspendu";

    public UtilisateurJdbcRepository(ConnexionBD bd) {
        super(bd);
    }

    @Override
    public Utilisateur sauvegarder(Utilisateur u) {
        if (u.getId() == null) {
            u.setId(inserer("INSERT INTO utilisateur (" + COLONNES + ") VALUES (?,?,?,?,?,?,?,?,?,?)",
                    ps -> remplir(ps, u)));
        } else {
            executer("UPDATE utilisateur SET nom=?, prenom=?, email=?, telephone=?, mot_de_passe_hash=?, role=?, "
                    + "profil=?, date_fin_abonnement=?, nb_absences=?, suspendu=? WHERE id=?", ps -> {
                remplir(ps, u);
                ps.setInt(11, u.getId());
            });
        }
        return u;
    }

    private static void remplir(PreparedStatement ps, Utilisateur u) throws SQLException {
        ps.setString(1, u.getNom());
        ps.setString(2, u.getPrenom());
        ps.setString(3, u.getEmail());
        ps.setString(4, u.getTelephone());
        ps.setString(5, u.getMotDePasseHash());
        ps.setString(6, u.getRole().name());
        ps.setString(7, u.getProfil().name());
        ps.setObject(8, u.getDateFinAbonnement());
        ps.setInt(9, u.getNbAbsences());
        ps.setBoolean(10, u.isSuspendu());
    }

    @Override
    protected Utilisateur lire(ResultSet rs) throws SQLException {
        return new Utilisateur(rs.getInt("id"), rs.getString("nom"), rs.getString("prenom"), rs.getString("email"),
                rs.getString("telephone"), rs.getString("mot_de_passe_hash"), Role.valueOf(rs.getString("role")),
                Profil.valueOf(rs.getString("profil")), rs.getObject("date_fin_abonnement", LocalDate.class),
                rs.getInt("nb_absences"), rs.getBoolean("suspendu"));
    }

    @Override
    public Optional<Utilisateur> trouverParId(int id) {
        return unique("SELECT * FROM utilisateur WHERE id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<Utilisateur> trouverParEmail(String email) {
        return unique("SELECT * FROM utilisateur WHERE email = ?", ps -> ps.setString(1, email));
    }

    @Override
    public List<Utilisateur> trouverTous() {
        return lister("SELECT * FROM utilisateur ORDER BY nom, prenom", AUCUN);
    }

    @Override
    public List<Utilisateur> trouverGerants() {
        return lister("SELECT * FROM utilisateur WHERE role = 'GERANT'", AUCUN);
    }
}
