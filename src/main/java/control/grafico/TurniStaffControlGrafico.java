package control.grafico;

import bean.AnteprimaAssegnazioneBean;
import bean.EmergenzaBean;
import bean.RichiestaIndisponibilitaBean;
import bean.RiepilogoOreDipendenteBean;
import bean.RiepilogoOreDipendenteBean.StatoMonteOre;
import bean.TurnoBean;
import control.applicativo.GestioneDipendentiApplicativo;
import control.applicativo.GestioneEmergenzeControl;
import control.applicativo.GestioneIndisponibilitaControl;
import control.applicativo.GestioneTurniApplicativo;
import frostly.exception.FrostlyException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import util.SessionManager;
import view.DisponibilitaStaffView;
import view.RichiesteIndisponibilitaView;
import view.TurniStaffView;

/**
 * Controller Grafico (Boundary) dedicato al calendario settimanale, alla pubblicazione manuale
 * dei turni, alle richieste di permesso/indisponibilita' e alla gestione delle emergenze.
 *
 * Il caso d'uso "Generate Shifts" e' gestito nella Boundary dedicata {@link GenerazioneTurniGrafico}.
 */
public class TurniStaffControlGrafico {

    private static final DateTimeFormatter FMT_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Label lblConteggioTurni;
    private final Label lblRiepilogoTurniDipendente;
    private final ListView<String> listaTurniDipendente;
    private final ListView<String> listaTuttiTurni;
    private final ComboBox<String> comboDipendenteTurno;
    private final ComboBox<String> comboGiornoTurno;
    private final TextField campoEmailDip;
    private final TextField campoGiorno;
    private final TextField campoOraInizio;
    private final TextField campoOraFine;

    private VBox boxCalendarioTurni;
    private DatePicker datePickerSettimana;
    private Label lblSettimanaAttiva;
    private VBox boxDisponibilitaStaff;
    private HBox boxKpiTurni;
    private Consumer<String> onConfiguraDipendente;

    private final BiConsumer<String, Boolean> onEsito;
    private final Runnable onRichiediAggiornamento;

    private LocalDate lunediSettimanaAttiva = LocalDate.now().with(DayOfWeek.MONDAY);
    private String filtroGiornoCorrente = "TUTTI";
    private boolean aggiornamentoPickerInCorso = false;

    public TurniStaffControlGrafico(Label lblConteggioTurni,
                                    Label lblRiepilogoTurniDipendente,
                                    ListView<String> listaTurniDipendente,
                                    ListView<String> listaTuttiTurni,
                                    ComboBox<String> comboDipendenteTurno,
                                    ComboBox<String> comboGiornoTurno,
                                    TextField campoEmailDip,
                                    TextField campoGiorno,
                                    TextField campoOraInizio,
                                    TextField campoOraFine,
                                    BiConsumer<String, Boolean> onEsito,
                                    Runnable onRichiediAggiornamento) {
        this.lblConteggioTurni = lblConteggioTurni;
        this.lblRiepilogoTurniDipendente = lblRiepilogoTurniDipendente;
        this.listaTurniDipendente = listaTurniDipendente;
        this.listaTuttiTurni = listaTuttiTurni;
        this.comboDipendenteTurno = comboDipendenteTurno;
        this.comboGiornoTurno = comboGiornoTurno;
        this.campoEmailDip = campoEmailDip;
        this.campoGiorno = campoGiorno;
        this.campoOraInizio = campoOraInizio;
        this.campoOraFine = campoOraFine;
        this.onEsito = onEsito;
        this.onRichiediAggiornamento = onRichiediAggiornamento;
    }

    public void legaPannelloDisponibilita(VBox boxDisponibilitaStaff,
                                          HBox boxKpiTurni,
                                          Consumer<String> onConfiguraDipendente) {
        this.boxDisponibilitaStaff = boxDisponibilitaStaff;
        this.boxKpiTurni = boxKpiTurni;
        this.onConfiguraDipendente = onConfiguraDipendente;
    }

