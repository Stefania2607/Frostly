package bean;

import model.ConfigurazioneOreDipendente;
import model.DisponibilitaDipendente;

/**
 * Bean di riepilogo delle ore settimanali e dello stato di conformità di un dipendente.
 */
public class RiepilogoOreDipendenteBean {

    public enum StatoMonteOre {
        CONFIGURAZIONE_RICHIESTA,
        SOTTO_MINIMO,
        ENTRO_TOLLERANZA,
        NEL_RANGE,
        OLTRE_MASSIMO
    }

    private final String email;
    private final String nomeCompleto;
    private final double oreAssegnate;
    private final ConfigurazioneOreDipendente configurazioneOre;
    private final DisponibilitaDipendente disponibilita;
    private final StatoMonteOre stato;
    private final String messaggioStato;
    private final double percentualeProgresso;
    private final int numeroTurniSettimana;
    private final Integer maxTurniSettimanali;
    private final boolean oltreMaxTurni;
    private final double scostamentoOre;
    private final boolean fuoriTolleranza;
    private final String iniziali;
    private final boolean configurato;
    private final String etichettaObiettivo;
    private final String riepilogoDisponibilita;

    public RiepilogoOreDipendenteBean(String email,
                                     String nomeCompleto,
                                     double oreAssegnate,
                                     ConfigurazioneOreDipendente configurazioneOre,
                                     DisponibilitaDipendente disponibilita,
                                     StatoMonteOre stato,
                                     String messaggioStato,
                                     double percentualeProgresso,
                                     int numeroTurniSettimana,
                                     Integer maxTurniSettimanali,
                                     boolean oltreMaxTurni,
                                     double scostamentoOre,
                                     boolean fuoriTolleranza,
                                     String iniziali,
                                     boolean configurato,
                                     String etichettaObiettivo,
                                     String riepilogoDisponibilita) {
        this.email = email;
        this.nomeCompleto = nomeCompleto;
        this.oreAssegnate = oreAssegnate;
        this.configurazioneOre = configurazioneOre;
        this.disponibilita = disponibilita;
        this.stato = stato;
        this.messaggioStato = messaggioStato;
        this.percentualeProgresso = percentualeProgresso;
        this.numeroTurniSettimana = numeroTurniSettimana;
        this.maxTurniSettimanali = maxTurniSettimanali;
        this.oltreMaxTurni = oltreMaxTurni;
        this.scostamentoOre = scostamentoOre;
        this.fuoriTolleranza = fuoriTolleranza;
        this.iniziali = iniziali;
        this.configurato = configurato;
        this.etichettaObiettivo = etichettaObiettivo;
        this.riepilogoDisponibilita = riepilogoDisponibilita;
    }

    public String getEmail() {
        return email;
    }

    public String getNomeCompleto() {
        return nomeCompleto;
    }

    public double getOreAssegnate() {
        return oreAssegnate;
    }

    public ConfigurazioneOreDipendente getConfigurazioneOre() {
        return configurazioneOre;
    }

    public DisponibilitaDipendente getDisponibilita() {
        return disponibilita;
    }

    public StatoMonteOre getStato() {
        return stato;
    }

    public String getMessaggioStato() {
        return messaggioStato;
    }

    public double getPercentualeProgresso() {
        return percentualeProgresso;
    }

    public int getNumeroTurniSettimana() {
        return numeroTurniSettimana;
    }

    public Integer getMaxTurniSettimanali() {
        return maxTurniSettimanali;
    }

    public boolean isOltreMaxTurni() {
        return oltreMaxTurni;
    }

    /**
     * Scostamento rispetto all'obiettivo o all'intervallo originale:
     * positivo se sopra il massimo, negativo se sotto il minimo, 0 nel range.
     */
    public double getScostamentoOre() {
        return scostamentoOre;
    }

    public boolean isFuoriTolleranza() {
        return fuoriTolleranza;
    }

    public String getIniziali() {
        return iniziali;
    }

    public boolean isConfigurato() {
        return configurato;
    }

    public String getEtichettaObiettivo() {
        return etichettaObiettivo;
    }

    public String getRiepilogoDisponibilita() {
        return riepilogoDisponibilita;
    }

    public static String formattaOre(double ore) {
        double arrotondato = Math.round(ore * 100.0) / 100.0;
        if (Math.abs(arrotondato - Math.rint(arrotondato)) < 0.005) {
            return String.valueOf((long) Math.rint(arrotondato));
        }
        return String.format(java.util.Locale.ITALIAN, "%.1f", arrotondato);
    }
}
