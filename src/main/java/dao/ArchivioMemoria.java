package dao;

import frostly.exception.DatiNonValidiException;
import frostly.exception.FrostlyException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import model.Cliente;
import model.ConfigurazioneCoperturaFlessibile;
import model.ConfigurazioneOreDipendente;
import model.Dipendente;
import model.DisponibilitaDipendente;
import model.Emergenza;
import model.FabbisognoTurno;
import model.Gusto;
import model.Ingrediente;
import model.MaestroGelataio;
import model.MansioneDipendente;
import model.Notifica;
import model.OrdineCliente;
import model.Recensione;
import model.RichiestaGustoPersonalizzato;
import model.RichiestaIndisponibilita;
import model.Turno;

/**
 * Archivio dati in memoria per Frostly.
 */
public class ArchivioMemoria {

    // Due istanze della classe, una per DEMO ed una per FULL
    private static ArchivioMemoria demoInstance;
    private static ArchivioMemoria jdbcCacheInstance;

    // Non utilizzo static perchè ciascun archivio deve poter avere
    // un "proprio" maestro, con i suoi dati.
    private MaestroGelataio maestro;

    // LinkedHashMap: ricerca diretta tramite chiave normalizzata mantenendo l'ordine di inserimento
    private final Map<String, Dipendente> dipendenti = new LinkedHashMap<>();
    private final Map<String, Cliente> clienti = new LinkedHashMap<>();
    private final Map<String, Turno> turni = new LinkedHashMap<>();
    private final Map<String, Emergenza> emergenze = new LinkedHashMap<>();
    private final Map<String, Ingrediente> ingredienti = new LinkedHashMap<>();
    private final Map<String, Gusto> gusti = new LinkedHashMap<>();
    private final Map<String, RichiestaGustoPersonalizzato> richiesteGusto = new LinkedHashMap<>();
    private final Map<String, OrdineCliente> ordini = new LinkedHashMap<>();
    private final Map<String, FabbisognoTurno> fabbisogniTurni = new LinkedHashMap<>();

    // Liste ordinate cronologicamente (elementi piu' recenti inseriti in testa)
    private final List<Notifica> notifiche = new ArrayList<>();
    private final List<Recensione> recensioni = new ArrayList<>();
    private final List<RichiestaIndisponibilita> richiesteIndisponibilita = new ArrayList<>();

    // Stato per generazione automatica turni (separato tra istanza DEMO e cache FULL)
    private final Map<LocalDate, List<Turno>> snapshotPianificazioni = new LinkedHashMap<>();
    private ConfigurazioneCoperturaFlessibile coperturaFlessibile = ConfigurazioneCoperturaFlessibile.predefinita();

    //Costruttore
    private ArchivioMemoria(boolean popolaDemo) {
        if (popolaDemo) {
            InizializzatoreDemo.popola(this);
        }
    }

    //SINGLETON
    // Se l'archivio DEMO non esiste, viene creato passando true al costruttore.
    // Se esiste già, viene restituito il riferimento all'archivio esistente.
    public static synchronized ArchivioMemoria getDemoInstance() {
        if (demoInstance == null) {
            demoInstance = new ArchivioMemoria(true);
        }
        return demoInstance;
    }

    //SINGLETON
    //Funziona nello stesso modo, ma passa false al costruttore,
    // perché non vogliamo inserire i dati dimostrativi nella cache
    // della modalità FULL.
    public static synchronized ArchivioMemoria getJdbcCacheInstance() {
        if (jdbcCacheInstance == null) {
            jdbcCacheInstance = new ArchivioMemoria(false);
        }
        return jdbcCacheInstance;
    }

    public static synchronized ArchivioMemoria getInstance() {
        return getDemoInstance();
    }

    //Rende "stabile" l'inserimento.
    //Es:  Mario = mario
    private String chiave(String testo) {
        if (testo == null || testo.trim().isEmpty()) {
            return null;
        }
        return testo.trim().toLowerCase(Locale.ROOT);
    }

    // === GESTIONE UTENTI ===

    public MaestroGelataio getMaestroGelataio() {
        return maestro;
    }

