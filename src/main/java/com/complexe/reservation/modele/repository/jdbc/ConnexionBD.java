package com.complexe.reservation.modele.repository.jdbc;

import com.complexe.reservation.modele.repository.AccesDonneesException;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Fournit les connexions JDBC à la base MySQL de XAMPP.
 * Paramètres lus dans {@code db.properties} (classpath), surchargés par un fichier local
 * {@code db.local.properties} dans le dossier courant s'il existe (non versionné).
 */
public class ConnexionBD {

    private final String url;
    private final String utilisateur;
    private final String motDePasse;

    public ConnexionBD(String url, String utilisateur, String motDePasse) {
        this.url = url;
        this.utilisateur = utilisateur;
        this.motDePasse = motDePasse;
    }

    public static ConnexionBD depuisConfiguration() {
        Properties proprietes = new Properties();
        try (InputStream in = ConnexionBD.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                proprietes.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
            }
            Path local = Path.of("db.local.properties");
            if (Files.exists(local)) {
                try (Reader reader = Files.newBufferedReader(local, StandardCharsets.UTF_8)) {
                    proprietes.load(reader);
                }
            }
        } catch (IOException e) {
            throw new AccesDonneesException("Lecture de la configuration de la base impossible", e);
        }
        return new ConnexionBD(
                proprietes.getProperty("db.url", "jdbc:mysql://localhost:3306/padel_foot5"),
                proprietes.getProperty("db.utilisateur", "root"),
                proprietes.getProperty("db.motDePasse", ""));
    }

    public Connection ouvrir() throws SQLException {
        return DriverManager.getConnection(url, utilisateur, motDePasse);
    }

    public boolean estDisponible() {
        try (Connection connexion = ouvrir()) {
            return connexion.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    public String getUrl() {
        return url;
    }
}
