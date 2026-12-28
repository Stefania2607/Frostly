package dao;

import frostly.exception.FrostlyException;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import model.ConfigurazioneCoperturaFlessibile;
import model.Dipendente;
import model.FabbisognoTurno;
import model.MansioneDipendente;
import model.StatoTurno;
import model.Turno;

/**
 * Implementazione File System (CSV) di TurnoDAO per la modalita' FULL.
 * Rende persistenti su file i turni, i fabbisogni settimanali e la configurazione
 * della copertura flessibile; mantiene gli snapshot di annullamento nella cache FULL
 * (separata dall'archivio DEMO).
 */
public class TurnoDAOFileSystem implements TurnoDAO {

    private static final String DEFAULT_CSV_FILE = "turni_frostly.csv";
    private static final String SEP = ";";

    private final Path csvPath;
    private final Path fabbisogniPath;
    private final Path coperturaPath;
    private final ArchivioMemoria archivioUtenti;

    public TurnoDAOFileSystem() {
        this(Paths.get(DEFAULT_CSV_FILE), ArchivioMemoria.getJdbcCacheInstance());
    }

    public TurnoDAOFileSystem(Path csvPath) {
        this(csvPath, ArchivioMemoria.getJdbcCacheInstance());
    }

    TurnoDAOFileSystem(Path csvPath, ArchivioMemoria archivioUtenti) {
        this.csvPath = csvPath != null ? csvPath : Paths.get(DEFAULT_CSV_FILE);
        this.fabbisogniPath = derivaPathAffiancato(this.csvPath, "_fabbisogni.csv");
        this.coperturaPath = derivaPathAffiancato(this.csvPath, "_copertura.csv");
        this.archivioUtenti = archivioUtenti;
    }

    private Path derivaPathAffiancato(Path baseCsv, String suffisso) {
        String nomeFile = baseCsv.getFileName().toString();
        String baseNome = nomeFile;
        int punto = nomeFile.lastIndexOf('.');
        if (punto > 0) {
            baseNome = nomeFile.substring(0, punto);
        }
        Path parent = baseCsv.toAbsolutePath().getParent();
        if (parent != null) {
            return parent.resolve(baseNome + suffisso);
        }
        return Paths.get(baseNome + suffisso);
    }

    @Override
    public synchronized void salvaTurno(Turno turno) throws FrostlyException {
        if (turno == null || turno.getCodiceTurno() == null || turno.getDipendenteAssegnato() == null) {
            return;
        }
        List<Turno> esistenti = leggiTurniDaFile();
        boolean aggiornato = false;
        for (int i = 0; i < esistenti.size(); i++) {
            if (turno.getCodiceTurno().equalsIgnoreCase(esistenti.get(i).getCodiceTurno())) {
                esistenti.set(i, turno);
                aggiornato = true;
                break;
            }
        }
        if (!aggiornato) {
            esistenti.add(turno);
        }
        scriviCsvAtomico(esistenti);
    }

    @Override
    public synchronized List<Turno> caricaTuttiTurni() throws FrostlyException {
        return leggiTurniDaFile();
    }

    @Override
    public synchronized void eliminaTurno(String codiceTurno) throws FrostlyException {
        if (codiceTurno == null || codiceTurno.isBlank()) {
            return;
        }
        List<Turno> esistenti = leggiTurniDaFile();
        esistenti.removeIf(t -> t.getCodiceTurno() != null && t.getCodiceTurno().equalsIgnoreCase(codiceTurno));
        scriviCsvAtomico(esistenti);
    }

    @Override
    public synchronized void sostituisciTurniAtomico(List<String> codiciDaEliminare, List<Turno> nuoviTurni)
            throws FrostlyException {
        List<Turno> esistenti = leggiTurniDaFile();

        Set<String> daRimuovere = new HashSet<>();
        if (codiciDaEliminare != null) {
            for (String cod : codiciDaEliminare) {
                if (cod != null && !cod.isBlank()) {
                    daRimuovere.add(cod.trim().toUpperCase(Locale.ROOT));
                }
            }
        }
        if (!daRimuovere.isEmpty()) {
            esistenti.removeIf(t -> t.getCodiceTurno() != null
                    && daRimuovere.contains(t.getCodiceTurno().trim().toUpperCase(Locale.ROOT)));
        }

        if (nuoviTurni != null) {
            for (Turno nuovo : nuoviTurni) {
                if (nuovo == null || nuovo.getCodiceTurno() == null || nuovo.getDipendenteAssegnato() == null) {
                    continue;
                }
                boolean trovato = false;
                for (int i = 0; i < esistenti.size(); i++) {
                    if (nuovo.getCodiceTurno().equalsIgnoreCase(esistenti.get(i).getCodiceTurno())) {
                        esistenti.set(i, nuovo);
                        trovato = true;
                        break;
                    }
                }
                if (!trovato) {
                    esistenti.add(nuovo);
                }
            }
        }

        scriviCsvAtomico(esistenti);
    }