    public void legaControlliCalendario(VBox boxCalendarioTurni,
                                        DatePicker datePickerSettimana,
                                        Label lblSettimanaAttiva) {
        this.boxCalendarioTurni = boxCalendarioTurni;
        this.datePickerSettimana = datePickerSettimana;
        this.lblSettimanaAttiva = lblSettimanaAttiva;

        if (this.datePickerSettimana != null) {
            this.aggiornamentoPickerInCorso = true;
            this.datePickerSettimana.setValue(lunediSettimanaAttiva);
            this.aggiornamentoPickerInCorso = false;
        }
    }

    public void inizializza() {
        GestioneDipendentiApplicativo dipendentiCtrl = new GestioneDipendentiApplicativo();

        if (comboDipendenteTurno != null) {
            comboDipendenteTurno.setItems(FXCollections.observableArrayList(dipendentiCtrl.getEmailTuttiDipendenti()));
            comboDipendenteTurno.setOnAction(e -> copiaValoreInCampo(comboDipendenteTurno, campoEmailDip));
        }

        if (comboGiornoTurno != null) {
            comboGiornoTurno.setItems(FXCollections.observableArrayList(
                    "Lunedi", "Martedi", "Mercoledi", "Giovedi", "Venerdi", "Sabato", "Domenica"));
            comboGiornoTurno.setOnAction(e -> copiaValoreInCampo(comboGiornoTurno, campoGiorno));
        }

        TurniStaffView.configuraCelleTurni(listaTuttiTurni, true);
        TurniStaffView.configuraCelleTurni(listaTurniDipendente, false);
    }

    public LocalDate getLunediSettimanaAttiva() {
        return lunediSettimanaAttiva;
    }

    public Window getOwnerWindow() {
        if (boxCalendarioTurni != null && boxCalendarioTurni.getScene() != null) {
            return boxCalendarioTurni.getScene().getWindow();
        }
        return null;
    }

    public void vaiASettimanaPrecedente() {
        lunediSettimanaAttiva = lunediSettimanaAttiva.minusWeeks(1);
        sincronizzaDatePicker();
        onRichiediAggiornamento.run();
    }

    public void vaiASettimanaSuccessiva() {
        lunediSettimanaAttiva = lunediSettimanaAttiva.plusWeeks(1);
        sincronizzaDatePicker();
        onRichiediAggiornamento.run();
    }

    public void vaiASettimanaCorrente() {
        lunediSettimanaAttiva = LocalDate.now().with(DayOfWeek.MONDAY);
        sincronizzaDatePicker();
        onRichiediAggiornamento.run();
    }

    public void onCambioDataPicker() {
        if (aggiornamentoPickerInCorso || datePickerSettimana == null || datePickerSettimana.getValue() == null) {
            return;
        }
        lunediSettimanaAttiva = datePickerSettimana.getValue().with(DayOfWeek.MONDAY);
        onRichiediAggiornamento.run();
    }

    public void pubblicaNuovoTurno() {
        try {
            String email = leggiTestoOSelezione(campoEmailDip, comboDipendenteTurno);
            String giorno = leggiTestoOSelezione(campoGiorno, comboGiornoTurno);

            if (email == null || email.isEmpty()) {
                onEsito.accept("⚠️ Seleziona prima un dipendente.", true);
                return;
            }
            if (giorno == null || giorno.isEmpty()) {
                onEsito.accept("⚠️ Seleziona il giorno della settimana per il turno.", true);
                return;
            }

            TurnoBean bean = new TurnoBean();
            bean.setEmailDipendente(email);
            bean.setData(giorno);
            bean.setOraInizio(campoOraInizio != null ? campoOraInizio.getText() : "07:00");
            bean.setOraFine(campoOraFine != null ? campoOraFine.getText() : "14:00");

            TurnoBean creato = new GestioneTurniApplicativo().pubblicaNuovoTurno(bean);
            onEsito.accept("✅ Turno pubblicato con successo: " + creato.getCodiceTurno()
                    + " (" + giorno + " " + bean.getOraInizio() + "-" + bean.getOraFine() + ")", false);
            onRichiediAggiornamento.run();
        } catch (FrostlyException ex) {
            onEsito.accept("⚠️ " + ex.getMessage(), true);
        }
    }

