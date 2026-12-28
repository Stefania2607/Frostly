package dao.memoria;

import dao.ArchivioMemoria;
import dao.OrdineDAO;
import java.util.ArrayList;
import java.util.List;
import model.OrdineCliente;

/**
 * Implementazione in-memory di OrdineDAO per la modalita' DEMO.
 */
public class OrdineDAOMemory implements OrdineDAO {

    private final ArchivioMemoria archivio = ArchivioMemoria.getDemoInstance();

    @Override
    public List<OrdineCliente> caricaTuttiOrdini() {
        return new ArrayList<>(archivio.getOrdini());
    }

    @Override
    public OrdineCliente trovaOrdinePerCodice(String codiceOrdine) {
        return archivio.trovaOrdinePerCodice(codiceOrdine);
    }

    @Override
    public void salvaOrdine(OrdineCliente ordine) {
        archivio.salvaOrdine(ordine);
    }
}
