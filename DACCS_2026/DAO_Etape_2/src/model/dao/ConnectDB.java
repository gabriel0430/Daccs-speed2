package model.dao;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Connexion UNIQUE à la base, partagée par tous les DAO.
 * Tous les accès à la connexion se font dans synchronized(connection).
 */
public class ConnectDB {

    private static ConnectDB instance;
    private Connection connection;

    /** Une action SQL à exécuter dans une transaction. */
    @FunctionalInterface
    public interface SqlAction<T> {
        T run() throws SQLException;
    }

    private ConnectDB(Properties properties) throws SQLException {
        String url = properties.getProperty("db.url");
        String user = properties.getProperty("db.user");
        String password = properties.getProperty("db.password");

        if (url == null || user == null || password == null) {
            throw new IllegalStateException(
                    "Configuration de la base de données incomplète.");
        }

        connection = DriverManager.getConnection(url, user, password);
    }

    // Instance créée à partir du fichier de configuration par défaut
    public static synchronized ConnectDB getInstance()
            throws IOException, SQLException {

        if (instance == null) {
            instance = new ConnectDB(chargerProprietes());
        }

        return instance;
    }

    // Instance créée à partir de propriétés déjà chargées
    // (par exemple le .properties du serveur Achat : db.url, db.user, db.password)
    public static synchronized ConnectDB getInstance(Properties properties)
            throws SQLException {

        if (instance == null) {
            instance = new ConnectDB(properties);
        }

        return instance;
    }

    private static Properties chargerProprietes() throws IOException {
        // Selon le dossier d'où on lance le programme
        String[] chemins = {
                "database.properties",
                "DAO_Etape_2/config/database.properties",
                "config/database.properties",
                "../config/database.properties"
        };

        for (String chemin : chemins) {
            File fichier = new File(chemin);
            if (fichier.isFile()) {
                Properties properties = new Properties();
                try (FileInputStream file = new FileInputStream(fichier)) {
                    properties.load(file);
                }
                return properties;
            }
        }

        throw new IOException("database.properties introuvable");
    }

    public Connection getConnection() {
        return connection;
    }

    /**
     * Exécute plusieurs opérations DAO comme UNE transaction atomique.
     * Le verrou est celui de la connexion : aucun autre thread ne peut
     * utiliser la connexion pendant la transaction (les DAO re-prennent
     * le même verrou sans problème, il est réentrant).
     * Commit si tout va bien, rollback en cas d'exception.
     */
    public <T> T transaction(SqlAction<T> action) throws SQLException {
        synchronized (connection) {
            boolean ancienAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                T resultat = action.run();
                connection.commit();
                return resultat;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(ancienAutoCommit);
            }
        }
    }

    public synchronized void close() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
            connection = null;
            instance = null;
        }
    }
}