    public void setMaestroGelataio(MaestroGelataio maestro) {
        if (maestro != null) {
            this.maestro = maestro;
        }
    }

    public List<Dipendente> getDipendenti() {
        return new ArrayList<>(dipendenti.values());
    }

    public List<Cliente> getClienti() {
        return new ArrayList<>(clienti.values());
    }

    //Questo metodo ci permette di trovare un dipendente tramite l'email passata
    // come parametro.
    public Dipendente trovaDipendentePerEmail(String email) {
        String k = chiave(email);
        if (k == null) {
            return null;
        }
        return dipendenti.get(k);
    }

    public Cliente trovaClientePerEmail(String email) {
        String k = chiave(email);
        if (k == null) {
            return null;
        }
        return clienti.get(k);
    }

    //Questo metodo permette di recuperare l'e-mail di un dipendente
    // ed associare alla chiave <string, dipendente> il valore dell'e-mail
    // con la quale trovare il nome del dipendente.
    public void salvaDipendente(Dipendente d) {
        if (d == null) {
            return;
        }
        String k = chiave(d.getEmail());
        if (k != null) {
            dipendenti.put(k, d);
        }
    }

    public void salvaCliente(Cliente c) {
        if (c == null) {
            return;
        }
        String k = chiave(c.getEmail());
        if (k != null) {
            clienti.put(k, c);
        }
    }

    public void eliminaDipendente(String email) {
        String kEmail = chiave(email);
        if (kEmail == null) {
            return;
        }
        dipendenti.remove(kEmail);

        List<String> turniDaRimuovere = new ArrayList<>();
        for (Turno t : turni.values()) {
            if (t.getDipendenteAssegnato() != null
                    && kEmail.equals(chiave(t.getDipendenteAssegnato().getEmail()))) {
                String kTurno = chiave(t.getCodiceTurno());
                if (kTurno != null) {
                    turniDaRimuovere.add(kTurno);
                }
            }
        }
        for (String cod : turniDaRimuovere) {
            turni.remove(cod);
        }

        List<String> emergenzeDaRimuovere = new ArrayList<>();
        for (Emergenza e : emergenze.values()) {
            if (e.getRichiedente() != null
                    && kEmail.equals(chiave(e.getRichiedente().getEmail()))) {
                String kEm = chiave(e.getCodiceEmergenza());
                if (kEm != null) {
                    emergenzeDaRimuovere.add(kEm);
                }
            }
        }
        for (String cod : emergenzeDaRimuovere) {
            emergenze.remove(cod);
        }
    }

    public void registraNuovoUtente(String nome, String cognome, String email, String password, String ruolo)
            throws FrostlyException {
        String kEmail = chiave(email);
        if (kEmail == null) {
            throw new DatiNonValidiException("L'email dell'utente non puo' essere vuota.");
        }
        boolean isMaestro = maestro != null && kEmail.equals(chiave(maestro.getEmail()));
        if (isMaestro || trovaDipendentePerEmail(email) != null || trovaClientePerEmail(email) != null) {
            throw new DatiNonValidiException("Esiste gia' un utente registrato con l'email: " + email);
        }
        if ("DIPENDENTE".equalsIgnoreCase(ruolo)) {
            Dipendente d = new Dipendente(nome, cognome, email, password);

            salvaDipendente(d);

        } else if ("CLIENTE".equalsIgnoreCase(ruolo)) {
            Cliente c = new Cliente(nome, cognome, email, password);

            salvaCliente(c);

        } else {
            throw new DatiNonValidiException("Ruolo non valido");
        }
    }

