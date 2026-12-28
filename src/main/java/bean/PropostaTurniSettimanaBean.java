package bean;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import model.ConfigurazioneGenerazioneTurni;

/**
 * Rappresenta una proposta temporanea di pianificazione settimanale generata dal motore.
 * Non modifica i dati ufficiali finche' l'amministratore non conferma esplicitamente.
 */
public class PropostaTurniSettimanaBean {

    private LocalDate lunediSettimana;
    private ConfigurazioneGenerazioneTurni configurazioneUsata;
    private String improntaVersioneOriginale;  //Serve a evitare di sovrascrivere inconsapevolmente
    // modifiche successive alla generazione

    //Lista che contiene turni generati dal motore, non ancora confermati dall'admin.
    private List<TurnoBean> turniProposti = new ArrayList<>();

    //Turni originali prima di eventuali modifiche o inserimenti, la conserviamo per poter
    //confrontare la situazione originale con quella proposta
    private List<TurnoBean> turniOriginaliSettimana = new ArrayList<>();

    //Lista che contiene il riepilogo completo (ore lavorative, obiettivo e stato monte ore) di ciascun dipendente.
    private List<RiepilogoOreDipendenteBean> riepiloghiDipendenti = new ArrayList<>();

    // ** Attributi relativi alla copertura ** //
    private int postiRichiestiTotali; //Numero complessivo di posti di lavoro da coprire nella settimana.
    private int postiCopertiTotali;  //Numero di posti effettivamente coperti dalla proposta

    // ** Attributi relativi alle modifiche ** //
    private int turniAggiunti;
    private int turniRimossi;
    private int turniMantenuti;

    // ** Attributi relativi agli avvisi ** //
    private List<String> turniScoperti = new ArrayList<>();
    private List<String> avvisi = new ArrayList<>();
    private List<String> suggerimenti = new ArrayList<>();
    private List<String> dipendentiEsclusiNonConfigurati = new ArrayList<>();

    // ** Attributi relativi alle fasce ** //
    // Tutte le fasce orarie di turni richiedono un minimo numero di personale.
    // Servono a distinguere tre situazioni in cui ci si può trovare.
    private int fasceCompletamenteCoperte;
    private int fasceParzialmenteScoperte;
    private int fasceSenzaPersonale;

    private boolean haViolazioniInderogabili;

    // E' un getter che restituisce la data del lunedì della settimana a cui
    //appartiene la proposta.
    public LocalDate getLunediSettimana() {
        return lunediSettimana;
    }

    // E' un setter che permette di valorizzare l'attributo lunediSettimana
    public void setLunediSettimana(LocalDate lunediSettimana) {
        this.lunediSettimana = lunediSettimana;
    }

    //Restituisce il riferimento all'oggetto ConfigurazioneGenerazioneTurni
    //contenente le regole utilizzate durante la generazione.
    public ConfigurazioneGenerazioneTurni getConfigurazioneUsata() {
        return configurazioneUsata;
    }

    //Memorizza nel bean il riferimento alla configurazione utilizzata dal motore.
    public void setConfigurazioneUsata(ConfigurazioneGenerazioneTurni configurazioneUsata) {
        this.configurazioneUsata = configurazioneUsata;
    }

    // Restituisce l'impronta della pianificazione originale.
    //l'applicativo la usa durante la conferma per verificare
    //se i turni ufficiali sono cambiati nel mentre.
    public String getImprontaVersioneOriginale() {
        return improntaVersioneOriginale;
    }

    //Memorizza l'impronta originale nel Bean
    public void setImprontaVersioneOriginale(String improntaVersioneOriginale) {
        this.improntaVersioneOriginale = improntaVersioneOriginale;
    }

    //Restituisce il riferimento alla lista dei turni proposti dal motore di pianificazione.
    public List<TurnoBean> getTurniProposti() {
        return turniProposti;
    }

    //Se la lista ricevuta esiste, ne crea una copia superficiale; altrimenti inizializza una lista vuota (evita null).
    public void setTurniProposti(List<TurnoBean> turniProposti) {
        if (turniProposti != null) {
            this.turniProposti = new ArrayList<>(turniProposti);
        } else {
            this.turniProposti = new ArrayList<>();
        }
    }

    public List<TurnoBean> getTurniOriginaliSettimana() {
        return turniOriginaliSettimana;
    }

