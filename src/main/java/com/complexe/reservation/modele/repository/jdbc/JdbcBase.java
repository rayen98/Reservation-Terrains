package com.complexe.reservation.modele.repository.jdbc;

import com.complexe.reservation.modele.repository.AccesDonneesException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Code JDBC commun : ouverture de connexion, requêtes préparées, conversion des erreurs. */
abstract class JdbcBase<T> {

    @FunctionalInterface
    protected interface Parametres {
        void appliquer(PreparedStatement ps) throws SQLException;
    }

    @FunctionalInterface
    protected interface Lecteur<R> {
        R lire(ResultSet rs) throws SQLException;
    }

    protected static final Parametres AUCUN = ps -> {
    };

    protected final ConnexionBD bd;

    protected JdbcBase(ConnexionBD bd) {
        this.bd = bd;
    }

    protected abstract T lire(ResultSet rs) throws SQLException;

    protected List<T> lister(String sql, Parametres parametres) {
        try (Connection c = bd.ouvrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            parametres.appliquer(ps);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> resultats = new ArrayList<>();
                while (rs.next()) {
                    resultats.add(lire(rs));
                }
                return resultats;
            }
        } catch (SQLException e) {
            throw new AccesDonneesException("Erreur de lecture en base : " + e.getMessage(), e);
        }
    }

    protected Optional<T> unique(String sql, Parametres parametres) {
        return lister(sql, parametres).stream().findFirst();
    }

    /** Exécute un INSERT et renvoie la clé générée (AUTO_INCREMENT). */
    protected int inserer(String sql, Parametres parametres) {
        try (Connection c = bd.ouvrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            parametres.appliquer(ps);
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (!cles.next()) {
                    throw new SQLException("Aucune clé générée");
                }
                return cles.getInt(1);
            }
        } catch (SQLException e) {
            throw new AccesDonneesException("Erreur d'enregistrement en base : " + e.getMessage(), e);
        }
    }

    protected void executer(String sql, Parametres parametres) {
        try (Connection c = bd.ouvrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            parametres.appliquer(ps);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new AccesDonneesException("Erreur de mise à jour en base : " + e.getMessage(), e);
        }
    }

    protected static Integer entierOuNull(ResultSet rs, String colonne) throws SQLException {
        int valeur = rs.getInt(colonne);
        return rs.wasNull() ? null : valeur;
    }

    protected static void entierOuNull(PreparedStatement ps, int index, Integer valeur) throws SQLException {
        if (valeur == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, valeur);
        }
    }
}
