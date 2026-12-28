package dao;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import model.ConfigurazioneCoperturaFlessibile;
import model.FabbisognoTurno;
import model.Turno;

/**
 * ConcreteProduct del Factory Method GoF.
 * Gestisce i turni in memoria nella modalita' DEMO.
 */
public class TurnoDAOMemory implements TurnoDAO {

    private final ArchivioMemoria archivio;

    public TurnoDAOMemory() {
        this.archivio = ArchivioMemoria.getDemoInstance();
    }

    @Override
    public void salvaTurno(Turno turno) {
        archivio.salvaTurno(turno);
    }

    @Override
    public List<Turno> caricaTuttiTurni() {
        return archivio.getTurni();
    }

    @Override
    public void eliminaTurno(String codiceTurno) {
        archivio.eliminaTurno(codiceTurno);
    }

    @Override
    public Map<String, FabbisognoTurno> caricaFabbisogni() {
        return archivio.getFabbisogniTurni();
    }

    @Override
    public void salvaFabbisogni(Map<String, FabbisognoTurno> fabbisogni) {
        archivio.salvaFabbisogniTurni(fabbisogni);
    }

    @Override
    public ConfigurazioneCoperturaFlessibile caricaCoperturaFlessibile() {
        return archivio.getCoperturaFlessibile();
    }

    @Override
    public void salvaCoperturaFlessibile(ConfigurazioneCoperturaFlessibile configurazione) {
        archivio.salvaCoperturaFlessibile(configurazione);
    }

    @Override
    public void salvaSnapshotSettimana(LocalDate lunediSettimana, List<Turno> snapshot) {
        archivio.salvaSnapshotSettimana(lunediSettimana, snapshot);
    }

    @Override
    public List<Turno> caricaSnapshotSettimana(LocalDate lunediSettimana) {
        return archivio.caricaSnapshotSettimana(lunediSettimana);
    }

    @Override
    public void rimuoviSnapshotSettimana(LocalDate lunediSettimana) {
        archivio.rimuoviSnapshotSettimana(lunediSettimana);
    }
}