package control.applicativo;

import bean.ConfigurazioneNuovoDipendenteBean;
import bean.DipendenteBean;
import bean.LoginBean;
import dao.DAOFactory;
import dao.UtenteDAO;
import frostly.exception.DatiNonValidiException;
import frostly.exception.FrostlyException;
import frostly.exception.OperazioneNonAutorizzataException;
import frostly.exception.RisorsaNonTrovataException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import model.ConfigurazioneOreDipendente;
import model.Dipendente;
import model.DisponibilitaDipendente;
import model.MansioneDipendente;
import util.SessionManager;

/**
 * Controller applicativo (ruolo Control in BCE) dedicato alla gestione dei profili dipendente:
 * creazione con monte ore obbligatorio, modifica profilo, attivazione/disattivazione,
 * eliminazione e consultazione tramite Bean.
 *
 * Utilizza:
 * - l'interfaccia UtenteDAO, ottenuta tramite DAOFactory;
 * - il Singleton GoF SessionManager per verificare che l'utente sia il Maestro Gelataio;
 * - la Dependency Injection tramite costruttore per disaccoppiare controller e persistenza.
 */
public class GestioneDipendentiControl {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String ALFABETO_PASSWORD = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKMNPQRSTUVWXYZ23456789";

    private final UtenteDAO utenteDAO;

    public GestioneDipendentiControl() {
        this(DAOFactory.getUtenteDAO());
    }

    public GestioneDipendentiControl(UtenteDAO utenteDAO) {
        this.utenteDAO = utenteDAO;
    }

