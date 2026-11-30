package bean;

/**
 * Bean (POJO) che trasporta dal controller grafico al controller applicativo
 * la configurazione monte ore, disponibilita' e limite turni per un nuovo dipendente,
 * senza esporre entita' del package model al livello grafico.
 */
public class ConfigurazioneNuovoDipendenteBean {

    private boolean intervallo;
    private double oreMin;
    private double oreMax;
    private double oreFisse;
    private Integer maxTurniSettimanali;
    private String disponibilitaSerializzata;
    private String etichettaObiettivo;

    public ConfigurazioneNuovoDipendenteBean() {
        // Costruttore vuoto POJO
    }

    public boolean isIntervallo() {
        return intervallo;
    }

    public void setIntervallo(boolean intervallo) {
        this.intervallo = intervallo;
    }

    public double getOreMin() {
        return oreMin;
    }

    public void setOreMin(double oreMin) {
        this.oreMin = oreMin;
    }

    public double getOreMax() {
        return oreMax;
    }

    public void setOreMax(double oreMax) {
        this.oreMax = oreMax;
    }

    public double getOreFisse() {
        return oreFisse;
    }

    public void setOreFisse(double oreFisse) {
        this.oreFisse = oreFisse;
    }

    public Integer getMaxTurniSettimanali() {
        return maxTurniSettimanali;
    }

    public void setMaxTurniSettimanali(Integer maxTurniSettimanali) {
        this.maxTurniSettimanali = maxTurniSettimanali;
    }

    public String getDisponibilitaSerializzata() {
        return disponibilitaSerializzata;
    }

    public void setDisponibilitaSerializzata(String disponibilitaSerializzata) {
        this.disponibilitaSerializzata = disponibilitaSerializzata;
    }

    public String getEtichettaObiettivo() {
        return etichettaObiettivo;
    }

    public void setEtichettaObiettivo(String etichettaObiettivo) {
        this.etichettaObiettivo = etichettaObiettivo;
    }
}
