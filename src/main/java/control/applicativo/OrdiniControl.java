package control.applicativo;

import bean.CarrelloBean;
import bean.DatiConsegnaBean;
import bean.EsitoPagamentoBean;
import bean.GustoBean;
import bean.OrdineBean;
import bean.RegoleVaschettaBean;
import bean.RiepilogoOrdiniStaffBean;
import bean.ScontrinoBean;
import bean.VaschettaItemBean;
import dao.DAOFactory;
import dao.GustoDAO;
import dao.IngredienteDAO;
import dao.NotificaDAO;
import dao.OrdineDAO;
import dao.UtenteDAO;
import frostly.exception.DatiNonValidiException;
import frostly.exception.FrostlyException;
import frostly.exception.OperazioneNonAutorizzataException;
import frostly.exception.RisorsaNonTrovataException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import model.Cliente;
import model.ConGranellaBronteDecorator;
import model.ConPannaMontataDecorator;
import model.Dipendente;
import model.Gusto;
import model.MaestroGelataio;
import model.Notifica;
import model.OrdineCliente;
import model.StatoRichiesta;
import model.VaschettaBase;
import model.VaschettaComponent;
import model.VaschettaOrdinata;
import util.SessionManager;

/**
 * Controller applicativo STATELESS dedicato al ciclo di vita degli ordini dei clienti:
 * composizione vaschette, applicazione Decorator GoF, finalizzazione del checkout,
 * conferma/disdetta e coordinamento della movimentazione scorte tramite {@link MagazzinoControl}.
 *
 * La messaggistica sugli ordini e' gestita da {@link ChatOrdineControl}.
 * L'orario di approvazione e' persistito tramite {@link OrdineDAO} senza stato statico mutabile.
 */
public class OrdiniControl {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter TRX_DATETIME_FMT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final DateTimeFormatter FMT_DATA_IT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Pattern PATTERN_TRX_DATETIME = Pattern.compile("TRX-(\\d{8}-\\d{6})");
    private static final Pattern PATTERN_TRX_DATA = Pattern.compile("TRX-(\\d{8})-");
    private static final Pattern PATTERN_DATA_IT = Pattern.compile("(\\d{2}/\\d{2}/\\d{4})");

    public static final long MINUTI_PREPARAZIONE = 4;
    public static final long MINUTI_CONSEGNA = 10;

    private final OrdineDAO ordineDAO;
    private final GustoDAO gustoDAO;
    private final UtenteDAO utenteDAO;
    private final NotificaDAO notificaDAO;
    private final MagazzinoControl magazzinoControl;

    public OrdiniControl() {
        this(DAOFactory.getOrdineDAO(), DAOFactory.getGustoDAO(), DAOFactory.getUtenteDAO(),
                DAOFactory.getNotificaDAO(), new MagazzinoControl());
    }

    public OrdiniControl(OrdineDAO ordineDAO, GustoDAO gustoDAO, UtenteDAO utenteDAO, NotificaDAO notificaDAO) {
        this(ordineDAO, gustoDAO, utenteDAO, notificaDAO,
                new MagazzinoControl(DAOFactory.getIngredienteDAO(), gustoDAO));
    }

    public OrdiniControl(OrdineDAO ordineDAO, GustoDAO gustoDAO, UtenteDAO utenteDAO,
                         NotificaDAO notificaDAO, IngredienteDAO ingredienteDAO) {
        this(ordineDAO, gustoDAO, utenteDAO, notificaDAO,
                new MagazzinoControl(ingredienteDAO, gustoDAO));
    }

    public OrdiniControl(OrdineDAO ordineDAO, GustoDAO gustoDAO, UtenteDAO utenteDAO,
                         NotificaDAO notificaDAO, MagazzinoControl magazzinoControl) {
        this.ordineDAO = ordineDAO;
        this.gustoDAO = gustoDAO;
        this.utenteDAO = utenteDAO;
        this.notificaDAO = notificaDAO;
        this.magazzinoControl = magazzinoControl;
    }

