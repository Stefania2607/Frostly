package control.applicativo;

import bean.NotificaBean;
import dao.DAOFactory;
import dao.NotificaDAO;
import frostly.exception.DatiNonValidiException;
import frostly.exception.FrostlyException;
import frostly.exception.OperazioneNonAutorizzataException;
import java.util.ArrayList;
import java.util.List;
import model.Notifica;
import util.SessionManager;

/**
 * Controller applicativo (ruolo Control in BCE) dedicato alla lettura
 * e all'eliminazione delle notifiche personali degli utenti.
 *
 * Verifica tramite il Singleton GoF {@link SessionManager} che l'utente sia autenticato
 * e che possa accedere o rimuovere esclusivamente le proprie notifiche.
 */
public class NotificaControl {

    private final NotificaDAO notificaDAO;

    public NotificaControl() {
        this(DAOFactory.getNotificaDAO());
    }

    public NotificaControl(NotificaDAO notificaDAO) {
        this.notificaDAO = notificaDAO;
    }

    public List<NotificaBean> recuperaNotificheUtente(String emailUtente) throws FrostlyException {
        String emailAutorizzata = verificaAutorizzazioneNotifiche(emailUtente);
        List<Notifica> notificheEntity = notificaDAO.caricaNotifichePerUtente(emailAutorizzata);

        List<NotificaBean> risultato = new ArrayList<>();
        for (Notifica notifica : notificheEntity) {
            NotificaBean bean = new NotificaBean(
                    notifica.getTitolo(),
                    notifica.getMessaggio(),
                    notifica.getTimestamp());
            risultato.add(bean);
        }
        return risultato;
    }

    public void eliminaNotificaUtente(String emailUtente, NotificaBean notifica) throws FrostlyException {
        String emailAutorizzata = verificaAutorizzazioneNotifiche(emailUtente);
        if (notifica == null || notifica.getTitolo() == null || notifica.getTitolo().trim().isEmpty()) {
            throw new DatiNonValidiException("Seleziona una notifica valida da eliminare.");
        }
        notificaDAO.eliminaNotifica(emailAutorizzata, notifica.getTitolo(), notifica.getTimestamp());
    }

    private String verificaAutorizzazioneNotifiche(String emailRichiesta) throws FrostlyException {
        SessionManager sessione = SessionManager.getInstance();
        if (!sessione.isUtenteLoggato()) {
            throw new OperazioneNonAutorizzataException(
                    "Accesso negato: effettuare il login per accedere alle notifiche.");
        }
        if (emailRichiesta == null || emailRichiesta.trim().isEmpty()) {
            throw new DatiNonValidiException("Email destinatario non valida.");
        }
        String emailPulita = emailRichiesta.trim();
        String emailLoggata = sessione.getEmailUtenteLoggato();
        if (!emailPulita.equalsIgnoreCase(emailLoggata)) {
            throw new OperazioneNonAutorizzataException(
                    "Accesso negato: non puoi accedere o eliminare le notifiche di un altro utente.");
        }
        return emailPulita;
    }
}