    /**
     * Registra in modo atomico un nuovo dipendente gia' completo di configurazione monte ore,
     * disponibilita', mansioni, stato attivo e limite opzionale di turni settimanali.
     * L'oggetto viene inserito nella mappa solo dopo il superamento di tutte le validazioni.
     */
    public void registraDipendenteConConfigurazione(String nome,
                                                    String cognome,
                                                    String email,
                                                    String password,
                                                    ConfigurazioneOreDipendente configurazioneOre,
                                                    DisponibilitaDipendente disponibilita,
                                                    Set<MansioneDipendente> mansioni,
                                                    Boolean attivo,
                                                    Integer maxTurniSettimanali) throws FrostlyException {
        String kEmail = chiave(email);
        if (kEmail == null) {
            throw new DatiNonValidiException("L'email dell'utente non puo' essere vuota.");
        }
        boolean isMaestro = maestro != null && kEmail.equals(chiave(maestro.getEmail()));
        if (isMaestro || trovaDipendentePerEmail(email) != null || trovaClientePerEmail(email) != null) {
            throw new DatiNonValidiException("Esiste gia' un utente registrato con l'email: " + email);
        }
        if (configurazioneOre == null || !configurazioneOre.isConfigurato()) {
            throw new DatiNonValidiException("Il monte ore settimanale e' obbligatorio: imposta ore fisse o un intervallo valido.");
        }
        if (maxTurniSettimanali != null && maxTurniSettimanali <= 0) {
            throw new DatiNonValidiException("Il limite massimo di turni settimanali deve essere un numero intero positivo.");
        }

        Dipendente nuovoDipendente = new Dipendente(nome, cognome, email, password);
        nuovoDipendente.setConfigurazioneOre(configurazioneOre);

        if (disponibilita != null) {
            nuovoDipendente.setDisponibilita(disponibilita);
        } else {
            nuovoDipendente.setDisponibilita(DisponibilitaDipendente.tuttoDisponibile());
        }

        if (mansioni != null && !mansioni.isEmpty()) {
            nuovoDipendente.setMansioni(mansioni);
        }

        if (attivo != null) {
            nuovoDipendente.setAttivo(attivo);
        } else {
            nuovoDipendente.setAttivo(true);
        }

        nuovoDipendente.setMaxTurniSettimanali(maxTurniSettimanali);
        salvaDipendente(nuovoDipendente);
    }

    public void impostaUtentiDaDb(List<Dipendente> daDbDipendenti, List<Cliente> daDbClienti) {
        if (daDbDipendenti != null) {
            dipendenti.clear();
            for (Dipendente d : daDbDipendenti) {
                salvaDipendente(d);
            }
        }
        if (daDbClienti != null) {
            clienti.clear();
            for (Cliente c : daDbClienti) {
                salvaCliente(c);
            }
        }
    }

    // === GESTIONE TURNI E FABBISOGNI ===

    public List<Turno> getTurni() {
        return new ArrayList<>(turni.values());
    }

    public Turno trovaTurnoPerCodice(String codiceTurno) {
        String k = chiave(codiceTurno);
        if (k == null) {
            return null;
        }
        return turni.get(k);
    }

    public void salvaTurno(Turno turno) {
        if (turno == null) {
            return;
        }
        String k = chiave(turno.getCodiceTurno());
        if (k != null) {
            turni.put(k, turno);
        }
    }

    public void eliminaTurno(String codiceTurno) {
        // 1.Normalizzo il codice del turno
        String kTurno = chiave(codiceTurno);
        if (kTurno == null) {
            return;
        }
        // 2. Elimino il turno dalla Map
        Turno rimosso = turni.remove(kTurno);
        // 3. Rimuovo il turno dal dipendente assegnato
        if (rimosso != null) {
            Dipendente dipendente = rimosso.getDipendenteAssegnato();
            if (dipendente != null) {
                dipendente.rimuoviTurno(rimosso);
            }
        }
        // 4. Creo una lista dei codici delle emergenze da eliminare
        List<String> emergenzeDaRimuovere = new ArrayList<>();
        // 5. Cerco le emergenze associate al turno
        for (Emergenza e : emergenze.values()) {
            Turno turnoEmergenza = e.getTurno();
            if (turnoEmergenza != null) {
                String codice = turnoEmergenza.getCodiceTurno();
                String chiaveTurno = chiave(codice);
                if (kTurno.equals(chiaveTurno)) {
                    String codiceEmergenza = e.getCodiceEmergenza();
                    String chiaveEmergenza = chiave(codiceEmergenza);
                    if (chiaveEmergenza != null) {
                        emergenzeDaRimuovere.add(chiaveEmergenza);
                    }
                }
            }
        }
        // 6. Elimino le emergenze individuate
        for (String cod : emergenzeDaRimuovere) {
            emergenze.remove(cod);
        }
    }

