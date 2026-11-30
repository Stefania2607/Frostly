package bean;

/**
 * Bean (POJO) per lo scambio della configurazione del generatore automatico di turni
 * tra controller grafico e controller applicativo senza esporre classi del package model.
 */
public class ConfigurazioneGenerazioneTurniBean {

    private String tipoGenerazione = "STANDARD_CATALOGO";
    private String modalita = "SOLO_SCOPERTI";
    private String priorita = "COPERTURA_PRIORITARIA";
    private int riposoMinimoOre = 11;
    private int durataMinimaOreFlessibile = 4;
    private int durataMassimaOreFlessibile = 8;
    private int incrementoMinutiFlessibile = 60;
    private int maxTurniGiorno = 1;
    private int intervalloPreferitoOre = 12;
    private long seedRigenerazione = 1L;

    public ConfigurazioneGenerazioneTurniBean() {
        // Costruttore vuoto POJO
    }

    public String getTipoGenerazione() {
        return tipoGenerazione;
    }

    public void setTipoGenerazione(String tipoGenerazione) {
        this.tipoGenerazione = tipoGenerazione;
    }

    public String getModalita() {
        return modalita;
    }

    public void setModalita(String modalita) {
        this.modalita = modalita;
    }

    public String getPriorita() {
        return priorita;
    }

    public void setPriorita(String priorita) {
        this.priorita = priorita;
    }

    public int getRiposoMinimoOre() {
        return riposoMinimoOre;
    }

    public void setRiposoMinimoOre(int riposoMinimoOre) {
        this.riposoMinimoOre = riposoMinimoOre;
    }

    public int getDurataMinimaOreFlessibile() {
        return durataMinimaOreFlessibile;
    }

    public void setDurataMinimaOreFlessibile(int durataMinimaOreFlessibile) {
        this.durataMinimaOreFlessibile = durataMinimaOreFlessibile;
    }

    public int getDurataMassimaOreFlessibile() {
        return durataMassimaOreFlessibile;
    }

    public void setDurataMassimaOreFlessibile(int durataMassimaOreFlessibile) {
        this.durataMassimaOreFlessibile = durataMassimaOreFlessibile;
    }

    public int getIncrementoMinutiFlessibile() {
        return incrementoMinutiFlessibile;
    }

    public void setIncrementoMinutiFlessibile(int incrementoMinutiFlessibile) {
        this.incrementoMinutiFlessibile = incrementoMinutiFlessibile;
    }

    public int getMaxTurniGiorno() {
        return maxTurniGiorno;
    }

    public void setMaxTurniGiorno(int maxTurniGiorno) {
        this.maxTurniGiorno = maxTurniGiorno;
    }

    public int getIntervalloPreferitoOre() {
        return intervalloPreferitoOre;
    }

    public void setIntervalloPreferitoOre(int intervalloPreferitoOre) {
        this.intervalloPreferitoOre = intervalloPreferitoOre;
    }

    public long getSeedRigenerazione() {
        return seedRigenerazione;
    }

    public void setSeedRigenerazione(long seedRigenerazione) {
        this.seedRigenerazione = seedRigenerazione;
    }
}