    public void presetMattina() {
        impostaOrari("07:00", "14:00");
    }

    public void presetPomeriggio() {
        impostaOrari("14:00", "20:00");
    }

    public void presetChiusura() {
        impostaOrari("20:00", "00:00");
    }

    public void impostaFiltroGiorno(String giorno) {
        this.filtroGiornoCorrente = giorno;
        onRichiediAggiornamento.run();
    }

    public void apriRichiestaIndisponibilitaDipendente(String emailDipendente) {
        Window owner = getOwnerWindow();
        GestioneIndisponibilitaControl indCtrl = new GestioneIndisponibilitaControl();
        List<RichiestaIndisponibilitaBean> mie = indCtrl.caricaRichiesteIndisponibilita(emailDipendente);
        RichiesteIndisponibilitaView.apriDialogDipendente(
                owner,
                mie,
                (data, motivazione) -> inviaRichiestaIndisponibilita(indCtrl, emailDipendente, data, motivazione));
    }

    public void apriGestionePermessiMaestro() {
        Window owner = getOwnerWindow();
        GestioneIndisponibilitaControl indCtrl = new GestioneIndisponibilitaControl();
        List<RichiestaIndisponibilitaBean> tutte = indCtrl.caricaRichiesteIndisponibilita(null);
        RichiesteIndisponibilitaView.apriDialogMaestro(
                owner,
                tutte,
                (codice, approva, nota) -> valutaRichiestaIndisponibilita(indCtrl, codice, approva, nota));
    }

    public void aggiornaListeTurni(GestioneTurniApplicativo turniCtrl, String emailUtente) {
        try {
            LocalDate domenicaSettimana = lunediSettimanaAttiva.plusDays(6);
            if (lblSettimanaAttiva != null) {
                lblSettimanaAttiva.setText("Lun " + lunediSettimanaAttiva.format(FMT_DATA)
                        + " – Dom " + domenicaSettimana.format(FMT_DATA));
            }

            List<TurnoBean> tuttiTurni = turniCtrl.visualizzaTuttiTurni();
            String ruolo = SessionManager.getInstance().getRuoloUtenteLoggato();
            boolean isMaestro = "MAESTRO_GELATAIO".equalsIgnoreCase(ruolo);

            if (boxCalendarioTurni != null) {
                TurniStaffView.popolaCalendarioSettimanale(
                        boxCalendarioTurni,
                        lunediSettimanaAttiva,
                        tuttiTurni,
                        isMaestro,
                        emailUtente,
                        (indGiorno, indFascia, chiaveDataGiorno, titoloGiornoEsteso) ->
                                apriDialogGestioneCellaMaestro(indGiorno, indFascia, chiaveDataGiorno, titoloGiornoEsteso, tuttiTurni),
                        turnoCliccato -> gestisciClickTurnoDaDipendente(turnoCliccato, emailUtente));
            }

            if (isMaestro && (boxDisponibilitaStaff != null || boxKpiTurni != null)) {
                aggiornaPannelloDisponibilitaEKpi(turniCtrl);
            }

            aggiornaTurniPersonali(turniCtrl, emailUtente);
            if (!isMaestro) {
                aggiornaTurniTotali(tuttiTurni);
            }
        } catch (FrostlyException ex) {
            onEsito.accept("⚠️ Impossibile aggiornare i turni: " + ex.getMessage(), true);
        }
    }