    // === GESTIONE EMERGENZE ===

    public List<Emergenza> getEmergenze() {
        return new ArrayList<>(emergenze.values());
    }

    public Emergenza trovaEmergenzaPerCodice(String codiceEmergenza) {
        String k = chiave(codiceEmergenza);
        if (k == null) {
            return null;
        }
        return emergenze.get(k);
    }

    public void salvaEmergenza(Emergenza emergenza) {
        if (emergenza == null) {
            return;
        }
        String k = chiave(emergenza.getCodiceEmergenza());
        if (k != null) {
            emergenze.put(k, emergenza);
        }
    }

    // === GESTIONE MAGAZZINO INGREDIENTI ===

    public List<Ingrediente> getIngredienti() {
        return new ArrayList<>(ingredienti.values());
    }

    public Ingrediente trovaIngredientePerNome(String nome) {
        String k = chiave(nome);
        if (k == null) {
            return null;
        }
        return ingredienti.get(k);
    }

    public void aggiornaIngrediente(Ingrediente ingrediente) {
        if (ingrediente == null) {
            return;
        }
        String k = chiave(ingrediente.getNome());
        if (k != null) {
            ingredienti.put(k, ingrediente);
        }
    }

    public void eliminaIngrediente(String nome) {
        String k = chiave(nome);
        if (k != null) {
            ingredienti.remove(k);
        }
    }

    // === GESTIONE MENU GUSTI ===

    public List<Gusto> getGusti() {
        return new ArrayList<>(gusti.values());
    }

    public Gusto trovaGustoPerNome(String nome) {
        String k = chiave(nome);
        if (k == null) {
            return null;
        }
        return gusti.get(k);
    }

    public void salvaGustoMenu(Gusto gusto) {
        if (gusto == null) {
            return;
        }
        String k = chiave(gusto.getNome());
        if (k != null) {
            gusti.put(k, gusto);
        }
    }

    public void rimuoviGustoMenu(String nomeGusto) {
        String k = chiave(nomeGusto);
        if (k != null) {
            gusti.remove(k);
        }
    }

    // === GESTIONE RICHIESTE GUSTO PERSONALIZZATO ===

    public List<RichiestaGustoPersonalizzato> getRichiesteGusto() {
        return new ArrayList<>(richiesteGusto.values());
    }

    public RichiestaGustoPersonalizzato trovaRichiestaGustoPerCodice(String codiceRichiesta) {
        String k = chiave(codiceRichiesta);
        if (k == null) {
            return null;
        }
        return richiesteGusto.get(k);
    }

    public void salvaRichiestaGusto(RichiestaGustoPersonalizzato richiesta) {
        if (richiesta == null) {
            return;
        }
        String k = chiave(richiesta.getCodiceRichiesta());
        if (k != null) {
            richiesteGusto.put(k, richiesta);
        }
    }

    // === GESTIONE ORDINI CLIENTI ===

    public List<OrdineCliente> getOrdini() {
        return new ArrayList<>(ordini.values());
    }

    public OrdineCliente trovaOrdinePerCodice(String codiceOrdine) {
        String k = chiave(codiceOrdine);
        if (k == null) {
            return null;
        }
        return ordini.get(k);
    }

    public void salvaOrdine(OrdineCliente ordine) {
        if (ordine == null) {
            return;
        }
        String k = chiave(ordine.getCodiceOrdine());
        if (k != null) {
            ordini.put(k, ordine);
        }
    }

    // === GESTIONE NOTIFICHE ===

    public List<Notifica> caricaNotifichePerUtente(String emailDestinatario) {
        List<Notifica> risultato = new ArrayList<>();
        if (emailDestinatario == null) {
            return risultato;
        }
        for (Notifica n : notifiche) {
            if (n.getEmailDestinatario().equalsIgnoreCase(emailDestinatario)) {
                risultato.add(n);
            }
        }
        return risultato;
    }

