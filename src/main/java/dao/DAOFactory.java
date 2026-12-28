package dao;

import dao.dbms.EmergenzaDAODbms;
import dao.dbms.GustoDAODbms;
import dao.dbms.IngredienteDAODbms;
import dao.dbms.NotificaDAODbms;
import dao.dbms.OrdineDAODbms;
import dao.dbms.PagamentoDAODbms;
import dao.dbms.RecensioneDAODbms;
import dao.dbms.RichiestaGustoDAODbms;
import dao.dbms.UtenteDAODbms;
import dao.memoria.EmergenzaDAOMemory;
import dao.memoria.GustoDAOMemory;
import dao.memoria.IngredienteDAOMemory;
import dao.memoria.NotificaDAOMemory;
import dao.memoria.OrdineDAOMemory;
import dao.memoria.PagamentoDAOMemory;
import dao.memoria.RecensioneDAOMemory;
import dao.memoria.RichiestaGustoDAOMemory;
import dao.memoria.UtenteDAOMemory;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import util.ModalitaEsecuzione;
import util.SessionManager;

/**
 * Punto di accesso centralizzato per l'istanziazione dei DAO dedicati per entita'.
 * - Per {@link TurnoDAO} (3 implementazioni: In-Memory, MySQL JDBC, File System CSV)
 *   delega la creazione a {@link TurnoDAOFactory} (pattern Factory Method, variante
 *   parametrizzata come nell'esempio del corso ISPW).
 * - Per gli altri DAO (2 implementazioni: DEMO In-Memory / FULL DBMS)
 *   fornisce metodi statici in stile Simple Factory.
 */
public final class DAOFactory {

    private static boolean usaFileSystemPerTurni = caricaPreferenzaFileSystem();

    private DAOFactory() {
    }

    private static boolean caricaPreferenzaFileSystem() {
        try (InputStream input = DAOFactory.class.getResourceAsStream("/db.properties")) {
            if (input != null) {
                Properties prop = new Properties();
                prop.load(input);
                String tipo = prop.getProperty("turni.persistence", "DBMS").trim();
                return "CSV".equalsIgnoreCase(tipo) || "FILESYSTEM".equalsIgnoreCase(tipo);
            }
        } catch (IOException ignored) {
            // Default DBMS
        }
        return false;
    }

    public static void setUsaFileSystemPerTurni(boolean usaFile) {
        usaFileSystemPerTurni = usaFile;
    }

    private static boolean isModalitaDemo() {
        return SessionManager.getInstance().getModalita() == ModalitaEsecuzione.DEMO;
    }

    public static UtenteDAO getUtenteDAO() {
        if (isModalitaDemo()) {
            return new UtenteDAOMemory();
        } else {
            return new UtenteDAODbms();
        }
    }

    public static TurnoDAO getTurnoDAO() {
        TurnoDAOFactory factory = new TurnoDAOFactory();
        if (isModalitaDemo()) {
            return factory.creaTurnoDAOMemory();
        }
        if (usaFileSystemPerTurni) {
            return factory.creaTurnoDAOFileSystem();
        }
        return factory.creaTurnoDAODbms();
    }

    public static EmergenzaDAO getEmergenzaDAO() {
        if (isModalitaDemo()) {
            return new EmergenzaDAOMemory();
        } else {
            return new EmergenzaDAODbms();
        }
    }

    public static IngredienteDAO getIngredienteDAO() {
        if (isModalitaDemo()) {
            return new IngredienteDAOMemory();
        } else {
            return new IngredienteDAODbms();
        }
    }

    public static GustoDAO getGustoDAO() {
        if (isModalitaDemo()) {
            return new GustoDAOMemory();
        } else {
            return new GustoDAODbms();
        }
    }

    public static RichiestaGustoDAO getRichiestaGustoDAO() {
        if (isModalitaDemo()) {
            return new RichiestaGustoDAOMemory();
        } else {
            return new RichiestaGustoDAODbms();
        }
    }

    public static OrdineDAO getOrdineDAO() {
        if (isModalitaDemo()) {
            return new OrdineDAOMemory();
        } else {
            return new OrdineDAODbms();
        }
    }

    public static NotificaDAO getNotificaDAO() {
        if (isModalitaDemo()) {
            return new NotificaDAOMemory();
        } else {
            return new NotificaDAODbms();
        }
    }

    public static RecensioneDAO getRecensioneDAO() {
        if (isModalitaDemo()) {
            return new RecensioneDAOMemory();
        } else {
            return new RecensioneDAODbms();
        }
    }

    public static PagamentoDAO getPagamentoDAO() {
        if (isModalitaDemo()) {
            return new PagamentoDAOMemory();
        } else {
            return new PagamentoDAODbms();
        }
    }
}
