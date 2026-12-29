package control.applicativo;

import bean.RichiestaGustoBean;
import dao.DAOFactory;
import dao.IngredienteDAO;
import dao.NotificaDAO;
import dao.RichiestaGustoDAO;
import dao.UtenteDAO;
import frostly.exception.DatiNonValidiException;
import frostly.exception.FrostlyException;
import frostly.exception.RisorsaNonTrovataException;
import java.util.ArrayList;
import java.util.List;
import model.Cliente;
import model.Ingrediente;
import model.Observer;
import model.RichiestaGustoPersonalizzato;

/**
 * Controller applicativo STATELESS per il Caso d'Uso UC3:
 * Richiesta Gusto Personalizzato da parte del Cliente e valutazione/produzione
 * da parte del Maestro Gelataio.
 * Collega i ConcreteObserver specializzati (sottoclassi di {@link AbstractNotificaRichiestaObserver})
 * al ConcreteSubject (RichiestaGustoPersonalizzato) sfruttando il polimorfismo del pattern GoF Observer.
 */
public class RichiestaGustoControl {

    private final RichiestaGustoDAO richiestaGustoDAO;
    private final IngredienteDAO ingredienteDAO;
    private final UtenteDAO utenteDAO;
    private final NotificaDAO notificaDAO;

    public RichiestaGustoControl() {
        this(DAOFactory.getRichiestaGustoDAO(), DAOFactory.getIngredienteDAO(), DAOFactory.getUtenteDAO(), DAOFactory.getNotificaDAO());
    }

    public RichiestaGustoControl(RichiestaGustoDAO richiestaGustoDAO, IngredienteDAO ingredienteDAO, UtenteDAO utenteDAO, NotificaDAO notificaDAO) {
        this.richiestaGustoDAO = richiestaGustoDAO;
        this.ingredienteDAO = ingredienteDAO;
        this.utenteDAO = utenteDAO;
        this.notificaDAO = notificaDAO;
    }

    public RichiestaGustoBean inviaRichiestaGusto(RichiestaGustoBean beanInput) throws FrostlyException {
        List<RichiestaGustoPersonalizzato> esistenti = richiestaGustoDAO.caricaTutteRichiesteGusto();
        Cliente cliente = utenteDAO.trovaClientePerEmail(beanInput.getEmailCliente());
        Ingrediente ingrediente = ingredienteDAO.trovaIngredientePerNome(beanInput.getNomeIngredientePrincipale());

        if (cliente == null) {
            throw new RisorsaNonTrovataException("Cliente non trovato: " + beanInput.getEmailCliente());
        }
        if (ingrediente == null) {
            throw new RisorsaNonTrovataException("Ingrediente non presente in catalogo: " + beanInput.getNomeIngredientePrincipale());
        }

        String nuovoCodice = String.format("REQ-%02d", esistenti.size() + 1);
        RichiestaGustoPersonalizzato nuovaRichiesta = new RichiestaGustoPersonalizzato(
                nuovoCodice,
                cliente,
                beanInput.getNomeGustoProposto(),
                ingrediente,
                beanInput.getQuantitaRichiestaKg(),
                beanInput.getDataRitiroDesiderata(),
                beanInput.getNoteCliente() != null ? beanInput.getNoteCliente() : "");

        Observer observer = new NotificaNuovaRichiestaObserver(nuovaRichiesta, notificaDAO, getEmailMaestro());
        nuovaRichiesta.attach(observer);
        try {
            richiestaGustoDAO.salvaRichiestaGusto(nuovaRichiesta);
            nuovaRichiesta.registraInvio();
        } finally {
            nuovaRichiesta.detach(observer);
        }

        return convertiInBean(nuovaRichiesta);
    }

    public RichiestaGustoBean approvaRichiestaGusto(String codiceRichiesta, String messaggioPerCliente)
            throws FrostlyException {
        RichiestaGustoPersonalizzato richiesta = trovaRichiestaEntity(codiceRichiesta);

        Ingrediente ing = richiesta.getIngredientePrincipale();
        double fabbisogno = Math.round(richiesta.getQuantitaRichiestaKg() * 0.6 * 100.0) / 100.0;

        // Consuma la quantita' dall'Entity Ingrediente (puo' lanciare IngredienteEsauritoException!)
        ing.consuma(fabbisogno);

        Observer notificaCliente = new NotificaApprovazioneRichiestaObserver(richiesta, notificaDAO);
        Observer allertaMagazzino = new AllertaMagazzinoSottoSogliaObserver(richiesta, notificaDAO, getEmailMaestro());
        richiesta.attach(notificaCliente);
        richiesta.attach(allertaMagazzino);
        try {
            richiesta.approva(messaggioPerCliente);
            ingredienteDAO.aggiornaIngrediente(ing);
            richiestaGustoDAO.salvaRichiestaGusto(richiesta);
        } finally {
            richiesta.detach(allertaMagazzino);
            richiesta.detach(notificaCliente);
        }

        return convertiInBean(richiesta);
    }

