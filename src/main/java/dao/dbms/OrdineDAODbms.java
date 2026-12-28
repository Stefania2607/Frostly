package dao.dbms;

import dao.ArchivioMemoria;
import dao.ConnectionManager;
import dao.DAOFactory;
import dao.GustoDAO;
import dao.OrdineDAO;
import dao.UtenteDAO;
import frostly.exception.FrostlyException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import model.Cliente;
import model.Gusto;
import model.OrdineCliente;
import model.StatoRichiesta;

/**
 * Implementazione DBMS di OrdineDAO per la modalita' FULL.
 * La cache in memoria e' rigorosamente separata dall'archivio DEMO.
 */
public class OrdineDAODbms implements OrdineDAO {

    private static final DateTimeFormatter DATA_APPROVAZIONE_FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final ArchivioMemoria cache = ArchivioMemoria.getJdbcCacheInstance();

    @Override
    public List<OrdineCliente> caricaTuttiOrdini() {
        sincronizzaOrdiniDaDatabase();
        return cache.getOrdini();
    }

    @Override
    public OrdineCliente trovaOrdinePerCodice(String codiceOrdine) {
        sincronizzaOrdiniDaDatabase();
        return cache.trovaOrdinePerCodice(codiceOrdine);
    }

    @Override
    public void salvaOrdine(OrdineCliente ordine) throws FrostlyException {
        if (ordine == null) {
            return;
        }
        String sql = "INSERT INTO ordini_clienti "
                + "(codice_ordine, email_cliente, gusto_principale, peso_kg, data_ritiro, stato, "
                + "prezzo_totale, descrizione_dettagliata, data_approvazione) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE "
                + "email_cliente = VALUES(email_cliente), "
                + "gusto_principale = VALUES(gusto_principale), "
                + "peso_kg = VALUES(peso_kg), "
                + "data_ritiro = VALUES(data_ritiro), "
                + "stato = VALUES(stato), "
                + "prezzo_totale = VALUES(prezzo_totale), "
                + "descrizione_dettagliata = VALUES(descrizione_dettagliata), "
                + "data_approvazione = VALUES(data_approvazione)";
        try {
            Connection conn = ConnectionManager.getInstance().getConnection();
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                String dataRitiro = ordine.getDataRitiro() != null ? ordine.getDataRitiro() : "";
                if (dataRitiro.length() > 500) {
                    dataRitiro = dataRitiro.substring(0, 500);
                }
                String descrizione = ordine.getDescrizioneDettagliata() != null ? ordine.getDescrizioneDettagliata() : "";
                if (descrizione.length() > 1990) {
                    descrizione = descrizione.substring(0, 1990);
                }
                String emailCliente = ordine.getCliente() != null ? ordine.getCliente().getEmail() : "";
                String nomeGusto = ordine.getGusto() != null ? ordine.getGusto().getNome() : "";
                String stato = ordine.getStato() != null ? ordine.getStato().name() : "IN_ATTESA";

                stmt.setString(1, ordine.getCodiceOrdine());
                stmt.setString(2, emailCliente);
                stmt.setString(3, nomeGusto);
                stmt.setDouble(4, ordine.getPesoKg());
                stmt.setString(5, dataRitiro);
                stmt.setString(6, stato);
                stmt.setDouble(7, ordine.getPrezzoTotale());
                stmt.setString(8, descrizione);
                String dataApprovazione = formattaDataApprovazione(ordine.getDataApprovazione());
                if (dataApprovazione == null) {
                    stmt.setNull(9, Types.VARCHAR);
                } else {
                    stmt.setString(9, dataApprovazione);
                }
                stmt.executeUpdate();
            }
            cache.salvaOrdine(ordine);
        } catch (SQLException e) {
            throw new FrostlyException("Impossibile salvare l'ordine in questo momento.", e);
        }
    }

    private void sincronizzaOrdiniDaDatabase() {
        String sql = "SELECT codice_ordine, email_cliente, gusto_principale, peso_kg, data_ritiro, stato, "
                + "prezzo_totale, descrizione_dettagliata, data_approvazione FROM ordini_clienti";
        try {
            UtenteDAO utenteDAO = DAOFactory.getUtenteDAO();
            List<Cliente> tuttiClienti = utenteDAO.caricaTuttiClienti();
            GustoDAO gustoDAO = DAOFactory.getGustoDAO();
            List<Gusto> tuttiGusti = gustoDAO.caricaTuttiGusti();

            Connection conn = ConnectionManager.getInstance().getConnection();
            try (PreparedStatement stmt = conn.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String codOrd = rs.getString("codice_ordine");
                    String emailCliente = rs.getString("email_cliente");
                    String nomeGusto = rs.getString("gusto_principale");
                    double pesoKg = rs.getDouble("peso_kg");
                    String dataRitiro = rs.getString("data_ritiro");
                    double prezzoTotale = rs.getDouble("prezzo_totale");
                    String descPulita = OrdineCliente.pulisciDescrizione(rs.getString("descrizione_dettagliata"));
                    StatoRichiesta stato = parseStato(rs.getString("stato"));
                    LocalDateTime dataApprovazione = parseDataApprovazione(rs.getString("data_approvazione"));

                    OrdineCliente ordine = cache.trovaOrdinePerCodice(codOrd);
                    if (ordine == null) {
                        Cliente cli = trovaClientePerEmail(tuttiClienti, emailCliente);
                        if (cli == null) {
                            cli = new Cliente("Cliente", emailCliente, emailCliente, "");
                        }
                        Gusto gusto = null;
                        if (nomeGusto != null && !nomeGusto.isEmpty()) {
                            gusto = trovaGustoPerNome(tuttiGusti, nomeGusto);
                        }
                        ordine = new OrdineCliente(codOrd, cli, gusto, pesoKg, dataRitiro);
                    }
                    ordine.setPrezzoTotale(prezzoTotale);
                    ordine.setDescrizioneDettagliata(descPulita);
                    ordine.setStato(stato);
                    ordine.setDataApprovazione(dataApprovazione);
                    cache.salvaOrdine(ordine);
                }
            }
        } catch (FrostlyException | SQLException ignored) {
            // Mantiene i dati della cache se la sincronizzazione non riesce.
        }
    }

    private String formattaDataApprovazione(LocalDateTime dataApprovazione) {
        if (dataApprovazione == null) {
            return null;
        }
        return dataApprovazione.format(DATA_APPROVAZIONE_FMT);
    }

    private LocalDateTime parseDataApprovazione(String valore) {
        if (valore == null || valore.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(valore.trim(), DATA_APPROVAZIONE_FMT);
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    private Cliente trovaClientePerEmail(List<Cliente> clienti, String email) {
        if (email == null) {
            return null;
        }
        for (Cliente cli : clienti) {
            if (email.equalsIgnoreCase(cli.getEmail())) {
                return cli;
            }
        }
        return null;
    }

    private Gusto trovaGustoPerNome(List<Gusto> gusti, String nome) {
        if (nome == null) {
            return null;
        }
        for (Gusto gusto : gusti) {
            if (nome.equalsIgnoreCase(gusto.getNome())) {
                return gusto;
            }
        }
        return null;
    }

    private StatoRichiesta parseStato(String stato) {
        if (stato != null && !stato.isEmpty()) {
            try {
                return StatoRichiesta.valueOf(stato.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                return StatoRichiesta.IN_ATTESA;
            }
        }
        return StatoRichiesta.IN_ATTESA;
    }
}