    /**
     * Genera una password casuale di 8 caratteri per un nuovo profilo dipendente.
     */
    public String generaPasswordSicura() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            int indice = SECURE_RANDOM.nextInt(ALFABETO_PASSWORD.length());
            sb.append(ALFABETO_PASSWORD.charAt(indice));
        }
        return sb.toString();
    }

    /**
     * Crea in modo atomico un nuovo profilo dipendente con monte ore obbligatorio e disponibilita'.
     * Non esistono overload senza configurazione ore, cosi' il vincolo non puo' essere aggirato.
     */
    public LoginBean creaProfiloDipendente(LoginBean dipendenteBean,
                                           ConfigurazioneNuovoDipendenteBean cfgBean) throws FrostlyException {
        verificaAutorizzazioneMaestro("Operazione non consentita: solo il Maestro puo' creare profili dipendente.");
        validaDatiAnagraficiDipendente(dipendenteBean);

        if (cfgBean == null) {
            throw new DatiNonValidiException("Configurazione ore del dipendente mancante.");
        }

        ConfigurazioneOreDipendente configurazioneOre;
        if (cfgBean.isIntervallo()) {
            configurazioneOre = ConfigurazioneOreDipendente.intervallo(cfgBean.getOreMin(), cfgBean.getOreMax());
        } else {
            configurazioneOre = ConfigurazioneOreDipendente.oreFisse(cfgBean.getOreFisse());
        }

        String dispSerializzata = cfgBean.getDisponibilitaSerializzata();
        DisponibilitaDipendente disponibilita;
        if (dispSerializzata != null && !dispSerializzata.isBlank()) {
            disponibilita = DisponibilitaDipendente.deserializza(dispSerializzata);
        } else {
            disponibilita = DisponibilitaDipendente.tuttoDisponibile();
        }

        Integer maxTurniSettimanali = cfgBean.getMaxTurniSettimanali();
        validaConfigurazioneOreELimiti(configurazioneOre, maxTurniSettimanali);

        String nomePulito = dipendenteBean.getNome().trim();
        String cognomePulito = dipendenteBean.getCognome().trim();
        String emailPulita = dipendenteBean.getEmail().trim();
        String password = dipendenteBean.getPassword();

        utenteDAO.registraDipendenteConConfigurazione(
                nomePulito,
                cognomePulito,
                emailPulita,
                password,
                configurazioneOre,
                disponibilita,
                null,
                Boolean.TRUE,
                maxTurniSettimanali);

        String nomeCompleto = nomePulito + " " + cognomePulito;
        dipendenteBean.setNomeCompleto(nomeCompleto);
        dipendenteBean.setRuoloAutenticato(LoginControl.RUOLO_DIPENDENTE);
        cfgBean.setEtichettaObiettivo(configurazioneOre.getEtichettaObiettivo());
        return dipendenteBean;
    }

    /**
     * Aggiorna monte ore, disponibilita', mansioni, stato attivo e limite turni di un dipendente esistente.
     */
    public void aggiornaProfiloDipendente(DipendenteBean dipendenteBean) throws FrostlyException {
        verificaAutorizzazioneMaestro(
                "Operazione non consentita: solo il Maestro puo' modificare i profili dipendente.");
        if (dipendenteBean == null) {
            throw new DatiNonValidiException("Dati del dipendente mancanti.");
        }

        Dipendente esistente = trovaDipendenteObbligatorio(dipendenteBean.getEmail());
        ConfigurazioneOreDipendente configurazioneOre = dipendenteBean.getConfigurazioneOre();
        Integer maxTurniSettimanali = dipendenteBean.getMaxTurniSettimanali();
        validaConfigurazioneOreELimiti(configurazioneOre, maxTurniSettimanali);

        DisponibilitaDipendente disponibilita = dipendenteBean.getDisponibilita();
        if (disponibilita == null) {
            disponibilita = DisponibilitaDipendente.tuttoDisponibile();
        }

        Set<MansioneDipendente> mansioni = dipendenteBean.getMansioni();
        if (mansioni == null || mansioni.isEmpty()) {
            mansioni = esistente.getMansioni();
        }

        utenteDAO.aggiornaConfigurazioneDipendente(
                esistente.getEmail(),
                configurazioneOre,
                disponibilita,
                mansioni,
                dipendenteBean.isAttivo(),
                maxTurniSettimanali);
    }

    /**
     * Disattiva o riattiva in sicurezza l'account di un dipendente preservando lo storico dei turni.
     */
    public void impostaStatoAttivoDipendente(String emailDipendente, boolean attivo) throws FrostlyException {
        verificaAutorizzazioneMaestro(
                "Operazione non consentita: solo il Maestro puo' modificare lo stato di un dipendente.");
        Dipendente esistente = trovaDipendenteObbligatorio(emailDipendente);

        utenteDAO.aggiornaConfigurazioneDipendente(
                esistente.getEmail(),
                esistente.getConfigurazioneOre(),
                esistente.getDisponibilita(),
                esistente.getMansioni(),
                attivo,
                esistente.getMaxTurniSettimanali());
    }

    /**
     * Elimina un account dipendente: operazione consentita esclusivamente al Maestro Gelataio.
     */
    public void eliminaProfiloDipendente(String emailDipendente) throws FrostlyException {
        verificaAutorizzazioneMaestro(
                "Operazione non consentita: solo il Maestro puo' eliminare profili dipendente.");
        Dipendente esistente = trovaDipendenteObbligatorio(emailDipendente);
        utenteDAO.eliminaDipendente(esistente.getEmail());
    }

    public DipendenteBean trovaDipendenteBeanPerEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }
        Dipendente dipendente = utenteDAO.trovaDipendentePerEmail(email.trim());
        return convertiInDipendenteBean(dipendente);
    }

    public List<DipendenteBean> caricaTuttiDipendentiBean() {
        List<Dipendente> dipendenti = utenteDAO.caricaTuttiDipendenti();
        List<DipendenteBean> risultato = new ArrayList<>();
        for (Dipendente dipendente : dipendenti) {
            DipendenteBean bean = convertiInDipendenteBean(dipendente);
            if (bean != null) {
                risultato.add(bean);
            }
        }
        return risultato;
    }

    /**
     * Restituisce un riepilogo testuale di tutti i dipendenti con monte ore e disponibilita'.
     */
    public List<String> elencoDipendenti() {
        List<Dipendente> dipendenti = utenteDAO.caricaTuttiDipendenti();
        List<String> risultato = new ArrayList<>();
        for (Dipendente dipendente : dipendenti) {
            ConfigurazioneOreDipendente cfgOre = dipendente.getConfigurazioneOre();
            String descrizioneOre;
            if (cfgOre.isConfigurato()) {
                descrizioneOre = "Monte ore: " + cfgOre.getEtichettaObiettivo();
            } else {
                descrizioneOre = "⚠ Configurazione richiesta";
            }

            DisponibilitaDipendente disponibilita = dipendente.getDisponibilita();
            String riepilogoDisp = disponibilita.getRiepilogoSintetico();
            String riga = dipendente.getNome() + " " + dipendente.getCognome()
                    + " | " + dipendente.getEmail()
                    + " | " + descrizioneOre
                    + " | " + riepilogoDisp;
            risultato.add(riga);
        }
        return risultato;
    }

    public List<String> getEmailTuttiDipendenti() {
        List<String> emails = new ArrayList<>();
        for (Dipendente dipendente : utenteDAO.caricaTuttiDipendenti()) {
            emails.add(dipendente.getEmail());
        }
        return emails;
    }

    public List<String> getDipendentiFormattati() {
        List<String> risultato = new ArrayList<>();
        for (Dipendente dipendente : utenteDAO.caricaTuttiDipendenti()) {
            risultato.add(dipendente.getNome() + " " + dipendente.getCognome() + " | " + dipendente.getEmail());
        }
        return risultato;
    }

    private void verificaAutorizzazioneMaestro(String messaggioErrore) throws OperazioneNonAutorizzataException {
        SessionManager sessione = SessionManager.getInstance();
        String ruoloLoggato = sessione.getRuoloUtenteLoggato();
        if (!LoginControl.RUOLO_MAESTRO.equals(ruoloLoggato)) {
            throw new OperazioneNonAutorizzataException(messaggioErrore);
        }
    }

    private void validaDatiAnagraficiDipendente(LoginBean dipendenteBean) throws DatiNonValidiException {
        if (dipendenteBean == null) {
            throw new DatiNonValidiException("Dati anagrafici del dipendente mancanti.");
        }
        String nome = dipendenteBean.getNome();
        String cognome = dipendenteBean.getCognome();
        String email = dipendenteBean.getEmail();
        String password = dipendenteBean.getPassword();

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
        if (password == null || password.trim().length() < 4) {
            throw new DatiNonValidiException("Password non valida: inserire almeno 4 caratteri.");
        }
    }

    private void validaConfigurazioneOreELimiti(ConfigurazioneOreDipendente configurazioneOre,
                                                Integer maxTurniSettimanali) throws DatiNonValidiException {
        if (configurazioneOre == null || !configurazioneOre.isConfigurato()) {
            throw new DatiNonValidiException(
                    "Il monte ore settimanale e' obbligatorio: imposta ore fisse o un intervallo valido.");
        }
        if (maxTurniSettimanali != null && maxTurniSettimanali <= 0) {
            throw new DatiNonValidiException(
                    "Il limite massimo di turni settimanali deve essere un numero intero positivo.");
        }
    }

    private Dipendente trovaDipendenteObbligatorio(String emailDipendente) throws FrostlyException {
        if (emailDipendente == null || emailDipendente.trim().isEmpty()) {
            throw new DatiNonValidiException("Seleziona un dipendente valido.");
        }
        String emailPulita = emailDipendente.trim();
        Dipendente esistente = utenteDAO.trovaDipendentePerEmail(emailPulita);
        if (esistente == null) {
            throw new RisorsaNonTrovataException("Nessun dipendente trovato con l'email: " + emailPulita);
        }
        return esistente;
    }

    private DipendenteBean convertiInDipendenteBean(Dipendente dipendente) {
        if (dipendente == null) {
            return null;
        }
        return new DipendenteBean(
                dipendente.getNome(),
                dipendente.getCognome(),
                dipendente.getEmail(),
                dipendente.isAttivo(),
                dipendente.getMaxTurniSettimanali(),
                dipendente.getConfigurazioneOre(),
                dipendente.getDisponibilita(),
                dipendente.getMansioni());
    }
}
