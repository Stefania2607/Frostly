package bean;

import frostly.exception.DatiNonValidiException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import model.ConfigurazioneOreDipendente;
import model.DisponibilitaDipendente;
import model.MansioneDipendente;
import model.ModalitaMonteOre;

/**
 * JavaBean di trasporto per i profili dei dipendenti verso le Boundary (GUI/CLI).
 * Non espone credenziali o password dell'Entity Dipendente.
 */
public class DipendenteBean {

    private String nome;
    private String cognome;
    private String email;
    private boolean attivo = true;
    private Integer maxTurniSettimanali;
    private ConfigurazioneOreDipendente configurazioneOre = ConfigurazioneOreDipendente.nonConfigurato();
    private DisponibilitaDipendente disponibilita = new DisponibilitaDipendente();
    private Set<MansioneDipendente> mansioni = EnumSet.of(MansioneDipendente.BANCO);

    //Costruttore
    public DipendenteBean() {
    }

    public DipendenteBean(String nome, String cognome, String email, boolean attivo,
                          Integer maxTurniSettimanali,
                          ConfigurazioneOreDipendente configurazioneOre,
                          DisponibilitaDipendente disponibilita,
                          Set<MansioneDipendente> mansioni) {
        this.nome = nome;
        this.cognome = cognome;
        this.email = email;
        this.attivo = attivo;
        this.maxTurniSettimanali = maxTurniSettimanali;
        this.configurazioneOre = configurazioneOre != null ? configurazioneOre : ConfigurazioneOreDipendente.nonConfigurato();
        this.disponibilita = disponibilita != null ? disponibilita : new DisponibilitaDipendente();
        if (mansioni != null && !mansioni.isEmpty()) {
            this.mansioni = EnumSet.copyOf(mansioni);
        }
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCognome() {
        return cognome;
    }

    public void setCognome(String cognome) {
        this.cognome = cognome;
    }

    public String getNomeCompleto() {
        String n = nome != null ? nome.trim() : "";
        String c = cognome != null ? cognome.trim() : "";
        return (n + " " + c).trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isAttivo() {
        return attivo;
    }

    public void setAttivo(boolean attivo) {
        this.attivo = attivo;
    }

    public Integer getMaxTurniSettimanali() {
        return maxTurniSettimanali;
    }

    public void setMaxTurniSettimanali(Integer maxTurniSettimanali) {
        this.maxTurniSettimanali = (maxTurniSettimanali != null && maxTurniSettimanali > 0) ? maxTurniSettimanali : null;
    }

    public boolean hasLimiteMaxTurni() {
        return maxTurniSettimanali != null && maxTurniSettimanali > 0;
    }

    public Set<MansioneDipendente> getMansioni() {
        return EnumSet.copyOf(mansioni);
    }

    public void setMansioni(Set<MansioneDipendente> mansioni) {
        if (mansioni != null && !mansioni.isEmpty()) {
            this.mansioni = EnumSet.copyOf(mansioni);
        }
    }

    public boolean haMansione(MansioneDipendente mansione) {
        return mansione != null && mansioni.contains(mansione);
    }

    public ConfigurazioneOreDipendente getConfigurazioneOre() {
        return configurazioneOre;
    }

    public void setConfigurazioneOre(ConfigurazioneOreDipendente configurazioneOre) {
        this.configurazioneOre = configurazioneOre != null ? configurazioneOre : ConfigurazioneOreDipendente.nonConfigurato();
    }

    public DisponibilitaDipendente getDisponibilita() {
        return disponibilita;
    }

    public void setDisponibilita(DisponibilitaDipendente disponibilita) {
        this.disponibilita = disponibilita != null ? disponibilita : new DisponibilitaDipendente();
    }

    public boolean isOreConfigurate() {
        return configurazioneOre != null && configurazioneOre.isConfigurato();
    }

    public boolean isIntervalloOre() {
        return configurazioneOre != null && configurazioneOre.getModalita() == ModalitaMonteOre.INTERVALLO;
    }

    public double getOreMinime() {
        if (configurazioneOre == null || configurazioneOre.getOreMinime() == null) {
            return 0.0;
        }
        return configurazioneOre.getOreMinime();
    }

    public double getOreMassime() {
        if (configurazioneOre == null || configurazioneOre.getOreMassime() == null) {
            return 0.0;
        }
        return configurazioneOre.getOreMassime();
    }

    public double getTolleranzaSotto() {
        return configurazioneOre != null ? configurazioneOre.getTolleranzaSotto() : 0.0;
    }

    public double getTolleranzaSopra() {
        return configurazioneOre != null ? configurazioneOre.getTolleranzaSopra() : 0.0;
    }

    public String getEtichettaObiettivoOre() {
        return configurazioneOre != null ? configurazioneOre.getEtichettaObiettivo() : "Non configurato";
    }

    public void impostaOreFisse(double ore, double tolleranza) throws DatiNonValidiException {
        this.configurazioneOre = ConfigurazioneOreDipendente.oreFisse(ore, tolleranza);
    }

    public void impostaOreIntervallo(double min, double max, double tollSotto, double tollSopra)
            throws DatiNonValidiException {
        this.configurazioneOre = ConfigurazioneOreDipendente.intervallo(min, max, tollSotto, tollSopra);
    }

    public boolean haMansioneCodice(String codice) {
        if (codice == null || codice.isBlank()) {
            return false;
        }
        try {
            return haMansione(MansioneDipendente.valueOf(codice.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    public void impostaMansioniCodici(Set<String> codici) {
        EnumSet<MansioneDipendente> nuove = EnumSet.noneOf(MansioneDipendente.class);
        if (codici != null) {
            for (String codice : codici) {
                if (codice == null || codice.isBlank()) {
                    continue;
                }
                try {
                    nuove.add(MansioneDipendente.valueOf(codice.trim().toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException ignored) {
                    // Ignora codici mansione non riconosciuti
                }
            }
        }
        if (nuove.isEmpty()) {
            nuove.add(MansioneDipendente.BANCO);
        }
        this.mansioni = nuove;
    }

    public String getFasciaGiornoCodice(DayOfWeek giorno) {
        return disponibilita.getFasciaGiorno(giorno);
    }

    public Set<LocalDate> getDateNonDisponibili() {
        return new LinkedHashSet<>(disponibilita.getDateNonDisponibili());
    }

    public boolean isFasciaAbilitata(int indiceFascia) {
        return disponibilita.isFasciaAbilitata(indiceFascia);
    }

    public boolean hasLimiteTurniLunghi() {
        return disponibilita.hasLimiteTurniLunghi();
    }

    public Integer getMaxTurniLunghiSettimana() {
        return disponibilita.getMaxTurniLunghiSettimana();
    }

    public String getRiepilogoDisponibilita() {
        return disponibilita.getRiepilogoSintetico();
    }

    public String getDisponibilitaSerializzata() {
        return disponibilita.serializza();
    }

    public void aggiornaDisponibilita(Map<DayOfWeek, String> fasceGiorni,
                                       Set<LocalDate> dateNonDisponibili,
                                       Set<Integer> fasceAbilitate,
                                       Integer maxTurniLunghi) {
        DisponibilitaDipendente precedente = this.disponibilita;
        DisponibilitaDipendente nuova = new DisponibilitaDipendente();
        if (fasceGiorni != null) {
            for (Map.Entry<DayOfWeek, String> entry : fasceGiorni.entrySet()) {
                nuova.impostaGiorno(entry.getKey(), entry.getValue());
            }
        }
        if (dateNonDisponibili != null) {
            for (LocalDate dt : dateNonDisponibili) {
                nuova.aggiungiDataIndisponibile(dt);
            }
        }
        if (precedente != null) {
            for (LocalDate dt : precedente.getFeriePermessi()) {
                nuova.aggiungiFeriePermesso(dt);
            }
            for (Map.Entry<DayOfWeek, String> ePref : precedente.getPreferenzeGiorni().entrySet()) {
                nuova.impostaPreferenzaGiorno(ePref.getKey(), ePref.getValue());
            }
        }
        if (fasceAbilitate != null && !fasceAbilitate.isEmpty()) {
            nuova.setFasceAbilitate(fasceAbilitate);
        }
        nuova.setMaxTurniLunghiSettimana(maxTurniLunghi);
        this.disponibilita = nuova;
    }

    public static DipendenteBean daDisponibilitaSerializzata(String serializzata) {
        DipendenteBean bean = new DipendenteBean();
        if (serializzata != null && !serializzata.isBlank()) {
            bean.setDisponibilita(DisponibilitaDipendente.deserializza(serializzata));
        } else {
            bean.setDisponibilita(DisponibilitaDipendente.tuttoDisponibile());
        }
        return bean;
    }
}
