package dao.dbms;

import dao.ArchivioMemoria;
import dao.ConnectionManager;
import dao.UtenteDAO;
import frostly.exception.DatiNonValidiException;
import frostly.exception.FrostlyException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import model.Cliente;
import model.ConfigurazioneOreDipendente;
import model.Dipendente;
import model.DisponibilitaDipendente;
import model.MaestroGelataio;
import model.MansioneDipendente;
import model.ModalitaMonteOre;

/**
 * Implementazione DBMS di UtenteDAO (DAO Pattern).
 * Gestisce l'interazione JDBC con la tabella 'utenti' e aggiorna la cache in memoria
 * soltanto dopo il buon esito delle operazioni persistenti.
 */
public class UtenteDAODbms implements UtenteDAO {

    private static final String RUOLO_DIPENDENTE = "DIPENDENTE";

    private final ArchivioMemoria cache = ArchivioMemoria.getJdbcCacheInstance();

    @Override
    public MaestroGelataio getMaestroGelataio() {
        sincronizzaUtentiDaDatabase();
        return cache.getMaestroGelataio();
    }

    @Override
    public List<Dipendente> caricaTuttiDipendenti() {
        sincronizzaUtentiDaDatabase();
        return cache.getDipendenti();
    }

    @Override
    public Dipendente trovaDipendentePerEmail(String email) {
        sincronizzaUtentiDaDatabase();
        return cache.trovaDipendentePerEmail(email);
    }

    @Override
    public List<Cliente> caricaTuttiClienti() {
        sincronizzaUtentiDaDatabase();
        return cache.getClienti();
    }

    @Override
    public Cliente trovaClientePerEmail(String email) {
        sincronizzaUtentiDaDatabase();
        return cache.trovaClientePerEmail(email);
    }

    @Override
    public void eliminaDipendente(String email) throws FrostlyException {
        Connection conn = ConnectionManager.getInstance().getConnection();
        try {
            try (PreparedStatement s1 = conn.prepareStatement("DELETE FROM emergenze WHERE email_richiedente = ?")) {
                s1.setString(1, email);
                s1.executeUpdate();
            }
            try (PreparedStatement s2 = conn.prepareStatement("DELETE FROM turni WHERE email_dipendente = ?")) {
                s2.setString(1, email);
                s2.executeUpdate();
            }
            try (PreparedStatement stmt = conn.prepareStatement(
                    "DELETE FROM utenti WHERE email = ? AND ruolo = 'DIPENDENTE'")) {
                stmt.setString(1, email);
                stmt.executeUpdate();
            }
            cache.eliminaDipendente(email);
        } catch (SQLException e) {
            throw new FrostlyException("Errore JDBC nell'eliminazione del dipendente da database.", e);
        }
    }

