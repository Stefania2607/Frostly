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
import frostly.exception.DatiNonValidiException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import util.ModalitaEsecuzione;
import util.SessionManager;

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
        int tipo;
        if (isModalitaDemo()) {
            tipo = TurnoDAOFactory.TIPO_MEMORY;
        } else if (usaFileSystemPerTurni) {
            tipo = TurnoDAOFactory.TIPO_FILESYSTEM;
        } else {
            tipo = TurnoDAOFactory.TIPO_DBMS;
        }

        TurnoDAOFactory factory = new TurnoDAOFactory();
        try {
            return factory.creaTurnoDAO(tipo);
        } catch (DatiNonValidiException e) {
            return factory.creaTurnoDAO();
        }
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