    private void aggiornaPannelloDisponibilitaEKpi(GestioneTurniApplicativo turniCtrl) throws FrostlyException {
        List<RiepilogoOreDipendenteBean> riepiloghi = turniCtrl.calcolaRiepiloghiOreSettimana(lunediSettimanaAttiva);
        DisponibilitaStaffView.popolaPannelloDisponibilita(
                boxDisponibilitaStaff, riepiloghi, onConfiguraDipendente);

        int turniSett = 0;
        double oreTot = 0.0;
        int alertCount = 0;
        int attivi = 0;
        for (RiepilogoOreDipendenteBean r : riepiloghi) {
            turniSett += r.getNumeroTurniSettimana();
            oreTot += r.getOreAssegnate();
            if (r.getNumeroTurniSettimana() > 0) {
                attivi++;
            }
            if (r.getStato() == StatoMonteOre.OLTRE_MASSIMO
                    || r.getStato() == StatoMonteOre.CONFIGURAZIONE_RICHIESTA) {
                alertCount++;
            }
        }

        DisponibilitaStaffView.popolaBarraKpiSettimana(
                boxKpiTurni, turniSett, attivi, oreTot, alertCount);

        if (lblConteggioTurni != null) {
            int permessiInAttesa = new GestioneIndisponibilitaControl().contaRichiesteIndisponibilitaInAttesa();
            StringBuilder summary = new StringBuilder();
            summary.append(turniSett).append(" turni · ")
                    .append(RiepilogoOreDipendenteBean.formattaOre(oreTot)).append(" h");
            if (alertCount > 0) {
                summary.append(" · ").append(alertCount).append(" avvisi");
            }
            if (permessiInAttesa > 0) {
                String etichettaPermessi = permessiInAttesa == 1 ? " permesso" : " permessi";
                summary.append(" · ").append(permessiInAttesa).append(etichettaPermessi);
            }
            lblConteggioTurni.setText(summary.toString());
        }
    }

    private void inviaRichiestaIndisponibilita(GestioneIndisponibilitaControl indCtrl,
                                               String emailDipendente,
                                               LocalDate data,
                                               String motivazione) {
        try {
            RichiestaIndisponibilitaBean creata =
                    indCtrl.inviaRichiestaIndisponibilita(emailDipendente, data, motivazione);
            onEsito.accept("📨 Richiesta " + creata.getCodiceRichiesta()
                    + " inviata al Maestro per il " + data.format(FMT_DATA)
                    + " (in attesa di approvazione).", false);
            onRichiediAggiornamento.run();
        } catch (FrostlyException ex) {
            onEsito.accept("⚠️ " + ex.getMessage(), true);
        }
    }

    private void valutaRichiestaIndisponibilita(GestioneIndisponibilitaControl indCtrl,
                                                String codice,
                                                boolean approva,
                                                String nota) {
        try {
            String esito = indCtrl.valutaRichiestaIndisponibilita(codice, approva, nota);
            onEsito.accept(esito, false);
            onRichiediAggiornamento.run();
        } catch (FrostlyException ex) {
            onEsito.accept("⚠️ " + ex.getMessage(), true);
        }
    }

    private void apriDialogGestioneCellaMaestro(int indiceGiorno,
                                                int indiceFascia,
                                                String chiaveDataGiorno,
                                                String titoloGiornoEsteso,
                                                List<TurnoBean> tuttiTurni) {
        String oraInizio = TurniStaffView.FASCE_ORARIE[indiceFascia][0];
        String oraFine = TurniStaffView.FASCE_ORARIE[indiceFascia][1];
        String rangeLabel = TurniStaffView.FASCE_ORARIE[indiceFascia][2];

        LocalDate dataGiorno = lunediSettimanaAttiva.plusDays(indiceGiorno);
        boolean isSettimanaCorrente = lunediSettimanaAttiva.equals(LocalDate.now().with(DayOfWeek.MONDAY));

        List<TurnoBean> turniCella = TurniStaffView.filtraTurniPerCella(
                tuttiTurni, indiceGiorno, dataGiorno, isSettimanaCorrente, indiceFascia, oraInizio, oraFine);

        GestioneTurniApplicativo turniCtrl = new GestioneTurniApplicativo();
        GestioneEmergenzeControl emergenzeCtrl = new GestioneEmergenzeControl();
        List<String> dipendentiFormattati = new GestioneDipendentiApplicativo().getDipendentiFormattati();
        Window owner = getOwnerWindow();

        TurniStaffView.apriPopupGestioneIncrocioMaestro(
                owner,
                titoloGiornoEsteso,
                rangeLabel,
                turniCella,
                dipendentiFormattati,
                emergenzeCtrl::trovaEmergenzaAttivaPerTurno,
                emailSel -> calcolaAnteprimaAssegnazione(turniCtrl, emailSel, dataGiorno, oraInizio, oraFine),
                (email, bloccato) -> assegnaTurnoInCella(
                        turniCtrl, email, chiaveDataGiorno, oraInizio, oraFine, bloccato, titoloGiornoEsteso, rangeLabel),
                (codTurno, statoBlocco) -> aggiornaBloccoTurno(turniCtrl, codTurno, statoBlocco),
                codTurno -> rimuoviTurnoDalCalendario(turniCtrl, codTurno),
                (codEmergenza, emailSostituto, nota) -> approvaEmergenza(emergenzeCtrl, codEmergenza, emailSostituto, nota),
                (codEmergenza, notaRifiuto) -> rifiutaEmergenza(emergenzeCtrl, codEmergenza, notaRifiuto));
    }

