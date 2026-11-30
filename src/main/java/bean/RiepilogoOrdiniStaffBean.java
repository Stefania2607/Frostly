package bean;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Bean (POJO) che incapsula il riepilogo degli ordini elaborato dal controller applicativo
 * per la dashboard staff: ordini odierni prioritizzati, ordini in attesa e storico per giorno.
 */
public class RiepilogoOrdiniStaffBean {

    private List<OrdineBean> ordiniOggi = new ArrayList<>();
    private List<OrdineBean> ordiniInAttesa = new ArrayList<>();
    private Map<LocalDate, List<OrdineBean>> storicoPerGiorno = new TreeMap<>(Comparator.reverseOrder());
    private int numeroInAttesa;
    private int numeroArchiviati;

    public RiepilogoOrdiniStaffBean() {
        // Costruttore vuoto POJO
    }

    public List<OrdineBean> getOrdiniOggi() {
        return ordiniOggi;
    }

    public void setOrdiniOggi(List<OrdineBean> ordiniOggi) {
        this.ordiniOggi = ordiniOggi != null ? ordiniOggi : new ArrayList<>();
    }

    public List<OrdineBean> getOrdiniInAttesa() {
        return ordiniInAttesa;
    }

    public void setOrdiniInAttesa(List<OrdineBean> ordiniInAttesa) {
        this.ordiniInAttesa = ordiniInAttesa != null ? ordiniInAttesa : new ArrayList<>();
    }

    public Map<LocalDate, List<OrdineBean>> getStoricoPerGiorno() {
        return storicoPerGiorno;
    }

    public void setStoricoPerGiorno(Map<LocalDate, List<OrdineBean>> storicoPerGiorno) {
        this.storicoPerGiorno = storicoPerGiorno != null
                ? storicoPerGiorno
                : new TreeMap<>(Comparator.reverseOrder());
    }

    public int getNumeroInAttesa() {
        return numeroInAttesa;
    }

    public void setNumeroInAttesa(int numeroInAttesa) {
        this.numeroInAttesa = numeroInAttesa;
    }

    public int getNumeroArchiviati() {
        return numeroArchiviati;
    }

    public void setNumeroArchiviati(int numeroArchiviati) {
        this.numeroArchiviati = numeroArchiviati;
    }
}
