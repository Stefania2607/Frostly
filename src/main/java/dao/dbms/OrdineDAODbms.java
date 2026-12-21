package dao.dbms;

import dao.ArchivioMemoria;
import dao.ConnectionManager;
import dao.OrdineDAO;
import frostly.exception.FrostlyException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import model.Cliente;
import model.Gusto;
import model.OrdineCliente;
import model.StatoRichiesta;

/**
 * Implementazione DBMS di OrdineDAO.
 */
public class OrdineDAODbms implements OrdineDAO {

    private final ArchivioMemoria cache = ArchivioMemoria.getJdbcCacheInstance();

    @Override
    public List<OrdineCliente> caricaTuttiOrdini() {
        sincronizzaOrdiniDaDatabase();
        return cache.getOrdini();
    }

    @Override
    public void salvaOrdine(OrdineCliente ordine) {
        try {
            Connection conn = ConnectionManager.getInstance().getConnection();
            String del = "DELETE FROM ordini_clienti WHERE codice_ordine = ?";
            String ins = "INSERT INTO ordini_clienti (codice_ordine, email_cliente, gusto_principale, peso_kg, data_ritiro, stato, prezzo_totale, descrizione_dettagliata) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement dStmt = conn.prepareStatement(del);
                 PreparedStatement iStmt = conn.prepareStatement(ins)) {
                dStmt.setString(1, ordine.getCodiceOrdine());
                dStmt.executeUpdate();

                String dataRitiro = ordine.getDataRitiro() != null ? ordine.getDataRitiro() : "";
                if (dataRitiro.length() > 500) {
                    dataRitiro = dataRitiro.substring(0, 500);
                }
                String descrizione = ordine.getDescrizioneDettagliata() != null ? ordine.getDescrizioneDettagliata() : "";
                if (descrizione.length() > 1990) {
                    descrizione = descrizione.substring(0, 1990);
                }

                iStmt.setString(1, ordine.getCodiceOrdine());
                iStmt.setString(2, ordine.getCliente() != null ? ordine.getCliente().getEmail() : "");
                iStmt.setString(3, ordine.getGusto() != null ? ordine.getGusto().getNome() : "");
                iStmt.setDouble(4, ordine.getPesoKg());
                iStmt.setString(5, dataRitiro);
                iStmt.setString(6, ordine.getStato() != null ? ordine.getStato().name() : "IN_ATTESA");
                iStmt.setDouble(7, ordine.getPrezzoTotale());
                iStmt.setString(8, descrizione);
                iStmt.executeUpdate();
            }
            cache.salvaOrdine(ordine);
        } catch (FrostlyException | SQLException ignored) {
        }
    }

    private void sincronizzaOrdiniDaDatabase() {
        String sql = "SELECT codice_ordine, email_cliente, gusto_principale, peso_kg, data_ritiro, stato, prezzo_totale, descrizione_dettagliata FROM ordini_clienti";
        try {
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

                    OrdineCliente ordine = cache.trovaOrdinePerCodice(codOrd);
                    if (ordine == null) {
                        Cliente cli = cache.trovaClientePerEmail(emailCliente);
                        if (cli == null) {
                            cli = new Cliente("Cliente", emailCliente, emailCliente, "");
                        }
                        Gusto gusto = (nomeGusto != null && !nomeGusto.isEmpty())
                                ? cache.trovaGustoPerNome(nomeGusto)
                                : null;
                        ordine = new OrdineCliente(codOrd, cli, gusto, pesoKg, dataRitiro);
                    }
                    ordine.setPrezzoTotale(prezzoTotale);
                    ordine.setDescrizioneDettagliata(descPulita);
                    ordine.setStato(stato);
                    cache.salvaOrdine(ordine);
                }
            }
        } catch (FrostlyException | SQLException ignored) {
        }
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
