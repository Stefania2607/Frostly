package dao;

import frostly.exception.FrostlyException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Gestore della connessione JDBC verso MySQL (Singleton).
 */
public class ConnectionManager {

    private static ConnectionManager instance;
    private Connection connection;

    private ConnectionManager() throws FrostlyException {
        apriConnessione();
    }
    //Singleton
    public static synchronized ConnectionManager getInstance() throws FrostlyException {
        if (instance == null) {
            instance = new ConnectionManager();
        }
        return instance;
    }


    // Ogni volta che un DAODbms vuole fare una query su MySQL, chiama:
    public Connection getConnection() throws FrostlyException {
        //Se sessionmanager è in modalità DEMO lancia FrostlyException
        if (util.SessionManager.getInstance().getModalita() == util.ModalitaEsecuzione.DEMO) {
            throw new FrostlyException("Accesso al database non consentito in modalita' DEMO.");
        }
        try {  //Se la connessione è null o si è chiusa, la riapre e poi la restituisce al DAO ConnectionManager
            if (this.connection == null || this.connection.isClosed()) {
                apriConnessione();
            }
            return this.connection;
        } catch (SQLException e) {
            throw new FrostlyException("Connessione JDBC non disponibile.", e);
        }
    }

    private void apriConnessione() throws FrostlyException {
        Properties props = new Properties();
        try (InputStream in = ConnectionManager.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            throw new FrostlyException("Impossibile leggere il file db.properties.", e);
        }

        Path localProps = Paths.get("db.local.properties");
        if (Files.exists(localProps)) {
            try (InputStream localIn = Files.newInputStream(localProps)) {
                props.load(localIn);
            } catch (IOException ignored) {
                // Prosegue con i valori di db.properties
            }
        }

        String url = props.getProperty("db.url");
        String user = props.getProperty("db.user");
        String pwd = System.getenv("FROSTLY_DB_PASSWORD");
        if (pwd == null || pwd.isEmpty()) {
            pwd = props.getProperty("db.password", "");
        }

        if (url == null || url.trim().isEmpty()) {
            throw new FrostlyException("Configurazione database mancante: impostare 'db.url' in db.properties.");
        }

        try {  //Passo concreto per la connessione al DB
            this.connection = DriverManager.getConnection(url, user, pwd);
            SchemaDatabase.inizializzaSchemaEDati(this.connection);
        } catch (SQLException mysqlEx) {
            throw new FrostlyException(
                    "Impossibile connettersi al database MySQL configurato (" + url + "): " + mysqlEx.getMessage(),
                    mysqlEx);
        }
    }
}
