package dao.dbms;

import dao.ArchivioMemoria;
import dao.ConnectionManager;
import dao.NotificaDAO;
import frostly.exception.FrostlyException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import model.Notifica;

/**
 * Implementazione DBMS di NotificaDAO.
 */
public class NotificaDAODbms implements NotificaDAO {

    private final ArchivioMemoria cache = ArchivioMemoria.getJdbcCacheInstance();

    @Override
    public List<Notifica> caricaNotifichePerUtente(String emailDestinatario) {
        sincronizzaNotificheDaDatabase();
        return cache.caricaNotifichePerUtente(emailDestinatario);
    }

    @Override
    public void inviaNotifica(Notifica notifica) {
        try {
            Connection conn = ConnectionManager.getInstance().getConnection();
            String ins = "INSERT INTO notifiche_utenti (email_destinatario, titolo, messaggio, timestamp_notifica) VALUES (?, ?, ?, ?)";
            try (PreparedStatement iStmt = conn.prepareStatement(ins)) {
                iStmt.setString(1, notifica.getEmailDestinatario());
                iStmt.setString(2, notifica.getTitolo());
                iStmt.setString(3, notifica.getMessaggio());
                iStmt.setString(4, notifica.getTimestamp());
                iStmt.executeUpdate();
            }
            cache.inviaNotifica(notifica);
        } catch (FrostlyException | SQLException ignored) {
        }
    }

    @Override
    public void eliminaNotifica(String emailDestinatario, String titolo, String timestamp) {
        try {
            Connection conn = ConnectionManager.getInstance().getConnection();
            String del = "DELETE FROM notifiche_utenti WHERE email_destinatario = ? AND titolo = ? AND timestamp_notifica = ?";
            try (PreparedStatement dStmt = conn.prepareStatement(del)) {
                dStmt.setString(1, emailDestinatario);
                dStmt.setString(2, titolo);
                dStmt.setString(3, timestamp != null ? timestamp : "");
                dStmt.executeUpdate();
            }
            cache.eliminaNotifica(emailDestinatario, titolo, timestamp);
        } catch (FrostlyException | SQLException ignored) {
        }
    }

    private void sincronizzaNotificheDaDatabase() {
        String sql = "SELECT email_destinatario, titolo, messaggio, timestamp_notifica FROM notifiche_utenti";
        try {
            Connection conn = ConnectionManager.getInstance().getConnection();
            try (PreparedStatement stmt = conn.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Notifica n = new Notifica(
                            rs.getString("email_destinatario"),
                            rs.getString("titolo"),
                            rs.getString("messaggio"),
                            rs.getString("timestamp_notifica"));
                    cache.aggiungiNotificaSeAssente(n);
                }
            }
        } catch (FrostlyException | SQLException ignored) {
        }
    }
}
