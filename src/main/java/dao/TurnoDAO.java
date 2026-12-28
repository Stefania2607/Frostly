package dao;

import frostly.exception.FrostlyException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.ConfigurazioneCoperturaFlessibile;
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
        Map<String, FabbisognoTurno> map = new LinkedHashMap<>();
        for (DayOfWeek g : DayOfWeek.values()) {
            for (int f = 0; f < 5; f++) {
                map.put(FabbisognoTurno.chiave(g, f), FabbisognoTurno.predefinito(g, f));
            }
        }
        return map;
    }

    default void salvaFabbisogni(Map<String, FabbisognoTurno> fabbisogni) throws FrostlyException {
    }

    default ConfigurazioneCoperturaFlessibile caricaCoperturaFlessibile() {
        return ConfigurazioneCoperturaFlessibile.predefinita();
    }

    default void salvaCoperturaFlessibile(ConfigurazioneCoperturaFlessibile configurazione) {
        // Default no-op: ogni implementazione gestisce il proprio storage isolato.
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