    @Override
    public synchronized Map<String, FabbisognoTurno> caricaFabbisogni() throws FrostlyException {
        Map<String, FabbisognoTurno> result = TurnoDAO.super.caricaFabbisogni();
        if (!Files.exists(fabbisogniPath)) {
            return result;
        }
        try (BufferedReader reader = Files.newBufferedReader(fabbisogniPath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] campi = line.split(SEP, -1);
                if (campi.length < 6) {
                    continue;
                }
                int gVal = Integer.parseInt(campi[0].trim());
                int fascia = Integer.parseInt(campi[1].trim());
                if (gVal >= 1 && gVal <= 7 && fascia >= 0 && fascia < 5) {
                    DayOfWeek giorno = DayOfWeek.of(gVal);
                    FabbisognoTurno fab = new FabbisognoTurno(giorno, fascia, Integer.parseInt(campi[2].trim()));
                    fab.setMinimoMansione(MansioneDipendente.BANCO, Integer.parseInt(campi[3].trim()));
                    fab.setMinimoMansione(MansioneDipendente.LABORATORIO, Integer.parseInt(campi[4].trim()));
                    fab.setMinimoMansione(MansioneDipendente.RESPONSABILE, Integer.parseInt(campi[5].trim()));
                    result.put(FabbisognoTurno.chiave(giorno, fascia), fab);
                }
            }
        } catch (IOException | NumberFormatException e) {
            throw new FrostlyException("Impossibile caricare i fabbisogni di copertura dei turni.", e);
        }
        return result;
    }

    @Override
    public synchronized void salvaFabbisogni(Map<String, FabbisognoTurno> fabbisogni) throws FrostlyException {
        if (fabbisogni == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (FabbisognoTurno fab : fabbisogni.values()) {
            sb.append(fab.getGiorno().getValue()).append(SEP)
                    .append(fab.getIndiceFascia()).append(SEP)
                    .append(fab.getTotaleRichiesto()).append(SEP)
                    .append(fab.getMinimoMansione(MansioneDipendente.BANCO)).append(SEP)
                    .append(fab.getMinimoMansione(MansioneDipendente.LABORATORIO)).append(SEP)
                    .append(fab.getMinimoMansione(MansioneDipendente.RESPONSABILE))
                    .append("\n");
        }
        try {
            scriviTestoAtomico(fabbisogniPath, sb.toString());
        } catch (IOException e) {
            throw new FrostlyException("Impossibile salvare i fabbisogni di copertura dei turni.", e);
        }
    }

    @Override
    public synchronized ConfigurazioneCoperturaFlessibile caricaCoperturaFlessibile() {
        if (Files.exists(coperturaPath)) {
            try {
                String contenuto = Files.readString(coperturaPath, StandardCharsets.UTF_8);
                ConfigurazioneCoperturaFlessibile cfg = ConfigurazioneCoperturaFlessibile.deserializza(contenuto);
                if (archivioUtenti != null) {
                    archivioUtenti.salvaCoperturaFlessibile(cfg);
                }
                return cfg;
            } catch (IOException ignored) {
                // Ripiega sulla sola cache FULL della sessione, mai sull'archivio DEMO.
            }
        }
        if (archivioUtenti != null) {
            return archivioUtenti.getCoperturaFlessibile();
        }
        return ConfigurazioneCoperturaFlessibile.predefinita();
    }

    @Override
    public synchronized void salvaCoperturaFlessibile(ConfigurazioneCoperturaFlessibile configurazione) {
        if (configurazione == null) {
            return;
        }
        try {
            scriviTestoAtomico(coperturaPath, configurazione.serializza());
        } catch (IOException ignored) {
            // Aggiorna comunque la sola cache FULL della sessione.
        }
        if (archivioUtenti != null) {
            archivioUtenti.salvaCoperturaFlessibile(configurazione);
        }
    }

    @Override
    public synchronized void salvaSnapshotSettimana(LocalDate lunediSettimana, List<Turno> snapshot) {
        if (archivioUtenti != null) {
            archivioUtenti.salvaSnapshotSettimana(lunediSettimana, snapshot);
        }
    }

    @Override
    public synchronized List<Turno> caricaSnapshotSettimana(LocalDate lunediSettimana) {
        if (archivioUtenti != null) {
            return archivioUtenti.caricaSnapshotSettimana(lunediSettimana);
        }
        return null;
    }

    @Override
    public synchronized void rimuoviSnapshotSettimana(LocalDate lunediSettimana) {
        if (archivioUtenti != null) {
            archivioUtenti.rimuoviSnapshotSettimana(lunediSettimana);
        }
    }

    private List<Turno> leggiTurniDaFile() throws FrostlyException {
        List<Turno> daFile = new ArrayList<>();
        if (!Files.exists(csvPath)) {
            return daFile;
        }
        try (BufferedReader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                Turno t = parseRigaCsv(line);
                if (t != null) {
                    daFile.add(t);
                }
            }
        } catch (IOException e) {
            throw new FrostlyException("Impossibile caricare i turni salvati.", e);
        }
        return daFile;
    }

    private Turno parseRigaCsv(String line) {
        String[] campi = line.split(SEP, -1);
        if (campi.length < 6) {
            return null;
        }
        String emailDip = campi[4].trim();
        if (emailDip.isEmpty()) {
            return null;
        }
        Dipendente dip = risolviDipendente(emailDip);
        Turno t = new Turno(campi[0].trim(), campi[1].trim(), campi[2].trim(), campi[3].trim(), dip);
        try {
            t.setStato(StatoTurno.valueOf(campi[5].trim()));
        } catch (IllegalArgumentException ignored) {
            t.setStato(StatoTurno.PIANIFICATO);
        }
        if (campi.length >= 7) {
            t.setBloccato(Boolean.parseBoolean(campi[6].trim()));
        }
        if (campi.length >= 8) {
            t.setGeneratoAutomaticamente(Boolean.parseBoolean(campi[7].trim()));
        }
        if (campi.length >= 9) {
            t.setPersonalizzato(Boolean.parseBoolean(campi[8].trim()));
        }
        if (campi.length >= 10) {
            try {
                t.setPausaMinuti(Integer.parseInt(campi[9].trim()));
            } catch (NumberFormatException ignored) {
                // Mantiene 0 minuti di pausa in caso di valore non numerico
            }
        }
        return t;
    }

    private Dipendente risolviDipendente(String emailDip) {
        Dipendente dip = archivioUtenti != null ? archivioUtenti.trovaDipendentePerEmail(emailDip) : null;
        if (dip == null) {
            dip = new Dipendente("Personale", "(Non in organico)", emailDip, "");
        }
        return dip;
    }

    private void scriviCsvAtomico(List<Turno> tuttiTurni) throws FrostlyException {
        StringBuilder sb = new StringBuilder();
        for (Turno t : tuttiTurni) {
            if (t.getDipendenteAssegnato() == null) {
                continue;
            }
            String stato = StatoTurno.PIANIFICATO.name();
            if (t.getStato() != null) {
                stato = t.getStato().name();
            }
            String riga = String.join(SEP,
                    sanitizzaCampo(t.getCodiceTurno()),
                    sanitizzaCampo(t.getData()),
                    sanitizzaCampo(t.getOraInizio()),
                    sanitizzaCampo(t.getOraFine()),
                    sanitizzaCampo(t.getDipendenteAssegnato().getEmail()),
                    stato,
                    String.valueOf(t.isBloccato()),
                    String.valueOf(t.isGeneratoAutomaticamente()),
                    String.valueOf(t.isPersonalizzato()),
                    String.valueOf(t.getPausaMinuti()));
            sb.append(riga).append(System.lineSeparator());
        }
        try {
            scriviTestoAtomico(csvPath, sb.toString());
        } catch (IOException e) {
            throw new FrostlyException("Impossibile salvare i turni.", e);
        }
    }

    private void scriviTestoAtomico(Path destinazione, String contenuto) throws IOException {
        Path parent = destinazione.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tempFile = Files.createTempFile(parent, "frostly_cfg_", ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {
            writer.write(contenuto);
        }
        Files.move(tempFile, destinazione, StandardCopyOption.REPLACE_EXISTING);
    }

    private static String sanitizzaCampo(String val) {
        if (val == null) {
            return "";
        }
        return val.replace(SEP, ",").replace("\r", " ").replace("\n", " ").trim();
    }
}
