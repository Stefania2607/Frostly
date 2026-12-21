package dao;

import java.util.List;
import java.util.Map;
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
}