    @Override
    public void registraNuovoUtente(String nome, String cognome, String email, String password, String ruolo)
            throws FrostlyException {
        sincronizzaUtentiDaDatabase();

        Connection conn = ConnectionManager.getInstance().getConnection();
        String insertSql = "INSERT INTO utenti (email, nome, cognome, password, ruolo) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {
            stmt.setString(1, email);
            stmt.setString(2, nome);
            stmt.setString(3, cognome);
            stmt.setString(4, password);
            stmt.setString(5, ruolo);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new FrostlyException("Errore JDBC nella registrazione dell'utente su database.", e);
        }
        cache.registraNuovoUtente(nome, cognome, email, password, ruolo);
    }

    @Override
    public void registraDipendenteConConfigurazione(String nome,
                                                    String cognome,
                                                    String email,
                                                    String password,
                                                    ConfigurazioneOreDipendente configurazioneOre,
                                                    DisponibilitaDipendente disponibilita,
                                                    Set<MansioneDipendente> mansioni,
                                                    Boolean attivo,
                                                    Integer maxTurniSettimanali) throws FrostlyException {
        if (configurazioneOre == null || !configurazioneOre.isConfigurato()) {
            throw new DatiNonValidiException(
                    "Il monte ore settimanale e' obbligatorio: imposta ore fisse o un intervallo valido.");
        }
        if (maxTurniSettimanali != null && maxTurniSettimanali <= 0) {
            throw new DatiNonValidiException(
                    "Il limite massimo di turni settimanali deve essere un numero intero positivo.");
        }

        sincronizzaUtentiDaDatabase();
        verificaEmailNonDuplicata(email);

        Connection conn = ConnectionManager.getInstance().getConnection();
        String insertSql = "INSERT INTO utenti ("
                + "email, nome, cognome, password, ruolo, "
                + "modalita_ore, ore_minime, ore_massime, tolleranza_sotto, tolleranza_sopra, "
                + "mansioni, attivo, max_turni_settimanali, disponibilita_config) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        boolean statoAutoCommitOriginale = true;
        try {
            statoAutoCommitOriginale = conn.getAutoCommit();
            conn.setAutoCommit(false);

            try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {
                stmt.setString(1, email);
                stmt.setString(2, nome);
                stmt.setString(3, cognome);
                stmt.setString(4, password);
                stmt.setString(5, RUOLO_DIPENDENTE);
                impostaParametriConfigurazione(
                        stmt, 6, configurazioneOre, disponibilita, mansioni, attivo, maxTurniSettimanali);
                stmt.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            eseguiRollbackSicuro(conn);
            throw new FrostlyException(
                    "Errore JDBC nella registrazione atomica del dipendente su database.", e);
        } finally {
            ripristinaAutoCommitSicuro(conn, statoAutoCommitOriginale);
        }

        // La cache viene aggiornata solo dopo il commit andato a buon fine.
        cache.registraDipendenteConConfigurazione(
                nome, cognome, email, password,
                configurazioneOre, disponibilita, mansioni, attivo, maxTurniSettimanali);
    }

    @Override
    public void aggiornaConfigurazioneDipendente(String email,
                                                 ConfigurazioneOreDipendente configurazioneOre,
                                                 DisponibilitaDipendente disponibilita) throws FrostlyException {
        Dipendente corrente = cache.trovaDipendentePerEmail(email);
        Set<MansioneDipendente> mansioniCorrenti = null;
        Boolean attivoCorrente = Boolean.TRUE;
        if (corrente != null) {
            mansioniCorrenti = corrente.getMansioni();
            attivoCorrente = corrente.isAttivo();
        }
        aggiornaConfigurazioneDipendente(email, configurazioneOre, disponibilita, mansioniCorrenti, attivoCorrente);
    }

    @Override
    public void aggiornaConfigurazioneDipendente(String email,
                                                 ConfigurazioneOreDipendente configurazioneOre,
                                                 DisponibilitaDipendente disponibilita,
                                                 Set<MansioneDipendente> mansioni,
                                                 Boolean attivo) throws FrostlyException {
        Dipendente corrente = cache.trovaDipendentePerEmail(email);
        Integer maxTurniCorrente = null;
        if (corrente != null) {
            maxTurniCorrente = corrente.getMaxTurniSettimanali();
        }
        aggiornaConfigurazioneDipendente(
                email, configurazioneOre, disponibilita, mansioni, attivo, maxTurniCorrente);
    }

    @Override
    public void aggiornaConfigurazioneDipendente(String email,
                                                 ConfigurazioneOreDipendente configurazioneOre,
                                                 DisponibilitaDipendente disponibilita,
                                                 Set<MansioneDipendente> mansioni,
                                                 Boolean attivo,
                                                 Integer maxTurniSettimanali) throws FrostlyException {
        Connection conn = ConnectionManager.getInstance().getConnection();
        String sql = "UPDATE utenti SET modalita_ore = ?, ore_minime = ?, ore_massime = ?, "
                + "tolleranza_sotto = ?, tolleranza_sopra = ?, mansioni = ?, attivo = ?, "
                + "max_turni_settimanali = ?, disponibilita_config = ? "
                + "WHERE email = ? AND ruolo = 'DIPENDENTE'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            impostaParametriConfigurazione(
                    stmt, 1, configurazioneOre, disponibilita, mansioni, attivo, maxTurniSettimanali);
            stmt.setString(10, email);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new FrostlyException(
                    "Errore JDBC nell'aggiornamento configurazione ore/disponibilita' dipendente.", e);
        }
        cache.aggiornaConfigurazioneDipendente(
                email, configurazioneOre, disponibilita, mansioni, attivo, maxTurniSettimanali);
    }

    private void verificaEmailNonDuplicata(String email) throws DatiNonValidiException {
        if (email == null || email.trim().isEmpty()) {
            throw new DatiNonValidiException("L'email dell'utente non puo' essere vuota.");
        }
        MaestroGelataio maestro = cache.getMaestroGelataio();
        boolean isMaestro = maestro != null && email.equalsIgnoreCase(maestro.getEmail());
        boolean esisteDipendente = cache.trovaDipendentePerEmail(email) != null;
        boolean esisteCliente = cache.trovaClientePerEmail(email) != null;
        if (isMaestro || esisteDipendente || esisteCliente) {
            throw new DatiNonValidiException("Esiste gia' un utente registrato con l'email: " + email);
        }
    }

    private void impostaParametriConfigurazione(PreparedStatement stmt,
                                                int indiceIniziale,
                                                ConfigurazioneOreDipendente configurazioneOre,
                                                DisponibilitaDipendente disponibilita,
                                                Set<MansioneDipendente> mansioni,
                                                Boolean attivo,
                                                Integer maxTurniSettimanali) throws SQLException {
        if (configurazioneOre != null && configurazioneOre.isConfigurato()) {
            stmt.setString(indiceIniziale, configurazioneOre.getModalita().name());
            stmt.setDouble(indiceIniziale + 1, configurazioneOre.getOreMinime());
            stmt.setDouble(indiceIniziale + 2, configurazioneOre.getOreMassime());
            stmt.setDouble(indiceIniziale + 3, configurazioneOre.getTolleranzaSotto());
            stmt.setDouble(indiceIniziale + 4, configurazioneOre.getTolleranzaSopra());
        } else {
            stmt.setString(indiceIniziale, ModalitaMonteOre.NON_CONFIGURATO.name());
            stmt.setNull(indiceIniziale + 1, Types.DOUBLE);
            stmt.setNull(indiceIniziale + 2, Types.DOUBLE);
            stmt.setDouble(indiceIniziale + 3, 0.0);
            stmt.setDouble(indiceIniziale + 4, 0.0);
        }

        stmt.setString(indiceIniziale + 5, MansioneDipendente.serializza(mansioni));

        boolean dipendenteAttivo = attivo == null || attivo;
        stmt.setBoolean(indiceIniziale + 6, dipendenteAttivo);

        if (maxTurniSettimanali != null && maxTurniSettimanali > 0) {
            stmt.setInt(indiceIniziale + 7, maxTurniSettimanali);
        } else {
            stmt.setNull(indiceIniziale + 7, Types.INTEGER);
        }

        String disponibilitaSerializzata = null;
        if (disponibilita != null) {
            disponibilitaSerializzata = disponibilita.serializza();
        }
        stmt.setString(indiceIniziale + 8, disponibilitaSerializzata);
    }

    private void eseguiRollbackSicuro(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
            // Rollback fallito: si propaga comunque l'eccezione principale della transazione.
        }
    }

    private void ripristinaAutoCommitSicuro(Connection conn, boolean statoOriginale) {
        try {
            conn.setAutoCommit(statoOriginale);
        } catch (SQLException ignored) {
            // Nessuna azione ulteriore sul flag autoCommit durante la chiusura della transazione.
        }
    }

    private void sincronizzaUtentiDaDatabase() {
        String query = "SELECT email, nome, cognome, password, ruolo, modalita_ore, ore_minime, ore_massime, "
                + "tolleranza_sotto, tolleranza_sopra, mansioni, attivo, max_turni_settimanali, "
                + "disponibilita_config FROM utenti";
        try {
            Connection conn = ConnectionManager.getInstance().getConnection();
            try (PreparedStatement stmt = conn.prepareStatement(query);
                 ResultSet rs = stmt.executeQuery()) {
                List<Dipendente> dipendentiDb = new ArrayList<>();
                List<Cliente> clientiDb = new ArrayList<>();
                while (rs.next()) {
                    String ruolo = rs.getString("ruolo");
                    String email = rs.getString("email");
                    String nome = rs.getString("nome");
                    String cognome = rs.getString("cognome");
                    String pass = rs.getString("password");
                    if (RUOLO_DIPENDENTE.equalsIgnoreCase(ruolo)) {
                        dipendentiDb.add(mappaDipendenteDaResultSet(rs, nome, cognome, email, pass));
                    } else if ("CLIENTE".equalsIgnoreCase(ruolo)) {
                        clientiDb.add(new Cliente(nome, cognome, email, pass));
                    } else if ("MAESTRO_GELATAIO".equalsIgnoreCase(ruolo)) {
                        cache.setMaestroGelataio(new MaestroGelataio(nome, cognome, email, pass));
                    }
                }
                cache.impostaUtentiDaDb(dipendentiDb, clientiDb);
            }
        } catch (FrostlyException | SQLException ignored) {
            // Mantiene i dati base della cache in caso di fallimento connessione.
        }
    }

    private Dipendente mappaDipendenteDaResultSet(ResultSet rs,
                                                  String nome,
                                                  String cognome,
                                                  String email,
                                                  String password) throws SQLException {
        Dipendente dip = new Dipendente(nome, cognome, email, password);
        String mod = rs.getString("modalita_ore");
        Double min = leggiDoubleNullable(rs, "ore_minime");
        Double max = leggiDoubleNullable(rs, "ore_massime");
        Double ts = leggiDoubleConDefault(rs, "tolleranza_sotto", 0.0);
        Double tp = leggiDoubleConDefault(rs, "tolleranza_sopra", 0.0);

        dip.setConfigurazioneOre(ConfigurazioneOreDipendente.daDatabase(mod, min, max, ts, tp));
        dip.setMansioni(MansioneDipendente.deserializza(rs.getString("mansioni")));

        Object attivoObj = rs.getObject("attivo");
        boolean attivo = attivoObj == null || rs.getBoolean("attivo");
        dip.setAttivo(attivo);

        Object maxTurniObj = rs.getObject("max_turni_settimanali");
        if (maxTurniObj != null) {
            int maxTurni = ((Number) maxTurniObj).intValue();
            if (maxTurni > 0) {
                dip.setMaxTurniSettimanali(maxTurni);
            }
        }

        dip.setDisponibilita(DisponibilitaDipendente.deserializza(rs.getString("disponibilita_config")));
        return dip;
    }

    private Double leggiDoubleNullable(ResultSet rs, String colonna) throws SQLException {
        Object valore = rs.getObject(colonna);
        if (valore == null) {
            return null;
        }
        return ((Number) valore).doubleValue();
    }

    private Double leggiDoubleConDefault(ResultSet rs, String colonna, double defaultValore) throws SQLException {
        Object valore = rs.getObject(colonna);
        if (valore == null) {
            return defaultValore;
        }
        return ((Number) valore).doubleValue();
    }
}
