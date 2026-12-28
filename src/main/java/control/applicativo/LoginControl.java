package control.applicativo;

import bean.LoginBean;
import dao.DAOFactory;
import dao.UtenteDAO;
import frostly.exception.CredenzialiErrateException;
import frostly.exception.DatiNonValidiException;
import frostly.exception.FrostlyException;
import java.util.List;
import model.Cliente;
import model.Dipendente;
import model.MaestroGelataio;
import model.Utente;
import util.SessionManager;

/**
 * Controller applicativo (ruolo Control in BCE) dedicato esclusivamente a:
 * - autenticazione utenti (Sign In) con blocco degli account dipendente disattivati;
 * - registrazione pubblica di nuovi clienti (Sign Up).
 *
 * Utilizza:
 * - l'interfaccia {@link UtenteDAO} (DAO Pattern), ottenuta tramite Simple Factory {@link DAOFactory};
 * - il Singleton GoF {@link SessionManager} per registrare la sessione attiva;
 * - la Dependency Injection tramite costruttore per facilitare testing e manutenibilita'.
 *
 * Le operazioni di amministrazione dei dipendenti e gestione notifiche sono delegate
 * rispettivamente a {@link GestioneDipendentiApplicativo} e {@link NotificaControl} (principio SRP).
 */
public class LoginControl {

    public static final String RUOLO_MAESTRO = "MAESTRO_GELATAIO";
    public static final String RUOLO_DIPENDENTE = "DIPENDENTE";
    public static final String RUOLO_CLIENTE = "CLIENTE";

    private final UtenteDAO utenteDAO;

    public LoginControl() {
        this(DAOFactory.getUtenteDAO());
    }

    public LoginControl(UtenteDAO utenteDAO) {
        this.utenteDAO = utenteDAO;
    }

    public LoginBean autenticaUtente(LoginBean credenzialiBean) throws CredenzialiErrateException {
        if (credenzialiBean == null) {
            throw new CredenzialiErrateException("Credenziali mancanti: inserire email e password.");
        }
        String email = credenzialiBean.getEmail();
        String password = credenzialiBean.getPassword();
        if (email == null || password == null) {
            throw new CredenzialiErrateException("Credenziali incomplete: inserire email e password.");
        }

        MaestroGelataio maestro = utenteDAO.getMaestroGelataio();
        if (maestro != null && maestro.autenticati(email, password)) {
            return completaAutenticazione(credenzialiBean, maestro, RUOLO_MAESTRO);
        }

        List<Dipendente> dipendenti = utenteDAO.caricaTuttiDipendenti();
        for (Dipendente dipendente : dipendenti) {
            if (dipendente.autenticati(email, password)) {
                if (!dipendente.isAttivo()) {
                    throw new CredenzialiErrateException(
                            "Account dipendente disattivato: contattare il Maestro Gelataio.");
                }
                return completaAutenticazione(credenzialiBean, dipendente, RUOLO_DIPENDENTE);
            }
        }

        List<Cliente> clienti = utenteDAO.caricaTuttiClienti();
        for (Cliente cliente : clienti) {
            if (cliente.autenticati(email, password)) {
                return completaAutenticazione(credenzialiBean, cliente, RUOLO_CLIENTE);
            }
        }

        throw new CredenzialiErrateException("Credenziali errate: nessun utente trovato con questa email/password.");
    }

    /**
     * Registrazione pubblica (Sign Up): crea SEMPRE un profilo CLIENTE, qualunque ruolo sia indicato nel bean.
     * I profili dipendente possono essere creati solo dal Maestro tramite {@link GestioneDipendentiApplicativo}.
     */
    public LoginBean registraUtente(LoginBean registrazioneBean) throws FrostlyException {
        if (registrazioneBean == null) {
            throw new DatiNonValidiException("Dati di registrazione mancanti.");
        }
        String nome = registrazioneBean.getNome();
        String cognome = registrazioneBean.getCognome();
        String email = registrazioneBean.getEmail();
        String password = registrazioneBean.getPassword();
        String confermaPassword = registrazioneBean.getConfermaPassword();

        if (nome == null || nome.trim().length() < 2) {
            throw new DatiNonValidiException("Nome non valido: inserire almeno 2 caratteri.");
        }
        if (cognome == null || cognome.trim().length() < 2) {
            throw new DatiNonValidiException("Cognome non valido: inserire almeno 2 caratteri.");
        }
        if (!LoginBean.isEmailValida(email)) {
            throw new DatiNonValidiException(
                    "Email non valida: inserire un indirizzo reale (es. nome@dominio.it).");
        }
        LoginBean.validaPasswordRegistrazione(password);
        if (confermaPassword != null && !password.equals(confermaPassword)) {
            throw new DatiNonValidiException("Le due password non coincidono: reinserisci la stessa password.");
        }

        String nomePulito = nome.trim();
        String cognomePulito = cognome.trim();
        String emailPulita = email.trim();

        utenteDAO.registraNuovoUtente(nomePulito, cognomePulito, emailPulita, password, RUOLO_CLIENTE);

        String nomeCompleto = nomePulito + " " + cognomePulito;
        registrazioneBean.setNomeCompleto(nomeCompleto);
        registrazioneBean.setRuoloAutenticato(RUOLO_CLIENTE);
        return registrazioneBean;
    }

    private LoginBean completaAutenticazione(LoginBean credenzialiBean, Utente utente, String ruolo) {
        String nomeCompleto = utente.getNome() + " " + utente.getCognome();
        credenzialiBean.setRuoloAutenticato(ruolo);
        credenzialiBean.setNomeCompleto(nomeCompleto);

        SessionManager sessione = SessionManager.getInstance();
        sessione.impostaSessione(credenzialiBean.getEmail(), ruolo, nomeCompleto);
        return credenzialiBean;
    }
}
