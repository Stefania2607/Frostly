package bean;

import frostly.exception.DatiNonValidiException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Bean per il Pre-Ordine vaschetta con validazione sintattica nei setter,
 * che supporta ordini composti da una o molteplici vaschette.
 */
public class OrdineBean {

    private String codiceOrdine;
    private String emailCliente;
    private String nomeCliente;
    private String nomeGusto;
    private final List<String> nomiGusti = new ArrayList<>();
    private double pesoKg;
    private String dataRitiro;
    private boolean conPanna;
    private boolean conGranellaBronte;
    private String descrizioneCompleta;
    private double prezzoTotale;
    private String stato;
    private LocalDateTime dataApprovazione;
    private final List<VaschettaItemBean> vaschette = new ArrayList<>();

    public OrdineBean() {
    }

    public List<VaschettaItemBean> getVaschette() {
        return vaschette;
    }

    public void setVaschette(List<VaschettaItemBean> lista) {
        this.vaschette.clear();
        if (lista != null) {
            this.vaschette.addAll(lista);
        }
    }

    public void aggiungiVaschetta(VaschettaItemBean item) {
        if (item != null) {
            this.vaschette.add(item);
        }
    }

    public int getNumeroVaschette() {
        return vaschette.isEmpty() ? 1 : vaschette.size();
    }

    public String getCodiceOrdine() {
        return codiceOrdine;
    }

    public void setCodiceOrdine(String codiceOrdine) {
        this.codiceOrdine = codiceOrdine;
    }

    public String getEmailCliente() {
        return emailCliente;
    }

    public void setEmailCliente(String emailCliente) {
        this.emailCliente = emailCliente;
    }

    public String getNomeCliente() {
        return nomeCliente;
    }

    public void setNomeCliente(String nomeCliente) {
        this.nomeCliente = nomeCliente;
    }

    public String getNomeGusto() {
        return nomeGusto;
    }

    public List<String> getNomiGusti() {
        return nomiGusti;
    }

    public void setNomiGusti(List<String> nomiGusti) throws DatiNonValidiException {
        this.nomiGusti.clear();
        if (nomiGusti != null) {
            for (String ng : nomiGusti) {
                if (ng != null && !ng.trim().isEmpty()) {
                    this.nomiGusti.add(ng.trim());
                }
            }
        }
        if (this.nomiGusti.isEmpty()) {
            throw new DatiNonValidiException("Selezionare almeno un gusto dal menu.");
        }
        this.nomeGusto = String.join(", ", this.nomiGusti);
    }

    public void setNomeGusto(String nomeGusto) throws DatiNonValidiException {
        if (nomeGusto == null || nomeGusto.trim().isEmpty()) {
            throw new DatiNonValidiException("Selezionare un gusto dal menu.");
        }
        this.nomeGusto = nomeGusto.trim();
        this.nomiGusti.clear();
        for (String parte : this.nomeGusto.split(",")) {
            String pulito = parte.trim();
            if (!pulito.isEmpty()) {
                this.nomiGusti.add(pulito);
            }
        }
    }

    public double getPesoKg() {
        return pesoKg;
    }

    public void setPesoKg(double pesoKg) throws DatiNonValidiException {
        if (pesoKg < 0.3 || pesoKg > 5.0) {
            throw new DatiNonValidiException("Il peso della vaschetta deve essere tra 350g (0.35 kg) e 5.0 kg.");
        }
        this.pesoKg = pesoKg;
    }

    public void setPesoDaTesto(String testoPeso) throws DatiNonValidiException {
        try {
            double valore = Double.parseDouble(testoPeso.trim());
            setPesoKg(valore);
        } catch (NumberFormatException e) {
            throw new DatiNonValidiException("Peso non numerico ('" + testoPeso + "'): inserire un numero valido.");
        }
    }

    public String getDataRitiro() {
        return dataRitiro;
    }

    public void setDataRitiro(String dataRitiro) throws DatiNonValidiException {
        if (dataRitiro == null || dataRitiro.trim().isEmpty()) {
            throw new DatiNonValidiException("Inserire la data di ritiro.");
        }
        this.dataRitiro = dataRitiro.trim();
    }

    public boolean isConPanna() {
        return conPanna;
    }

    public void setConPanna(boolean conPanna) {
        this.conPanna = conPanna;
    }

    public boolean isConGranellaBronte() {
        return conGranellaBronte;
    }

    public void setConGranellaBronte(boolean conGranellaBronte) {
        this.conGranellaBronte = conGranellaBronte;
    }

    public String getDescrizioneCompleta() {
        if (descrizioneCompleta != null && descrizioneCompleta.contains("Vaschetta #")) {
            return pulisciDescrizione(descrizioneCompleta);
        }
        return descrizioneCompleta;
    }

    public void setDescrizioneCompleta(String descrizioneCompleta) {
        if (descrizioneCompleta != null && descrizioneCompleta.contains("Vaschetta #")) {
            this.descrizioneCompleta = pulisciDescrizione(descrizioneCompleta);
        } else {
            this.descrizioneCompleta = descrizioneCompleta;
        }
    }

    public static String pulisciDescrizione(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return raw;
        }
        String[] pezzi = raw.split(" \\| ");
        StringBuilder sb = new StringBuilder();
        for (String p : pezzi) {
            String pTrim = p.trim();
            if (pTrim.isEmpty()) {
                continue;
            }
            String pClean = pTrim.replaceFirst("^[Vv]aschetta #\\d+:\\s*", "");
            if (sb.length() > 0) {
                sb.append(" | ");
            }
            sb.append(pClean);
        }
        return sb.toString();
    }

    public double getPrezzoTotale() {
        return prezzoTotale;
    }

    public void setPrezzoTotale(double prezzoTotale) {
        this.prezzoTotale = prezzoTotale;
    }

    public String getStato() {
        return stato;
    }

    public void setStato(String stato) {
        this.stato = stato;
    }

    public LocalDateTime getDataApprovazione() {
        return dataApprovazione;
    }

    public void setDataApprovazione(LocalDateTime dataApprovazione) {
        this.dataApprovazione = dataApprovazione;
    }
}