    public static RegoleVaschettaBean ottieniRegoleVaschetta() {
        RegoleVaschettaBean b = new RegoleVaschettaBean();
        b.setMaxGusti350g(VaschettaBase.MAX_GUSTI_350G);
        b.setMaxGusti500g(VaschettaBase.MAX_GUSTI_500G);
        b.setMaxGusti750g(VaschettaBase.MAX_GUSTI_750G);
        b.setMaxGusti1000g(VaschettaBase.MAX_GUSTI_1000G);
        b.setPeso350g(0.35);
        b.setPeso500g(VaschettaBase.PESO_500G);
        b.setPeso750g(0.75);
        b.setPeso1000g(1.00);
        b.setPrezzoSolaPannaAlKg(VaschettaBase.PREZZO_SOLA_PANNA_AL_KG);
        b.setSupplementoPanna(ConPannaMontataDecorator.SUPPLEMENTO_PANNA);
        b.setSupplementoGranella(ConGranellaBronteDecorator.SUPPLEMENTO_GRANELLA);
        return b;
    }

    /**
     * Calcola in modo puro e stateless la fase di consegna a partire dai dati dell'ordine.
     * Usa in via prioritaria {@code dataApprovazione} persistita dal DAO; solo per gli ordini
     * storici privi di dataApprovazione effettua fallback sul timestamp della transazione online.
     */
    public static String calcolaFaseConsegna(OrdineBean item) {
        if (item == null || item.getStato() == null) {
            return "IN_ATTESA";
        }
        if (!"APPROVATA".equalsIgnoreCase(item.getStato())) {
            return item.getStato();
        }
        String raw = item.getDataRitiro() != null ? item.getDataRitiro() : "";
        String rawLower = raw.toLowerCase(Locale.ROOT);
        boolean isAsporto = rawLower.contains("banco") || rawLower.contains("ritiro in gelateria");

        LocalDateTime inizio = item.getDataApprovazione();
        if (inizio == null) {
            inizio = estraiDataTransazioneLegacy(raw);
        }
        if (inizio == null) {
            if (isAsporto) {
                return "RITIRATO";
            }
            return "CONSEGNATO";
        }

        long minutiTrascorsi = Math.max(0, Duration.between(
                inizio.atZone(ZoneId.systemDefault()),
                ZonedDateTime.now()).toMinutes());
        if (minutiTrascorsi < MINUTI_PREPARAZIONE) {
            return "IN_PREPARAZIONE";
        }
        if (minutiTrascorsi < MINUTI_PREPARAZIONE + MINUTI_CONSEGNA) {
            if (isAsporto) {
                return "PRONTO_AL_BANCO";
            }
            return "IN_CONSEGNA";
        }
        if (isAsporto) {
            return "RITIRATO";
        }
        return "CONSEGNATO";
    }

    /**
     * Recupera l'ordine aggiornato dal DAO (incluso {@code dataApprovazione}) e ne calcola la fase.
     */
    public String calcolaFaseConsegnaPerCodice(String codiceOrdine) {
        OrdineBean item = trovaOrdinePerCodice(codiceOrdine);
        return calcolaFaseConsegna(item);
    }

