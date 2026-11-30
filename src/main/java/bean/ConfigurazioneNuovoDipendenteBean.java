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

    public void setOreMinDaTesto(String testo) throws frostly.exception.DatiNonValidiException {
        this.oreMin = parseOreTesto(testo, "Minimo ore settimanali");
    }

    public void setOreMaxDaTesto(String testo) throws frostly.exception.DatiNonValidiException {
        this.oreMax = parseOreTesto(testo, "Massimo ore settimanali");
    }

    public void setOreFisseDaTesto(String testo) throws frostly.exception.DatiNonValidiException {
        this.oreFisse = parseOreTesto(testo, "Ore settimanali fisse");
    }

    public void setMaxTurniDaTesto(String testo, Integer fallback) throws frostly.exception.DatiNonValidiException {
        try {
            int val = (testo != null && !testo.trim().isEmpty())
                    ? Integer.parseInt(testo.trim())
                    : (fallback != null ? fallback : 0);
            if (val <= 0) {
                throw new frostly.exception.DatiNonValidiException(
                        "Il limite massimo di turni settimanali deve essere un numero intero positivo.");
            }
            this.maxTurniSettimanali = val;
        } catch (NumberFormatException e) {
            throw new frostly.exception.DatiNonValidiException(
                    "Il limite massimo di turni settimanali deve essere un numero intero positivo.");
        }
    }

    private double parseOreTesto(String testo, String nomeCampo) throws frostly.exception.DatiNonValidiException {
        if (testo == null || testo.trim().isEmpty()) {
            throw new frostly.exception.DatiNonValidiException("Inserisci un valore valido per: " + nomeCampo + ".");
        }
        try {
            double val = Double.parseDouble(testo.trim().replace(",", "."));
            if (Double.isNaN(val) || val <= 0.0) {
                throw new frostly.exception.DatiNonValidiException(nomeCampo + " deve essere maggiore di zero.");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new frostly.exception.DatiNonValidiException("Valore numerico non valido per: " + nomeCampo + ".");
        }
    }
}