    public void setTurniOriginaliSettimana(List<TurnoBean> turniOriginaliSettimana) {
        if (turniOriginaliSettimana != null) {
            this.turniOriginaliSettimana = new ArrayList<>(turniOriginaliSettimana);
        } else {
            this.turniOriginaliSettimana = new ArrayList<>();
        }
    }

    public List<RiepilogoOreDipendenteBean> getRiepiloghiDipendenti() {
        return riepiloghiDipendenti;
    }

    public void setRiepiloghiDipendenti(List<RiepilogoOreDipendenteBean> riepiloghiDipendenti) {
        if (riepiloghiDipendenti != null) {
            this.riepiloghiDipendenti = new ArrayList<>(riepiloghiDipendenti);
        } else {
            this.riepiloghiDipendenti = new ArrayList<>();
        }
    }

    public int getPostiRichiestiTotali() {
        return postiRichiestiTotali;
    }

    public void setPostiRichiestiTotali(int postiRichiestiTotali) {
        this.postiRichiestiTotali = postiRichiestiTotali;
    }

    public int getPostiCopertiTotali() {
        return postiCopertiTotali;
    }

    public void setPostiCopertiTotali(int postiCopertiTotali) {
        this.postiCopertiTotali = postiCopertiTotali;
    }

    public double getPercentualeCopertura() {
        if (postiRichiestiTotali <= 0) {
            return 100.0;
        }
        return Math.min(100.0, Math.round((postiCopertiTotali * 1000.0) / postiRichiestiTotali) / 10.0);
    }

    public int getTurniAggiunti() {
        return turniAggiunti;
    }

    public void setTurniAggiunti(int turniAggiunti) {
        this.turniAggiunti = turniAggiunti;
    }

    public int getTurniRimossi() {
        return turniRimossi;
    }

    public void setTurniRimossi(int turniRimossi) {
        this.turniRimossi = turniRimossi;
    }

    public int getTurniMantenuti() {
        return turniMantenuti;
    }

    public void setTurniMantenuti(int turniMantenuti) {
        this.turniMantenuti = turniMantenuti;
    }

    public List<String> getTurniScoperti() {
        return turniScoperti;
    }

    public void setTurniScoperti(List<String> turniScoperti) {
        if (turniScoperti != null) {
            this.turniScoperti = new ArrayList<>(turniScoperti);
        } else {
            this.turniScoperti = new ArrayList<>();
        }
    }

    public List<String> getAvvisi() {
        return avvisi;
    }

    public void setAvvisi(List<String> avvisi) {
        if (avvisi != null) {
            this.avvisi = new ArrayList<>(avvisi);
        } else {
            this.avvisi = new ArrayList<>();
        }
    }

    public List<String> getSuggerimenti() {
        return suggerimenti;
    }

    public void setSuggerimenti(List<String> suggerimenti) {
        if (suggerimenti != null) {
            this.suggerimenti = new ArrayList<>(suggerimenti);
        } else {
            this.suggerimenti = new ArrayList<>();
        }
    }

    public List<String> getDipendentiEsclusiNonConfigurati() {
        return dipendentiEsclusiNonConfigurati;
    }

    public void setDipendentiEsclusiNonConfigurati(List<String> dipendentiEsclusiNonConfigurati) {
        if (dipendentiEsclusiNonConfigurati != null) {
            this.dipendentiEsclusiNonConfigurati = new ArrayList<>(dipendentiEsclusiNonConfigurati);
        } else {
            this.dipendentiEsclusiNonConfigurati = new ArrayList<>();
        }
    }

    public int getFasceCompletamenteCoperte() {
        return fasceCompletamenteCoperte;
    }

    public void setFasceCompletamenteCoperte(int fasceCompletamenteCoperte) {
        this.fasceCompletamenteCoperte = fasceCompletamenteCoperte;
    }

    public int getFasceParzialmenteScoperte() {
        return fasceParzialmenteScoperte;
    }

    public void setFasceParzialmenteScoperte(int fasceParzialmenteScoperte) {
        this.fasceParzialmenteScoperte = fasceParzialmenteScoperte;
    }

    public int getFasceSenzaPersonale() {
        return fasceSenzaPersonale;
    }

    public void setFasceSenzaPersonale(int fasceSenzaPersonale) {
        this.fasceSenzaPersonale = fasceSenzaPersonale;
    }

    public boolean isHaViolazioniInderogabili() {
        return haViolazioniInderogabili;
    }

    public void setHaViolazioniInderogabili(boolean haViolazioniInderogabili) {
        this.haViolazioniInderogabili = haViolazioniInderogabili;
    }
}