    private AnteprimaAssegnazioneBean calcolaAnteprimaAssegnazione(GestioneTurniApplicativo turniCtrl,
                                                              String emailSel,
                                                              LocalDate dataGiorno,
                                                              String oraInizio,
                                                              String oraFine) {
        try {
            return turniCtrl.calcolaAnteprimaAssegnazione(
                    emailSel, lunediSettimanaAttiva, dataGiorno, oraInizio, oraFine);
        } catch (FrostlyException ex) {
            onEsito.accept("⚠️ Impossibile calcolare l'anteprima assegnazione: " + ex.getMessage(), true);
            return null;
        }
    }

    private void assegnaTurnoInCella(GestioneTurniApplicativo turniCtrl,
                                     String emailDaAssegnare,
                                     String chiaveDataGiorno,
                                     String oraInizio,
                                     String oraFine,
                                     Boolean bloccato,
                                     String titoloGiornoEsteso,
                                     String rangeLabel) {
        try {
            TurnoBean nuovo = new TurnoBean();
            nuovo.setEmailDipendente(emailDaAssegnare);
            nuovo.setData(chiaveDataGiorno);
            nuovo.setOraInizio(oraInizio);
            nuovo.setOraFine(oraFine);
            nuovo.setBloccato(Boolean.TRUE.equals(bloccato));

            TurnoBean creato = turniCtrl.pubblicaNuovoTurno(nuovo);
            String infoBlocco = creato.isBloccato() ? " (🔒 bloccato)" : "";
            onEsito.accept("✅ Turno " + creato.getCodiceTurno() + infoBlocco
                    + " assegnato a " + creato.getNomeDipendente()
                    + " per " + titoloGiornoEsteso + " (" + rangeLabel + ").", false);
            onRichiediAggiornamento.run();
        } catch (FrostlyException ex) {
            onEsito.accept("⚠️ " + ex.getMessage(), true);
        }
    }

    private void aggiornaBloccoTurno(GestioneTurniApplicativo turniCtrl,
                                     String codiceTurnoBlocco,
                                     boolean nuovoStatoBlocco) {
        try {
            turniCtrl.impostaBloccoTurno(codiceTurnoBlocco, nuovoStatoBlocco);
            String messaggio;
            if (nuovoStatoBlocco) {
                messaggio = "🔒 Turno " + codiceTurnoBlocco + " bloccato: il generatore non lo modificherà.";
            } else {
                messaggio = "🔓 Turno " + codiceTurnoBlocco + " sbloccato.";
            }
            onEsito.accept(messaggio, false);
            onRichiediAggiornamento.run();
        } catch (FrostlyException ex) {
            onEsito.accept("⚠️ " + ex.getMessage(), true);
        }
    }