    private static LocalDateTime estraiDataTransazioneLegacy(String raw) {
        Matcher m = PATTERN_TRX_DATETIME.matcher(raw);
        if (!m.find()) {
            return null;
        }
        try {
            return LocalDateTime.parse(m.group(1), TRX_DATETIME_FMT);
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * Verifica in sola lettura che tutti i gusti e le scorte di magazzino richieste
     * dall'ordine siano disponibili prima di autorizzare il pagamento o scalare il magazzino.
     */
    public void verificaDisponibilitaOrdine(OrdineBean beanInput) throws FrostlyException {
        Cliente cliente = utenteDAO.trovaClientePerEmail(beanInput.getEmailCliente());
        if (cliente == null) {
            throw new RisorsaNonTrovataException("Cliente selezionato non trovato.");
        }
        OrdineCliente ordineSimulato = costruisciOrdineCliente("VERIFICA", cliente, beanInput, false);
        magazzinoControl.verificaDisponibilitaScorteOrdine(ordineSimulato);
    }

    public OrdineBean effettuaPreOrdine(OrdineBean beanInput) throws FrostlyException {
        Cliente cliente = utenteDAO.trovaClientePerEmail(beanInput.getEmailCliente());
        if (cliente == null) {
            throw new RisorsaNonTrovataException("Cliente selezionato non trovato.");
        }

        String codiceOrdine = generaNuovoCodiceOrdine(ordineDAO.caricaTuttiOrdini());
        OrdineCliente nuovoOrdine = costruisciOrdineCliente(codiceOrdine, cliente, beanInput, true);

        // Verifica e scarico atomico delle scorte tramite MagazzinoControl
        magazzinoControl.scalaGiacenzePerOrdine(nuovoOrdine);

        try {
            ordineDAO.salvaOrdine(nuovoOrdine);
        } catch (FrostlyException | RuntimeException ex) {
            magazzinoControl.ripristinaGiacenzePerOrdine(nuovoOrdine);
            throw ex;
        }

        beanInput.setCodiceOrdine(codiceOrdine);
        beanInput.setStato(nuovoOrdine.getStato().name());
        beanInput.setDataApprovazione(nuovoOrdine.getDataApprovazione());

        String testoNotifica = cliente.getNome() + " " + cliente.getCognome() + " ha inviato un ordine: "
                + beanInput.getDescrizioneCompleta() + " [" + beanInput.getDataRitiro() + "] - Totale: EUR "
                + beanInput.getPrezzoTotale() + ". Accedi alla sezione Ordini per confermare o disdire.";

        MaestroGelataio maestro = utenteDAO.getMaestroGelataio();
        if (maestro != null) {
            notificaDAO.inviaNotifica(new Notifica(
                    maestro.getEmail(),
                    "🛵 Nuovo Ordine " + codiceOrdine + " da Confermare",
                    testoNotifica,
                    oraCorrente()));
        }

        for (Dipendente d : utenteDAO.caricaTuttiDipendenti()) {
            notificaDAO.inviaNotifica(new Notifica(
                    d.getEmail(),
                    "🛵 Nuovo Ordine " + codiceOrdine + " da Confermare",
                    testoNotifica,
                    oraCorrente()));
        }

        return beanInput;
    }

    public void confermaOrdine(String codiceOrdine, String operatore) throws FrostlyException {
        SessionManager sessione = verificaAutorizzazioneStaff(
                "Operazione non consentita: solo lo staff puo' confermare gli ordini.");
        OrdineCliente oc = ordineDAO.trovaOrdinePerCodice(codiceOrdine);
        if (oc == null) {
            throw new RisorsaNonTrovataException("Ordine " + codiceOrdine + " non trovato.");
        }
        if (oc.getStato() == StatoRichiesta.RIFIUTATA) {
            throw new DatiNonValidiException(
                    "Impossibile confermare l'ordine " + codiceOrdine + ": l'ordine e' gia' stato disdetto.");
        }
        if (oc.getStato() == StatoRichiesta.APPROVATA || oc.getStato() == StatoRichiesta.COMPLETATA) {
            throw new DatiNonValidiException(
                    "L'ordine " + codiceOrdine + " e' gia' stato confermato.");
        }

        StatoRichiesta statoPrecedente = oc.getStato();
        LocalDateTime dataPrecedente = oc.getDataApprovazione();
        LocalDateTime oraApprovazione = LocalDateTime.now();

        oc.setStato(StatoRichiesta.APPROVATA);
        oc.setDataApprovazione(oraApprovazione);
        try {
            ordineDAO.salvaOrdine(oc);
        } catch (FrostlyException | RuntimeException ex) {
            oc.setStato(statoPrecedente);
            oc.setDataApprovazione(dataPrecedente);
            throw ex;
        }

        String operatoreEffettivo = risolviNomeOperatore(sessione, operatore);
        if (oc.getCliente() != null) {
            notificaDAO.inviaNotifica(new Notifica(
                    oc.getCliente().getEmail(),
                    "🛵 Ordine " + codiceOrdine + " CONFERMATO!",
                    "La gelateria ha confermato il tuo ordine (operatore: " + operatoreEffettivo
                            + "). Preparazione in corso per " + oc.getDataRitiro() + "!",
                    oraCorrente()));
        }
    }

    public void disdiciOrdine(String codiceOrdine, String operatore) throws FrostlyException {
        SessionManager sessione = verificaAutorizzazioneStaff(
                "Operazione non consentita: solo lo staff puo' disdire gli ordini.");
        OrdineCliente oc = ordineDAO.trovaOrdinePerCodice(codiceOrdine);
        if (oc == null) {
            throw new RisorsaNonTrovataException("Ordine " + codiceOrdine + " non trovato.");
        }
        if (oc.getStato() == StatoRichiesta.RIFIUTATA) {
            return;
        }

        StatoRichiesta statoPrecedente = oc.getStato();
        oc.setStato(StatoRichiesta.RIFIUTATA);
        try {
            ordineDAO.salvaOrdine(oc);
        } catch (FrostlyException | RuntimeException ex) {
            oc.setStato(statoPrecedente);
            throw ex;
        }

        magazzinoControl.ripristinaGiacenzePerOrdine(oc);

        String operatoreEffettivo = risolviNomeOperatore(sessione, operatore);
        if (oc.getCliente() != null) {
            notificaDAO.inviaNotifica(new Notifica(
                    oc.getCliente().getEmail(),
                    "❌ Ordine " + codiceOrdine + " DISDETTO",
                    "La gelateria non puo' evadere il tuo ordine per " + oc.getDataRitiro()
                            + " (operatore: " + operatoreEffettivo + "). Ci scusiamo per il disagio.",
                    oraCorrente()));
        }
    }

    public List<OrdineBean> visualizzaOrdiniCliente(String emailCliente) {
        List<OrdineBean> lista = new ArrayList<>();
        for (OrdineCliente oc : ordineDAO.caricaTuttiOrdini()) {
            if (oc.getCliente() != null && oc.getCliente().getEmail().equalsIgnoreCase(emailCliente)) {
                lista.add(convertiOrdineInBean(oc));
            }
        }
        Collections.reverse(lista);
        return lista;
    }

    public List<OrdineBean> visualizzaTuttiOrdini() {
        List<OrdineBean> lista = new ArrayList<>();
        for (OrdineCliente oc : ordineDAO.caricaTuttiOrdini()) {
            lista.add(convertiOrdineInBean(oc));
        }
        Collections.reverse(lista);
        return lista;
    }

    public OrdineBean trovaOrdinePerCodice(String codiceOrdine) {
        if (codiceOrdine == null || codiceOrdine.isBlank()) {
            return null;
        }
        OrdineCliente oc = ordineDAO.trovaOrdinePerCodice(codiceOrdine.trim());
        if (oc == null) {
            return null;
        }
        return convertiOrdineInBean(oc);
    }

    /**
     * Conta gli ordini attualmente in stato IN_ATTESA interrogando il DAO degli ordini.
     */
    public int contaOrdiniInAttesa() {
        int attuali = 0;
        for (OrdineCliente o : ordineDAO.caricaTuttiOrdini()) {
            if (o.getStato() == StatoRichiesta.IN_ATTESA) {
                attuali++;
            }
        }
        return attuali;
    }

    /**
     * Recupera gli ordini dal DAO, li ordina per priorita' (IN_ATTESA in cima, poi piu' recenti),
     * li partiziona tra giornata odierna e storico per giorno e restituisce una RiepilogoOrdiniStaffBean.
     */
    public RiepilogoOrdiniStaffBean ottieniRiepilogoOrdiniStaff() {
        List<OrdineBean> listaOrdinata = new ArrayList<>(visualizzaTuttiOrdini());
        listaOrdinata.sort(new Comparator<OrdineBean>() {
            @Override
            public int compare(OrdineBean o1, OrdineBean o2) {
                boolean a1 = "IN_ATTESA".equalsIgnoreCase(o1.getStato());
                boolean a2 = "IN_ATTESA".equalsIgnoreCase(o2.getStato());
                if (a1 && !a2) {
                    return -1;
                }
                if (!a1 && a2) {
                    return 1;
                }
                String c1 = o1.getCodiceOrdine() != null ? o1.getCodiceOrdine() : "";
                String c2 = o2.getCodiceOrdine() != null ? o2.getCodiceOrdine() : "";
                return c2.compareToIgnoreCase(c1);
            }
        });

        LocalDate oggi = LocalDate.now();
        List<OrdineBean> ordiniOggi = new ArrayList<>();
        List<OrdineBean> ordiniInAttesa = new ArrayList<>();
        Map<LocalDate, List<OrdineBean>> storicoPerGiorno = new TreeMap<>(Comparator.reverseOrder());
        int archiviati = 0;

        for (OrdineBean ob : listaOrdinata) {
            if ("IN_ATTESA".equalsIgnoreCase(ob.getStato())) {
                ordiniInAttesa.add(ob);
            }
            LocalDate dataOrd = estraiDataOrdine(ob);
            if (dataOrd.equals(oggi) || dataOrd.isAfter(oggi)) {
                ordiniOggi.add(ob);
            } else {
                List<OrdineBean> delGiorno = storicoPerGiorno.get(dataOrd);
                if (delGiorno == null) {
                    delGiorno = new ArrayList<>();
                    storicoPerGiorno.put(dataOrd, delGiorno);
                }
                delGiorno.add(ob);
                archiviati++;
            }
        }

        RiepilogoOrdiniStaffBean riepilogo = new RiepilogoOrdiniStaffBean();
        riepilogo.setOrdiniOggi(ordiniOggi);
        riepilogo.setOrdiniInAttesa(ordiniInAttesa);
        riepilogo.setStoricoPerGiorno(storicoPerGiorno);
        riepilogo.setNumeroInAttesa(ordiniInAttesa.size());
        riepilogo.setNumeroArchiviati(archiviati);
        return riepilogo;
    }

    /**
     * Aggiunge o rimuove un gusto nella vaschetta in composizione verificando esistenza sul DAO
     * e limite massimo di gusti per il formato selezionato.
     * Restituisce true se il gusto e' stato aggiunto, false se e' stato rimosso.
     */
    public boolean aggiungiORimuoviGustoVaschetta(CarrelloBean carrello, String nomeGusto) throws FrostlyException {
        if (carrello == null || nomeGusto == null || nomeGusto.isBlank()) {
            throw new DatiNonValidiException("Seleziona un gusto valido per la vaschetta.");
        }
        String nomePulito = nomeGusto.trim();
        List<GustoBean> scelti = carrello.getGustiNellaVaschetta();
        for (int i = 0; i < scelti.size(); i++) {
            GustoBean gb = scelti.get(i);
            if (gb != null && gb.getNome() != null && gb.getNome().equalsIgnoreCase(nomePulito)) {
                scelti.remove(i);
                return false;
            }
        }
        if (scelti.size() >= carrello.getMaxGustiVaschetta()) {
            throw new DatiNonValidiException("Hai gia' raggiunto il limite di " + carrello.getMaxGustiVaschetta()
                    + " gusti per questo formato. Rimuovine uno per fare spazio!");
        }
        Gusto g = gustoDAO.trovaGustoPerNome(nomePulito);
        if (g == null) {
            throw new RisorsaNonTrovataException("Gusto non trovato nel catalogo: " + nomePulito);
        }
        GustoBean bean = new GustoBean(
                g.getNome(), g.getDescrizione(), g.getAllergeni(),
                g.getPrezzoAlKg(), g.isDisponibileOggi(), g.getVaschetteDisponibili());
        bean.setCategoria(g.getCategoria());
        bean.setSottocategoria(g.getSottocategoria());
        bean.setImmagineUrl(g.getImmagineUrl());
        scelti.add(bean);
        return true;
    }

    /**
     * Finalizza un ordine gia' pagato online: associa i riferimenti della transazione all'ordine,
     * persiste l'ordine tramite effettuaPreOrdine(...) e costruisce la ScontrinoBean di risposta.
     */
    public ScontrinoBean finalizzaOrdinePagato(OrdineBean ordineBean,
                                               DatiConsegnaBean datiConfermati,
                                               EsitoPagamentoBean esito,
                                               String nomeCliente) throws FrostlyException {
        if (ordineBean == null || datiConfermati == null || esito == null) {
            throw new DatiNonValidiException("Dati incompleti per la finalizzazione dell'ordine pagato.");
        }
        String riepilogoConsegna = datiConfermati.costruisciStringaRiepilogoConsegna();
        ordineBean.setDataRitiro(riepilogoConsegna
                + " [Transazione Online: " + esito.getCodiceTransazione()
                + " • " + esito.getCircuito() + " " + esito.getCartaMascherata() + "]");

        OrdineBean confermato = effettuaPreOrdine(ordineBean);

        String email = ordineBean.getEmailCliente();
        ScontrinoBean scontrino = new ScontrinoBean();
        scontrino.setCodiceOrdine(confermato.getCodiceOrdine());
        scontrino.setCodiceTransazione(esito.getCodiceTransazione());
        if (nomeCliente != null && !nomeCliente.isBlank()) {
            scontrino.setNomeCliente(nomeCliente);
        } else {
            scontrino.setNomeCliente(email);
        }
        scontrino.setDataOra(esito.getDataOra());
        scontrino.setModalitaConsegna(riepilogoConsegna);
        scontrino.setDettaglioProdotti(confermato.getDescrizioneCompleta());
        scontrino.setImportoTotale(esito.getImporto());
        scontrino.setCircuito(esito.getCircuito());
        scontrino.setCartaMascherata(esito.getCartaMascherata());
        return scontrino;
    }

    private String generaNuovoCodiceOrdine(List<OrdineCliente> tuttiOrdini) {
        int maxNum = 0;
        for (OrdineCliente oc : tuttiOrdini) {
            String cod = oc.getCodiceOrdine();
            if (cod != null && cod.startsWith("ORD-")) {
                try {
                    int n = Integer.parseInt(cod.substring(4).trim());
                    if (n > maxNum) {
                        maxNum = n;
                    }
                } catch (NumberFormatException ignored) {
                    // Ignora formati di codice non numerici
                }
            }
        }
        return String.format("ORD-%02d", Math.max(maxNum + 1, tuttiOrdini.size() + 1));
    }

    private List<Gusto> validaERisolviGusti(List<String> nomi) throws FrostlyException {
        List<Gusto> lista = new ArrayList<>();
        if (nomi == null || nomi.isEmpty()) {
            return lista;
        }
        for (String ng : nomi) {
            String nomePulito = ng.trim();
            if (nomePulito.isEmpty()) {
                continue;
            }
            Gusto g = gustoDAO.trovaGustoPerNome(nomePulito);
            if (g == null) {
                throw new RisorsaNonTrovataException("Gusto '" + nomePulito + "' non trovato nel menu.");
            }
            if (!g.isDisponibileOggi()) {
                throw new DatiNonValidiException("Il gusto '" + g.getNome() + "' e' attualmente esaurito.");
            }
            lista.add(g);
        }
        return lista;
    }

    private OrdineCliente costruisciOrdineCliente(String codiceOrdine,
                                                  Cliente cliente,
                                                  OrdineBean beanInput,
                                                  boolean aggiornaBean) throws FrostlyException {
        if (!beanInput.getVaschette().isEmpty()) {
            List<VaschettaOrdinata> listaVo = new ArrayList<>();
            for (VaschettaItemBean vib : beanInput.getVaschette()) {
                List<Gusto> gustiVaschetta = validaERisolviGusti(vib.ottieniGusti());
                boolean senzaDescrizione = vib.ottieniDescrizione() == null || vib.ottieniDescrizione().isEmpty();
                if (gustiVaschetta.isEmpty() && !vib.haPanna() && senzaDescrizione) {
                    throw new DatiNonValidiException(
                            "Ciascun articolo deve contenere almeno un gusto, la panna o un prodotto del menu.");
                }
                VaschettaOrdinata vo = new VaschettaOrdinata(gustiVaschetta, vib.ottieniPesoKg(),
                        vib.haPanna(), vib.haGranellaBronte(), vib.ottieniDescrizione(), vib.ottieniPrezzo());
                listaVo.add(vo);
            }
            OrdineCliente nuovoOrdine = new OrdineCliente(codiceOrdine, cliente, listaVo, beanInput.getDataRitiro());
            if (aggiornaBean) {
                beanInput.setDescrizioneCompleta(nuovoOrdine.getDescrizioneDettagliata());
                beanInput.setPrezzoTotale(nuovoOrdine.getPrezzoTotale());
            }
            return nuovoOrdine;
        }

        List<String> nomiGusti = beanInput.getNomiGusti();
        List<Gusto> listaGusti = new ArrayList<>();
        if (nomiGusti != null && !nomiGusti.isEmpty()) {
            listaGusti = validaERisolviGusti(nomiGusti);
        }
        if (listaGusti.isEmpty() && !beanInput.isConPanna()) {
            throw new DatiNonValidiException("Selezionare almeno un gusto o la panna montata fresca.");
        }

        VaschettaComponent decorata = new VaschettaBase(listaGusti, beanInput.getPesoKg());
        if (beanInput.isConPanna() && !listaGusti.isEmpty()) {
            decorata = new ConPannaMontataDecorator(decorata);
        }
        if (beanInput.isConGranellaBronte()) {
            decorata = new ConGranellaBronteDecorator(decorata);
        }

        Gusto principale = null;
        if (!listaGusti.isEmpty()) {
            principale = listaGusti.get(0);
        }
        OrdineCliente nuovoOrdine = new OrdineCliente(
                codiceOrdine, cliente, principale, beanInput.getPesoKg(), beanInput.getDataRitiro());
        nuovoOrdine.setPrezzoTotale(decorata.calcolaPrezzoFinale());
        nuovoOrdine.setDescrizioneDettagliata(decorata.getDescrizioneCompleta());

        if (aggiornaBean) {
            beanInput.setDescrizioneCompleta(decorata.getDescrizioneCompleta());
            beanInput.setPrezzoTotale(decorata.calcolaPrezzoFinale());
        }
        return nuovoOrdine;
    }

    private OrdineBean convertiOrdineInBean(OrdineCliente oc) {
        OrdineBean b = new OrdineBean();
        b.setCodiceOrdine(oc.getCodiceOrdine());
        String email = "";
        if (oc.getCliente() != null) {
            email = oc.getCliente().getEmail();
        }
        b.setEmailCliente(email);
        b.setNomeCliente(risolviNomeCliente(oc.getCliente(), email));
        if (oc.getStato() != null) {
            b.setStato(oc.getStato().name());
        } else {
            b.setStato("APPROVATA");
        }
        b.setDataApprovazione(oc.getDataApprovazione());
        b.setPrezzoTotale(oc.getPrezzoTotale());
        b.setDescrizioneCompleta(oc.getDescrizioneDettagliata());
        try {
            b.setDataRitiro(oc.getDataRitiro());
            b.setPesoKg(oc.getPesoKg());
        } catch (DatiNonValidiException ignored) {
            // Gli ordini gia' salvati possono contenere pesi o date legacy
        }
        for (VaschettaOrdinata vo : oc.getVaschette()) {
            List<String> nomi = new ArrayList<>();
            for (Gusto g : vo.getGusti()) {
                nomi.add(g.getNome());
            }
            b.aggiungiVaschetta(new VaschettaItemBean(vo.getPesoKg(), nomi, vo.isConPanna(),
                    vo.isConGranellaBronte(), vo.getDescrizione(), vo.getPrezzo()));
        }
        return b;
    }

    private String risolviNomeCliente(Cliente cli, String email) {
        Cliente target = cli;
        boolean nomeGenerico = target == null
                || "Cliente".equalsIgnoreCase(target.getNome())
                || target.getCognome() == null
                || target.getCognome().contains("@");
        if (nomeGenerico && email != null && !email.isBlank() && utenteDAO != null) {
            Cliente trovato = utenteDAO.trovaClientePerEmail(email);
            if (trovato != null) {
                target = trovato;
            }
        }
        if (target != null) {
            String n = target.getNome() != null ? target.getNome().trim() : "";
            String c = target.getCognome() != null ? target.getCognome().trim() : "";
            String completo = (n + " " + c).trim();
            if (!completo.isEmpty() && !completo.equalsIgnoreCase("Cliente") && !completo.contains("@")) {
                return completo;
            }
        }
        if (email != null && !email.isBlank()) {
            return email;
        }
        return "Cliente";
    }

    private LocalDate estraiDataOrdine(OrdineBean ob) {
        String raw = ob.getDataRitiro() != null ? ob.getDataRitiro() : "";
        Matcher mTrx = PATTERN_TRX_DATA.matcher(raw);
        if (mTrx.find()) {
            try {
                return LocalDate.parse(mTrx.group(1), DateTimeFormatter.BASIC_ISO_DATE);
            } catch (Exception ignored) {
                // Fallback ai formati successivi
            }
        }
        Matcher mIt = PATTERN_DATA_IT.matcher(raw);
        if (mIt.find()) {
            try {
                return LocalDate.parse(mIt.group(1), FMT_DATA_IT);
            } catch (Exception ignored) {
                // Fallback a oggi
            }
        }
        if (raw.toLowerCase(Locale.ROOT).contains("ieri")) {
            return LocalDate.now().minusDays(1);
        }
        return LocalDate.now();
    }

    private SessionManager verificaAutorizzazioneStaff(String messaggioErrore)
            throws OperazioneNonAutorizzataException {
        SessionManager sessione = SessionManager.getInstance();
        String ruolo = sessione.getRuoloUtenteLoggato();
        boolean eStaff = sessione.isUtenteLoggato()
                && (LoginControl.RUOLO_MAESTRO.equalsIgnoreCase(ruolo)
                || LoginControl.RUOLO_DIPENDENTE.equalsIgnoreCase(ruolo));
        if (!eStaff) {
            throw new OperazioneNonAutorizzataException(messaggioErrore);
        }
        return sessione;
    }

    private String risolviNomeOperatore(SessionManager sessione, String operatoreParametro) {
        String nomeSessione = sessione.getNomeUtenteLoggato();
        if (nomeSessione != null && !nomeSessione.isBlank()) {
            return nomeSessione.trim();
        }
        if (operatoreParametro != null && !operatoreParametro.isBlank()) {
            return operatoreParametro.trim();
        }
        return "Staff Frostly";
    }

    private String oraCorrente() {
        return "Oggi " + LocalTime.now().format(TIME_FMT);
    }
}