    public void inviaNotifica(Notifica notifica) {
        if (notifica != null) {
            notifiche.add(0, notifica);
        }
    }

    void aggiungiNotificaInCoda(Notifica notifica) {
        if (notifica != null) {
            notifiche.add(notifica);
        }
    }

    public void aggiungiNotificaSeAssente(Notifica notifica) {
        if (notifica == null) {
            return;
        }
        for (Notifica n : notifiche) {
            if (n.getEmailDestinatario().equalsIgnoreCase(notifica.getEmailDestinatario())
                    && n.getTitolo().equals(notifica.getTitolo())
                    && n.getMessaggio().equals(notifica.getMessaggio())
                    && n.getTimestamp().equals(notifica.getTimestamp())) {
                return;
            }
        }
        notifiche.add(0, notifica);
    }

    public void eliminaNotifica(String emailDestinatario, String titolo, String timestamp) {
        for (int i = 0; i < notifiche.size(); i++) {
            Notifica n = notifiche.get(i);
            boolean stessaEmail = n.getEmailDestinatario().equalsIgnoreCase(emailDestinatario);
            boolean stessoTitolo = n.getTitolo().equals(titolo);
            boolean stessoTimestamp = timestamp == null || timestamp.isEmpty() || n.getTimestamp().equals(timestamp);
            if (stessaEmail && stessoTitolo && stessoTimestamp) {
                notifiche.remove(i);
                return;
            }
        }
    }

    // === GESTIONE INDISPONIBILITA', FABBISOGNI E CONFIGURAZIONE DIPENDENTI ===

    public List<RichiestaIndisponibilita> getRichiesteIndisponibilita() {
        return new ArrayList<>(richiesteIndisponibilita);
    }

    public void salvaRichiestaIndisponibilita(RichiestaIndisponibilita r) {
        if (r == null) {
            return;
        }
        for (int i = 0; i < richiesteIndisponibilita.size(); i++) {
            if (richiesteIndisponibilita.get(i).getCodiceRichiesta().equalsIgnoreCase(r.getCodiceRichiesta())) {
                richiesteIndisponibilita.set(i, r);
                return;
            }
        }
        richiesteIndisponibilita.add(0, r);
    }

    public Map<String, FabbisognoTurno> getFabbisogniTurni() {
        if (fabbisogniTurni.isEmpty()) {
            for (DayOfWeek giorno : DayOfWeek.values()) {
                for (int fascia = 0; fascia < 5; fascia++) {
                    fabbisogniTurni.put(FabbisognoTurno.chiave(giorno, fascia),
                            FabbisognoTurno.predefinito(giorno, fascia));
                }
            }
        }
        Map<String, FabbisognoTurno> copia = new LinkedHashMap<>();
        for (Map.Entry<String, FabbisognoTurno> entry : fabbisogniTurni.entrySet()) {
            copia.put(entry.getKey(), entry.getValue().copia());
        }
        return copia;
    }

    public void salvaFabbisogniTurni(Map<String, FabbisognoTurno> nuovi) {
        if (nuovi == null) {
            return;
        }
        fabbisogniTurni.clear();
        for (Map.Entry<String, FabbisognoTurno> entry : nuovi.entrySet()) {
            fabbisogniTurni.put(entry.getKey(), entry.getValue().copia());
        }
    }

    public ConfigurazioneCoperturaFlessibile getCoperturaFlessibile() {
        return coperturaFlessibile.copia();
    }

    public void salvaCoperturaFlessibile(ConfigurazioneCoperturaFlessibile nuova) {
        if (nuova != null) {
            coperturaFlessibile = nuova.copia();
        }
    }

    public void salvaSnapshotSettimana(LocalDate lunediSettimana, List<Turno> snapshot) {
        if (lunediSettimana == null) {
            return;
        }
        if (snapshot == null) {
            snapshotPianificazioni.put(lunediSettimana, new ArrayList<>());
        } else {
            snapshotPianificazioni.put(lunediSettimana, new ArrayList<>(snapshot));
        }
    }