    private void rimuoviTurnoDalCalendario(GestioneTurniApplicativo turniCtrl,
                                           String codiceTurnoDaRimuovere) {
        try {
            turniCtrl.eliminaTurno(codiceTurnoDaRimuovere);
            onEsito.accept("🗑️ Turno " + codiceTurnoDaRimuovere + " rimosso dal calendario.", false);
            onRichiediAggiornamento.run();
        } catch (FrostlyException ex) {
            onEsito.accept("⚠️ " + ex.getMessage(), true);
        }
    }

    private void approvaEmergenza(GestioneEmergenzeControl emergenzeCtrl,
                                  String codEmergenza,
                                  String emailSostituto,
                                  String nota) {
        try {
            EmergenzaBean risolta = emergenzeCtrl.approvaEmergenzaConSostituto(codEmergenza, emailSostituto, nota);
            onEsito.accept("✔ Emergenza " + risolta.getCodiceEmergenza()
                    + " approvata! Turno riassegnato a " + risolta.getNomeSostituto() + ".", false);
            onRichiediAggiornamento.run();
        } catch (FrostlyException ex) {
            onEsito.accept("⚠️ " + ex.getMessage(), true);
        }
    }

    private void rifiutaEmergenza(GestioneEmergenzeControl emergenzeCtrl,
                                  String codEmergenza,
                                  String notaRifiuto) {
        try {
            emergenzeCtrl.rifiutaEmergenza(codEmergenza, notaRifiuto);
            onEsito.accept("✕ Emergenza " + codEmergenza + " rifiutata.", false);
            onRichiediAggiornamento.run();
        } catch (FrostlyException ex) {
            onEsito.accept("⚠️ " + ex.getMessage(), true);
        }
    }

    private void gestisciClickTurnoDaDipendente(TurnoBean turnoCliccato, String emailUtenteLoggato) {
        if (turnoCliccato == null) {
            return;
        }
        if (emailUtenteLoggato == null || !emailUtenteLoggato.equalsIgnoreCase(turnoCliccato.getEmailDipendente())) {
            onEsito.accept("ℹ️ Turno assegnato a " + turnoCliccato.getNomeDipendente()
                    + ". Seleziona un tuo turno (evidenziato in verde ⭐) per reclamare un problema o chiedere modifiche.", false);
            return;
        }

        Window owner = getOwnerWindow();
        TurniStaffView.apriPopupEmergenzaDipendente(
                owner,
                turnoCliccato,
                motivazione -> inviaSegnalazioneEmergenza(turnoCliccato, emailUtenteLoggato, motivazione));
    }

    private void inviaSegnalazioneEmergenza(TurnoBean turnoCliccato,
                                            String emailUtenteLoggato,
                                            String motivazione) {
        try {
            EmergenzaBean emBean = new EmergenzaBean();
            emBean.setCodiceTurno(turnoCliccato.getCodiceTurno());
            emBean.setEmailRichiedente(emailUtenteLoggato);
            emBean.setMotivazione(motivazione);

            EmergenzaBean creata = new GestioneEmergenzeControl().segnalaEmergenzaTurno(emBean);
            onEsito.accept("🚨 Emergenza " + creata.getCodiceEmergenza() + " inviata al Maestro per il turno "
                    + turnoCliccato.getCodiceTurno() + " (" + turnoCliccato.getData() + ").", false);
            onRichiediAggiornamento.run();
        } catch (FrostlyException ex) {
            onEsito.accept("⚠️ " + ex.getMessage(), true);
        }
    }

    private void aggiornaTurniPersonali(GestioneTurniApplicativo turniCtrl, String emailUtente)
            throws FrostlyException {
        List<TurnoBean> turniMiei = turniCtrl.visualizzaTurniDipendente(emailUtente);
        ordinaTurni(turniMiei);

        if (listaTurniDipendente != null) {
            listaTurniDipendente.getItems().clear();
            for (TurnoBean t : turniMiei) {
                listaTurniDipendente.getItems().add(formattaRigaTurno(t));
            }
        }

        double oreSettimana = turniCtrl.calcolaOreDipendenteNellaSettimana(
                emailUtente, turniMiei, lunediSettimanaAttiva);
        int turniSettimana = turniCtrl.contaTurniDipendenteNellaSettimana(
                emailUtente, turniMiei, lunediSettimanaAttiva);
        if (lblRiepilogoTurniDipendente != null) {
            lblRiepilogoTurniDipendente.setText("📅 Tuoi turni nella settimana: " + turniSettimana
                    + " (" + RiepilogoOreDipendenteBean.formattaOre(oreSettimana)
                    + " ore) • Clicca su un tuo turno (⭐) nel calendario per segnalare un problema");
        }
    }

