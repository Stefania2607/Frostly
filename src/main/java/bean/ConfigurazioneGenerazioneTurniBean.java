package bean;

/**
 * Bean per lo scambio della configurazione del generatore automatico di turni
 * tra controller grafico e controller applicativo senza esporre classi del package model.
 */
public class ConfigurazioneGenerazioneTurniBean {

    private String modalita = "SOLO_SCOPERTI";
    private String priorita = "COPERTURA_PRIORITARIA";
    private int riposoMinimoOre = 11;
    private int maxTurniGiorno = 1;
    private int intervalloPreferitoOre = 12;
    private long seedRigenerazione = 1L;

    public ConfigurazioneGenerazioneTurniBean() {
        // Costruttore vuoto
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
