package dao;

import frostly.exception.FrostlyException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.FabbisognoTurno;
import model.Turno;

/**
 * Interfaccia DAO dedicata esclusivamente all'Entity Turno.
 * Ruolo nel pattern GoF Factory Method: Product.
 * Implementata in 3 versioni (ConcreteProduct):
 * - TurnoDAOMemory (per la modalita' DEMO In-Memory)
 * - TurnoDAODbms (per la modalita' FULL su Database MySQL JDBC)
 * - TurnoDAOFileSystem (per la modalita' FULL su File System CSV)
 */
public interface TurnoDAO {

    void salvaTurno(Turno turno) throws FrostlyException;
    List<Turno> caricaTuttiTurni() throws FrostlyException;

    default void eliminaTurno(String codiceTurno) throws FrostlyException {

    }

    /**
     * Applica in modo atomico rimozione e inserimento di un insieme di turni della settimana.
     */
    default void sostituisciTurniAtomico(List<String> codiciDaRimuovere, List<Turno> turniDaSalvare)
            throws FrostlyException {
        if (codiciDaRimuovere != null) {
            for (String cod : codiciDaRimuovere) {
                eliminaTurno(cod);
            }
        }
        if (turniDaSalvare != null) {
            for (Turno t : turniDaSalvare) {
                salvaTurno(t);
            }
        }
    }

    default Map<String, FabbisognoTurno> caricaFabbisogni() throws FrostlyException {
        Map<String, FabbisognoTurno> map = new LinkedHashMap<>(); //Creo mappa inizialmente vuota
        //Scorro tutti i giorni della settimana, g assume ogni volta un giorno differente
        // DayOfWeek.values() restituisce i giorni della settimana
        for (DayOfWeek g : DayOfWeek.values()) {
            for (int f = 0; f < 5; f++) {   //Per ogni giorno scorro le 5 fasce orarie
                //Creo la chiave identificativa della fascia
                String chiave = FabbisognoTurno.chiave(g, f);

                //Ottengo l'oggetto con i valori predefiniti
                FabbisognoTurno valore = FabbisognoTurno.predefinito(g, f);

                //Inserisco la coppia chiave-valore nella mappa
                map.put(chiave, valore);
            }
        }
        return map;
    }

    default void salvaFabbisogni(Map<String, FabbisognoTurno> fabbisogni) throws FrostlyException {
    }

    default void salvaSnapshotSettimana(LocalDate lunediSettimana, List<Turno> snapshot) {
        // Default no-op: ogni implementazione gestisce il proprio storage isolato.
    }

    default List<Turno> caricaSnapshotSettimana(LocalDate lunediSettimana) {
        return null;
    }

    default void rimuoviSnapshotSettimana(LocalDate lunediSettimana) {
        // Default no-op: ogni implementazione gestisce il proprio storage isolato.
    }
}