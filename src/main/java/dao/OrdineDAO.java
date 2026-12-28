package dao;

import frostly.exception.FrostlyException;
import java.util.List;
import model.OrdineCliente;

/**
 * Interfaccia DAO dedicata esclusivamente agli ordini e pre-ordini dei clienti (vaschette, torte, ecc.).
 * Stato e data di approvazione vengono salvati insieme in modo atomico tramite {@link #salvaOrdine(OrdineCliente)}.
 */
public interface OrdineDAO {

    List<OrdineCliente> caricaTuttiOrdini();

    OrdineCliente trovaOrdinePerCodice(String codiceOrdine);

    void salvaOrdine(OrdineCliente ordine) throws FrostlyException;
}
