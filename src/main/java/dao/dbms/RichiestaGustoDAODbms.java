package dao.dbms;

import dao.ArchivioMemoria;
import dao.ConnectionManager;
import dao.DAOFactory;
import dao.IngredienteDAO;
import dao.RichiestaGustoDAO;
import dao.UtenteDAO;
import frostly.exception.FrostlyException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import model.Cliente;
import model.Ingrediente;
import model.RichiestaGustoPersonalizzato;
import model.StatoRichiesta;

/**
 * Implementazione DBMS di RichiestaGustoDAO.
 */
public class RichiestaGustoDAODbms implements RichiestaGustoDAO {

    private final ArchivioMemoria cache = ArchivioMemoria.getJdbcCacheInstance();

    @Override
    public List<RichiestaGustoPersonalizzato> caricaTutteRichiesteGusto() {
        sincronizzaRichiesteGustoDaDatabase();
        return cache.getRichiesteGusto();
    }

    @Override
    public void salvaRichiestaGusto(RichiestaGustoPersonalizzato richiesta) {
        try {
            Connection conn = ConnectionManager.getInstance().getConnection();
            String del = "DELETE FROM richieste_gusto WHERE codice_richiesta = ?";
            String ins = "INSERT INTO richieste_gusto (codice_richiesta, email_cliente, nome_gusto, ingrediente_principale, quantita_kg, data_ritiro, note_cliente, stato, risposta_maestro) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement dStmt = conn.prepareStatement(del);
                 PreparedStatement iStmt = conn.prepareStatement(ins)) {
                dStmt.setString(1, richiesta.getCodiceRichiesta());
                dStmt.executeUpdate();

                iStmt.setString(1, richiesta.getCodiceRichiesta());
                iStmt.setString(2, richiesta.getCliente() != null ? richiesta.getCliente().getEmail() : "");
                iStmt.setString(3, richiesta.getNomeGustoProposto());
                iStmt.setString(4, richiesta.getIngredientePrincipale() != null ? richiesta.getIngredientePrincipale().getNome() : "");
                iStmt.setDouble(5, richiesta.getQuantitaRichiestaKg());
                iStmt.setString(6, richiesta.getDataRitiroDesiderata());
                iStmt.setString(7, richiesta.getNoteCliente() != null ? richiesta.getNoteCliente() : "");
                iStmt.setString(8, richiesta.getStato() != null ? richiesta.getStato().name() : "IN_ATTESA");
                iStmt.setString(9, richiesta.getRispostaMaestro() != null ? richiesta.getRispostaMaestro() : "");
                iStmt.executeUpdate();
            }
            cache.salvaRichiestaGusto(richiesta);
        } catch (FrostlyException | SQLException ignored) {
        }
    }

    private void sincronizzaRichiesteGustoDaDatabase() {
        String sql = "SELECT codice_richiesta, email_cliente, nome_gusto, ingrediente_principale, quantita_kg, data_ritiro, note_cliente, stato, risposta_maestro FROM richieste_gusto";
        try {
            UtenteDAO utenteDAO = DAOFactory.getUtenteDAO();
            List<Cliente> tuttiClienti = utenteDAO.caricaTuttiClienti();
            IngredienteDAO ingredienteDAO = DAOFactory.getIngredienteDAO();
            List<Ingrediente> tuttiIngredienti = ingredienteDAO.caricaTuttiIngredienti();

            Connection conn = ConnectionManager.getInstance().getConnection();
            try (PreparedStatement stmt = conn.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String codRich = rs.getString("codice_richiesta");
                    RichiestaGustoPersonalizzato req = cache.trovaRichiestaGustoPerCodice(codRich);
                    if (req == null) {
                        String emailCliente = rs.getString("email_cliente");
                        Cliente cli = trovaClientePerEmail(tuttiClienti, emailCliente);
                        if (cli == null) {
                            cli = new Cliente("Cliente", emailCliente, emailCliente, "");
                        }
                        String nomeIngr = rs.getString("ingrediente_principale");
                        Ingrediente ing = trovaIngredientePerNome(tuttiIngredienti, nomeIngr);
                        if (ing == null) {
                            String nomeValido = "Ingrediente Speciale";
                            if (nomeIngr != null) {
                                nomeValido = nomeIngr;
                            }
                            ing = new Ingrediente(nomeValido, 10.0, 2.0, "Kg");
                        }
                        String note = rs.getString("note_cliente");
                        String notePulite = "";
                        if (note != null) {
                            notePulite = note;
                        }
                        req = new RichiestaGustoPersonalizzato(
                                codRich,
                                cli,
                                rs.getString("nome_gusto"),
                                ing,
                                rs.getDouble("quantita_kg"),
                                rs.getString("data_ritiro"),
                                notePulite);
                    }
                    String risp = rs.getString("risposta_maestro");
                    String rispPulita = "";
                    if (risp != null) {
                        rispPulita = risp;
                    }
                    req.setStato(parseStato(rs.getString("stato")));
                    req.setRispostaMaestro(rispPulita);
                    cache.salvaRichiestaGusto(req);
                }
            }
        } catch (FrostlyException | SQLException ignored) {
            // Mantiene i dati della cache se la sincronizzazione non riesce.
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

    private Ingrediente trovaIngredientePerNome(List<Ingrediente> ingredienti, String nome) {
        if (nome == null) {
            return null;
        }
        for (Ingrediente ing : ingredienti) {
            if (nome.equalsIgnoreCase(ing.getNome())) {
                return ing;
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
