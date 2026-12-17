package com.complexe.reservation.modele.repository.jdbc;

import com.complexe.reservation.modele.repository.AccesDonneesException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Met à niveau une base déjà installée, sans perdre ses données (pas besoin de réimporter schema.sql).
 * Chaque étape ne s'exécute qu'une fois : elle vérifie d'abord si la base est déjà à jour.
 * <ul>
 *   <li>colonne {@code reservation.nb_raquettes} : nombre de raquettes louées, de 0 à une par joueur ;
 *       elle remplace l'ancienne colonne oui/non {@code avec_raquettes}, qui est supprimée ;</li>
 *   <li>colonne {@code recurrence.abonnement} : la récurrence est un abonnement d'un mois (4 semaines) ;</li>
 *   <li>noms des terrains de padel : « Padel 1 » devient « Terrain Padel A », « Padel 2 » devient « Terrain Padel B ».</li>
 * </ul>
 */
public final class MiseAJourBase {

    private final ConnexionBD bd;

    public MiseAJourBase(ConnexionBD bd) {
        this.bd = bd;
    }

    public void appliquer() {
        try (Connection c = bd.ouvrir()) {
            if (!colonneExiste(c, "reservation", "nb_raquettes")) {
                try (Statement st = c.createStatement()) {
                    st.executeUpdate("ALTER TABLE reservation ADD COLUMN nb_raquettes INT NOT NULL DEFAULT 0 "
                            + "AFTER nb_joueurs");
                    // Anciennes réservations « avec raquettes » : une raquette par joueur.
                    st.executeUpdate("UPDATE reservation SET nb_raquettes = nb_joueurs WHERE avec_raquettes = TRUE");
                }
            }
            if (colonneExiste(c, "reservation", "avec_raquettes")) {
                // Le nombre de raquettes suffit : 0 = aucune.
                try (Statement st = c.createStatement()) {
                    st.executeUpdate("ALTER TABLE reservation DROP COLUMN avec_raquettes");
                }
            }
            if (!colonneExiste(c, "recurrence", "abonnement")) {
                try (Statement st = c.createStatement()) {
                    st.executeUpdate("ALTER TABLE recurrence ADD COLUMN abonnement BOOLEAN NOT NULL DEFAULT FALSE "
                            + "AFTER date_fin");
                }
            }
            renommerTerrain(c, "Padel 1", "Terrain Padel A");
            renommerTerrain(c, "Padel 2", "Terrain Padel B");
        } catch (SQLException e) {
            throw new AccesDonneesException("Mise à jour de la base impossible : " + e.getMessage(), e);
        }
    }

    private static boolean colonneExiste(Connection c, String table, String colonne) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM information_schema.COLUMNS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?")) {
            ps.setString(1, table);
            ps.setString(2, colonne);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /** Renomme un terrain seulement si le nouveau nom n'est pas déjà pris. */
    private static void renommerTerrain(Connection c, String ancien, String nouveau) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE terrain SET nom = ? WHERE nom = ? "
                + "AND NOT EXISTS (SELECT 1 FROM (SELECT nom FROM terrain WHERE nom = ?) AS deja)")) {
            ps.setString(1, nouveau);
            ps.setString(2, ancien);
            ps.setString(3, nouveau);
            ps.executeUpdate();
        }
    }
}
