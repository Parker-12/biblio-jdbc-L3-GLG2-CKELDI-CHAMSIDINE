package sn.isi.biblio.config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConnection {

    // Lu une seule fois au chargement de la classe
    private static final Properties PROPS = loadProperties();

    private DatabaseConnection() {
    }

    private static Properties loadProperties() {
        try (InputStream in = DatabaseConnection.class.getResourceAsStream("/db.properties")) {
            if (in == null) {
                throw new IllegalStateException("Fichier db.properties introuvable dans src/main/resources");
            }
            Properties props = new Properties();
            props.load(in);
            return props;
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de db.properties impossible", e);
        }
    }

    /** Ouvre une nouvelle connexion : à fermer avec try-with-resources. */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                PROPS.getProperty("db.url"),
                PROPS.getProperty("db.user"),
                PROPS.getProperty("db.password"));
    }
}