    public List<Turno> caricaSnapshotSettimana(LocalDate lunediSettimana) {
        if (lunediSettimana == null || !snapshotPianificazioni.containsKey(lunediSettimana)) {
            return null;
        }
        return new ArrayList<>(snapshotPianificazioni.get(lunediSettimana));
    }

    public void rimuoviSnapshotSettimana(LocalDate lunediSettimana) {
        if (lunediSettimana != null) {
            snapshotPianificazioni.remove(lunediSettimana);
        }
    }

    public void aggiornaConfigurazioneDipendente(String email,
                                                ConfigurazioneOreDipendente configurazioneOre,
                                                DisponibilitaDipendente disponibilita) {
        aggiornaConfigurazioneDipendente(email, configurazioneOre, disponibilita, null, null);
    }

    public void aggiornaConfigurazioneDipendente(String email,
                                                ConfigurazioneOreDipendente configurazioneOre,
                                                DisponibilitaDipendente disponibilita,
                                                Set<MansioneDipendente> mansioni,
                                                Boolean attivo) {
        Dipendente dip = trovaDipendentePerEmail(email);
        Integer maxTurni = dip != null ? dip.getMaxTurniSettimanali() : null;
        aggiornaConfigurazioneDipendente(email, configurazioneOre, disponibilita, mansioni, attivo, maxTurni);
    }

    public void aggiornaConfigurazioneDipendente(String email,
                                                ConfigurazioneOreDipendente configurazioneOre,
                                                DisponibilitaDipendente disponibilita,
                                                Set<MansioneDipendente> mansioni,
                                                Boolean attivo,
                                                Integer maxTurniSettimanali) {
        Dipendente dip = trovaDipendentePerEmail(email);
        if (dip == null) {
            return;
        }
        if (configurazioneOre != null) {
            dip.setConfigurazioneOre(configurazioneOre);
        }
        if (disponibilita != null) {
            dip.setDisponibilita(disponibilita);
        }
        if (mansioni != null && !mansioni.isEmpty()) {
            dip.setMansioni(mansioni);
        }
        if (attivo != null) {
            dip.setAttivo(attivo);
        }
        dip.setMaxTurniSettimanali(maxTurniSettimanali);
    }

    // === GESTIONE RECENSIONI ===

    public List<Recensione> getRecensioni() {
        return new ArrayList<>(recensioni);
    }

    public Recensione salvaRecensione(Recensione r) {
        if (r == null) {
            return null;
        }
        if (r.getCodiceRecensione() == null || r.getCodiceRecensione().isEmpty()) {
            r.setCodiceRecensione("REC-" + String.format("%02d", recensioni.size() + 1));
        }
        if (!aggiornaRecensioneEsistente(r)) {
            recensioni.add(0, r);
        }
        return r;
    }

    public void salvaRecensioneDaDb(Recensione r) {
        if (r == null) {
            return;
        }
        if (!aggiornaRecensioneEsistente(r)) {
            recensioni.add(r);
        }
    }

    private boolean aggiornaRecensioneEsistente(Recensione r) {
        for (int i = 0; i < recensioni.size(); i++) {
            if (recensioni.get(i).getCodiceRecensione().equalsIgnoreCase(r.getCodiceRecensione())) {
                recensioni.set(i, r);
                return true;
            }
        }
        return false;
    }

    public void rispondiRecensione(String codiceRecensione, String rispostaMaestro, String dataRisposta) {
        for (Recensione r : recensioni) {
            if (r.getCodiceRecensione().equalsIgnoreCase(codiceRecensione)) {
                r.setRispostaMaestro(rispostaMaestro);
                r.setDataRisposta(dataRisposta);
                return;
            }
        }
    }

    public void incrementaMiPiaceRecensione(String codiceRecensione) {
        for (Recensione r : recensioni) {
            if (r.getCodiceRecensione().equalsIgnoreCase(codiceRecensione)) {
                r.incrementaMiPiace();
                return;
            }
        }
    }
}