    private void aggiornaTurniTotali(List<TurnoBean> tuttiTurni) {
        ordinaTurni(tuttiTurni);
        if (listaTuttiTurni != null) {
            listaTuttiTurni.getItems().clear();
        }

        int conteggioMostrati = 0;
        int emergenze = 0;
        for (TurnoBean t : tuttiTurni) {
            if ("IN_EMERGENZA".equalsIgnoreCase(t.getStato())) {
                emergenze++;
            }
            if ("TUTTI".equalsIgnoreCase(filtroGiornoCorrente)
                    || normalizzaGiorno(t.getData()).contains(normalizzaGiorno(filtroGiornoCorrente))) {
                if (listaTuttiTurni != null) {
                    listaTuttiTurni.getItems().add(formattaRigaTurno(t));
                }
                conteggioMostrati++;
            }
        }
        if (lblConteggioTurni != null) {
            String statoEmergenze;
            if (emergenze > 0) {
                statoEmergenze = " • 🚨 " + emergenze + " emergenze attive";
            } else {
                statoEmergenze = " • ✅ Nessuna emergenza";
            }
            lblConteggioTurni.setText("Totale turni pianificati: " + conteggioMostrati + statoEmergenze);
        }
    }

    private void sincronizzaDatePicker() {
        if (datePickerSettimana != null) {
            aggiornamentoPickerInCorso = true;
            datePickerSettimana.setValue(lunediSettimanaAttiva);
            aggiornamentoPickerInCorso = false;
        }
    }

    private void copiaValoreInCampo(ComboBox<String> combo, TextField campo) {
        if (combo != null && combo.getValue() != null && campo != null) {
            campo.setText(combo.getValue());
        }
    }

    private String leggiTestoOSelezione(TextField campo, ComboBox<String> combo) {
        if (campo != null && campo.getText() != null && !campo.getText().trim().isEmpty()) {
            return campo.getText().trim();
        }
        if (combo != null && combo.getValue() != null) {
            return combo.getValue().trim();
        }
        return null;
    }

    private void impostaOrari(String inizio, String fine) {
        if (campoOraInizio != null) {
            campoOraInizio.setText(inizio);
        }
        if (campoOraFine != null) {
            campoOraFine.setText(fine);
        }
    }

    private String formattaRigaTurno(TurnoBean t) {
        return t.getCodiceTurno() + " | " + t.getData()
                + " | " + t.getOraInizio() + " - " + t.getOraFine() + " | "
                + t.getNomeDipendente() + " | " + t.getStato();
    }

    private static void ordinaTurni(List<TurnoBean> lista) {
        lista.sort((t1, t2) -> {
            int g1 = indiceGiorno(t1.getData());
            int g2 = indiceGiorno(t2.getData());
            if (g1 != g2) {
                return Integer.compare(g1, g2);
            }
            return t1.getOraInizio().compareTo(t2.getOraInizio());
        });
    }

    private static int indiceGiorno(String g) {
        if (g == null) {
            return 7;
        }
        String s = g.toLowerCase(Locale.ROOT).replace("ì", "i");
        if (s.contains("lun")) return 0;
        if (s.contains("mar")) return 1;
        if (s.contains("mer")) return 2;
        if (s.contains("gio")) return 3;
        if (s.contains("ven")) return 4;
        if (s.contains("sab")) return 5;
        if (s.contains("dom")) return 6;
        return 7;
    }

    private static String normalizzaGiorno(String g) {
        if (g == null) {
            return "";
        }
        return g.toLowerCase(Locale.ROOT).replace("ì", "i").trim();
    }
}
