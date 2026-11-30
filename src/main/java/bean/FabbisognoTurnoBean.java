package bean;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bean (POJO) per lo scambio dei fabbisogni di copertura turno tra controller grafico
 * e controller applicativo senza esporre classi del package model.
 */
public class FabbisognoTurnoBean {

    private int giornoValore;
    private int indiceFascia;
    private int totaleRichiesto;
    private Map<String, Integer> minimiPerMansione = new LinkedHashMap<>();

    public FabbisognoTurnoBean() {
        // Costruttore vuoto POJO
    }

    public int getGiornoValore() {
        return giornoValore;
    }

    public void setGiornoValore(int giornoValore) {
        this.giornoValore = giornoValore;
    }

    public int getIndiceFascia() {
        return indiceFascia;
    }

    public void setIndiceFascia(int indiceFascia) {
        this.indiceFascia = indiceFascia;
    }

    public int getTotaleRichiesto() {
        return totaleRichiesto;
    }

    public void setTotaleRichiesto(int totaleRichiesto) {
        this.totaleRichiesto = totaleRichiesto;
    }

    public Map<String, Integer> getMinimiPerMansione() {
        return minimiPerMansione;
    }

    public void setMinimiPerMansione(Map<String, Integer> minimiPerMansione) {
        this.minimiPerMansione = minimiPerMansione != null
                ? new LinkedHashMap<>(minimiPerMansione)
                : new LinkedHashMap<>();
    }
}