    public RichiestaGustoBean approvaConRifornimentoUrgente(String codiceRichiesta, String nuovaDataStimata)
            throws FrostlyException {
        return approvaConRifornimentoUrgente(
                codiceRichiesta, MagazzinoControl.QUANTITA_RIFORNIMENTO_URGENTE, nuovaDataStimata);
    }

    public RichiestaGustoBean approvaConRifornimentoUrgente(String codiceRichiesta, double quantitaRifornimento,
                                                            String nuovaDataStimata) throws FrostlyException {
        RichiestaGustoPersonalizzato richiesta = trovaRichiestaEntity(codiceRichiesta);

        Ingrediente ing = richiesta.getIngredientePrincipale();
        ing.rifornisci(quantitaRifornimento);
        double fabbisogno = Math.round(richiesta.getQuantitaRichiestaKg() * 0.6 * 100.0) / 100.0;
        ing.consuma(fabbisogno);

        String nota = "Approvato dopo rifornimento urgente ingrediente. Pronto per: " + nuovaDataStimata;
        Observer notificaCliente = new NotificaApprovazioneRichiestaObserver(richiesta, notificaDAO);
        richiesta.attach(notificaCliente);
        try {
            richiesta.approva(nota);
            ingredienteDAO.aggiornaIngrediente(ing);
            richiestaGustoDAO.salvaRichiestaGusto(richiesta);
        } finally {
            richiesta.detach(notificaCliente);
        }

        return convertiInBean(richiesta);
    }

    public RichiestaGustoBean rifiutaRichiestaGusto(String codiceRichiesta, String motivoRifiuto)
            throws FrostlyException {
        RichiestaGustoPersonalizzato richiesta = trovaRichiestaEntity(codiceRichiesta);

        Observer notificaCliente = new NotificaRifiutoRichiestaObserver(richiesta, notificaDAO);
        richiesta.attach(notificaCliente);
        try {
            richiesta.rifiuta(motivoRifiuto);
            richiestaGustoDAO.salvaRichiestaGusto(richiesta);
        } finally {
            richiesta.detach(notificaCliente);
        }

        return convertiInBean(richiesta);
    }

    private String getEmailMaestro() {
        return utenteDAO.getMaestroGelataio().getEmail();
    }

    public List<RichiestaGustoBean> visualizzaTutteRichieste() {
        List<RichiestaGustoBean> risultato = new ArrayList<>();
        for (RichiestaGustoPersonalizzato r : richiestaGustoDAO.caricaTutteRichiesteGusto()) {
            risultato.add(convertiInBean(r));
        }
        return risultato;
    }

    public List<RichiestaGustoBean> visualizzaRichiesteCliente(String emailCliente) {
        List<RichiestaGustoBean> risultato = new ArrayList<>();
        for (RichiestaGustoPersonalizzato r : richiestaGustoDAO.caricaTutteRichiesteGusto()) {
            if (r.getCliente().getEmail().equalsIgnoreCase(emailCliente)) {
                risultato.add(convertiInBean(r));
            }
        }
        return risultato;
    }

    private RichiestaGustoPersonalizzato trovaRichiestaEntity(String codiceRichiesta) throws RisorsaNonTrovataException {
        for (RichiestaGustoPersonalizzato r : richiestaGustoDAO.caricaTutteRichiesteGusto()) {
            if (r.getCodiceRichiesta().equalsIgnoreCase(codiceRichiesta)) {
                return r;
            }
        }
        throw new RisorsaNonTrovataException("Richiesta gusto non trovata: " + codiceRichiesta);
    }

    private RichiestaGustoBean convertiInBean(RichiestaGustoPersonalizzato r) {
        RichiestaGustoBean b = new RichiestaGustoBean();
        try {
            b.setCodiceRichiesta(r.getCodiceRichiesta());
            b.setEmailCliente(r.getCliente().getEmail());
            b.setNomeCliente(r.getCliente().getNome() + " " + r.getCliente().getCognome());
            b.setNomeGustoProposto(r.getNomeGustoProposto());
            b.setNomeIngredientePrincipale(r.getIngredientePrincipale().getNome());
            b.setQuantitaRichiestaKg(r.getQuantitaRichiestaKg());
            b.setDataRitiroDesiderata(r.getDataRitiroDesiderata());
            b.setNoteCliente(r.getNoteCliente());
            b.setStato(r.getStato().name());
            b.setRispostaMaestro(r.getRispostaMaestro());
        } catch (DatiNonValidiException ignored) {
            // I dati provengono da un'entita' gia' validata in persistenza
        }
        return b;
    }
}
