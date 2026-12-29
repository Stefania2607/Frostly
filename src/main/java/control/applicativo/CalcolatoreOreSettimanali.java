package control.applicativo;

import bean.AnteprimaAssegnazioneBean;
import bean.RiepilogoOreDipendenteBean;
import bean.RiepilogoOreDipendenteBean.StatoMonteOre;
import bean.TurnoBean;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import model.ConfigurazioneOreDipendente;
import model.Dipendente;
import model.DisponibilitaDipendente;
import model.ModalitaMonteOre;

/**
 * Servizio di dominio STATELESS dedicato al calcolo deterministico delle ore settimanali
 * pianificate, alla gestione di turni notturni e a cavallo tra due settimane, e alla verifica
 * dei limiti contrattuali e delle disponibilità del personale.
 */
public final class CalcolatoreOreSettimanali {

    private static final Pattern DATA_PATTERN = Pattern.compile("(\\d{2}/\\d{2}/\\d{4})");
    private static final DateTimeFormatter FMT_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final double EPSILON = 0.005;

    private CalcolatoreOreSettimanali() {
    }

    /**
     * Calcola la durata effettiva in ore di un turno, supportando ore frazionarie
     * e turni notturni che attraversano la mezzanotte (es. 22:00 -> 02:00 = 4.0 h).
     */
    public static double calcolaDurataOre(String oraInizio, String oraFine) {
        return calcolaDurataOre(oraInizio, oraFine, 0);
    }

    /**
     * Calcola la durata lavorativa netta in ore di un turno, sottraendo eventuali pause non retribuite.
     */
    public static double calcolaDurataOre(String oraInizio, String oraFine, int pausaMinuti) {
        if (oraInizio == null || oraFine == null) {
            return 0.0;
        }
        LocalDate base = LocalDate.of(2026, 1, 5);
        LocalDateTime start = parseInizio(base, oraInizio);
        LocalDateTime end = parseFine(base, start, oraFine);
        long minutiLordi = Math.max(0, minutiTra(start, end));
        long pausa = Math.max(0, Math.min(minutiLordi, pausaMinuti));
        return ConfigurazioneOreDipendente.arrotonda((minutiLordi - pausa) / 60.0);
    }

    /**
     * Calcola quante ore nette di un singolo turno ricadono effettivamente all'interno
     * della settimana [lunedi 00:00, lunedi+7 00:00). Gestisce pause non retribuite e
     * turni notturni che attraversano il confine tra Domenica e Lunedì della settimana successiva.
     */
    public static double calcolaOreTurnoNellaSettimana(TurnoBean turno, LocalDate lunediSettimana) {
        if (turno == null || lunediSettimana == null || isTurnoEsclusoDalConteggio(turno)) {
            return 0.0;
        }
        LocalDate dataTurno = estraiDataTurno(turno.getData(), lunediSettimana);
        if (dataTurno == null) {
            return 0.0;
        }
        LocalDateTime inizioTurno = parseInizio(dataTurno, turno.getOraInizio());
        LocalDateTime fineTurno = parseFine(dataTurno, inizioTurno, turno.getOraFine());
        long durataTotaleMin = Math.max(0, minutiTra(inizioTurno, fineTurno));
        if (durataTotaleMin <= 0) {
            return 0.0;
        }

        LocalDateTime inizioSettimana = lunediSettimana.atStartOfDay();
        LocalDateTime fineSettimana = lunediSettimana.plusDays(7).atStartOfDay();

        LocalDateTime overlapStart = inizioTurno.isAfter(inizioSettimana) ? inizioTurno : inizioSettimana;
        LocalDateTime overlapEnd = fineTurno.isBefore(fineSettimana) ? fineTurno : fineSettimana;
        if (!overlapEnd.isAfter(overlapStart)) {
            return 0.0;
        }
        long minutiInSettimana = minutiTra(overlapStart, overlapEnd);
        int pausaTot = Math.max(0, Math.min((int) durataTotaleMin, turno.getPausaMinuti()));
        double pausaProporzionale = pausaTot * ((double) minutiInSettimana / (double) durataTotaleMin);
        return ConfigurazioneOreDipendente.arrotonda(Math.max(0.0, minutiInSettimana - pausaProporzionale) / 60.0);
    }

    /**
     * Calcola il totale ore settimanali pianificate per un dipendente evitando doppi conteggi
     * sullo stesso codice turno e ignorando turni annullati/rifiutati.
     */
    public static double calcolaOreDipendenteNellaSettimana(String emailDipendente,
                                                            List<TurnoBean> tuttiTurni,
                                                            LocalDate lunediSettimana) {
        if (emailDipendente == null || tuttiTurni == null || lunediSettimana == null) {
            return 0.0;
        }
        double totale = 0.0;
        Set<String> codiciContati = new HashSet<>();
        for (TurnoBean t : tuttiTurni) {
            if (t == null || t.getEmailDipendente() == null
                    || !emailDipendente.equalsIgnoreCase(t.getEmailDipendente().trim())) {
                continue;
            }
            if (t.getCodiceTurno() != null && !t.getCodiceTurno().isBlank()
                    && !codiciContati.add(t.getCodiceTurno().trim().toUpperCase(Locale.ROOT))) {
                continue;
            }
            totale += calcolaOreTurnoNellaSettimana(t, lunediSettimana);
        }
        return ConfigurazioneOreDipendente.arrotonda(totale);
    }

    public static int contaTurniDipendenteNellaSettimana(String emailDipendente,
                                                         List<TurnoBean> tuttiTurni,
                                                         LocalDate lunediSettimana) {
        if (emailDipendente == null || tuttiTurni == null || lunediSettimana == null) {
            return 0;
        }
        int count = 0;
        Set<String> codiciContati = new HashSet<>();
        for (TurnoBean t : tuttiTurni) {
            if (t == null || t.getEmailDipendente() == null
                    || !emailDipendente.equalsIgnoreCase(t.getEmailDipendente().trim())) {
                continue;
            }
            if (t.getCodiceTurno() != null && !t.getCodiceTurno().isBlank()
                    && !codiciContati.add(t.getCodiceTurno().trim().toUpperCase(Locale.ROOT))) {
                continue;
            }
            if (calcolaOreTurnoNellaSettimana(t, lunediSettimana) > 0) {
                count++;
            }
        }
        return count;
    }

    /**
     * Costruisce il riepilogo settimanale completo per ogni dipendente, con stato cromatico,
     * testo esplicativo e percentuale di avanzamento.
     */
    public static List<RiepilogoOreDipendenteBean> calcolaRiepiloghiSettimana(List<Dipendente> dipendenti,
                                                                             List<TurnoBean> tuttiTurni,
                                                                             LocalDate lunediSettimana) {
        List<RiepilogoOreDipendenteBean> risultati = new ArrayList<>();
        if (dipendenti == null) {
            return risultati;
        }
        for (Dipendente d : dipendenti) {
            double ore = calcolaOreDipendenteNellaSettimana(d.getEmail(), tuttiTurni, lunediSettimana);
            int nTurni = contaTurniDipendenteNellaSettimana(d.getEmail(), tuttiTurni, lunediSettimana);
            ConfigurazioneOreDipendente cfg = d.getConfigurazioneOre() != null
                    ? d.getConfigurazioneOre() : ConfigurazioneOreDipendente.nonConfigurato();
            DisponibilitaDipendente disp = d.getDisponibilita() != null
                    ? d.getDisponibilita() : DisponibilitaDipendente.tuttoDisponibile();

            StatoMonteOre stato;
            String messaggio;
            double progresso;

            if (!cfg.isConfigurato()) {
                stato = StatoMonteOre.CONFIGURAZIONE_RICHIESTA;
                messaggio = "Configurazione richiesta";
                progresso = 0.0;
            } else {
                double min = cfg.getOreMinime();
                double max = cfg.getOreMassime();
                double minToll = cfg.getMinimoConTolleranza();
                double maxToll = cfg.getMassimoConTolleranza();
                progresso = max > 0 ? Math.min(1.0, ore / max) : 0.0;

                if (ore > maxToll + EPSILON) {
                    stato = StatoMonteOre.OLTRE_MASSIMO;
                    String ecc = ConfigurazioneOreDipendente.formattaOre(ore - max);
                    messaggio = cfg.haTolleranza()
                            ? "Fuori tolleranza (+" + ecc + " h)"
                            : "Superamento di " + ecc + " h";
                } else if (ore > max + EPSILON) {
                    stato = StatoMonteOre.ENTRO_TOLLERANZA;
                    messaggio = "+" + ConfigurazioneOreDipendente.formattaOre(ore - max) + " h (entro tolleranza)";
                } else if (ore + EPSILON < minToll) {
                    stato = StatoMonteOre.SOTTO_MINIMO;
                    String mancanti = ConfigurazioneOreDipendente.formattaOre(min - ore);
                    messaggio = ore == 0
                            ? "Pianificazione in corso (mancano " + mancanti + " h)"
                            : "Mancano " + mancanti + " h";
                } else if (ore + EPSILON < min) {
                    stato = StatoMonteOre.ENTRO_TOLLERANZA;
                    messaggio = "-" + ConfigurazioneOreDipendente.formattaOre(min - ore) + " h (entro tolleranza)";
                } else {
                    stato = StatoMonteOre.NEL_RANGE;
                    messaggio = cfg.getModalita() == ModalitaMonteOre.ORE_FISSE
                            ? "Obiettivo raggiunto"
                            : "Nel range previsto";
                }
            }

            Integer maxTurni = d.getMaxTurniSettimanali();
            boolean oltreMaxTurni = maxTurni != null && maxTurni > 0 && nTurni > maxTurni;
            if (oltreMaxTurni) {
                stato = StatoMonteOre.OLTRE_MASSIMO;
                messaggio = "Oltre max turni (" + nTurni + "/" + maxTurni + ")";
            }

            String nomeCompleto = d.getNome() + " " + d.getCognome();
            boolean configurato = cfg != null && cfg.isConfigurato();
            double scostamentoOre = calcolaScostamentoOre(ore, cfg, configurato);
            boolean fuoriTolleranza = isFuoriTolleranza(ore, cfg, configurato);
            String iniziali = calcolaIniziali(nomeCompleto);
            String etichettaObiettivo = cfg != null ? cfg.getEtichettaObiettivo() : "Non configurato";
            String riepilogoDisp = disp != null ? disp.getRiepilogoSintetico() : "Sempre disponibile";

            risultati.add(new RiepilogoOreDipendenteBean(
                    d.getEmail(),
                    nomeCompleto,
                    ore,
                    cfg,
                    disp,
                    stato,
                    messaggio,
                    progresso,
                    nTurni,
                    maxTurni,
                    oltreMaxTurni,
                    scostamentoOre,
                    fuoriTolleranza,
                    iniziali,
                    configurato,
                    etichettaObiettivo,
                    riepilogoDisp));
        }
        return risultati;
    }

    private static double calcolaScostamentoOre(double oreAssegnate,
                                                ConfigurazioneOreDipendente cfg,
                                                boolean configurato) {
        if (!configurato) {
            return 0.0;
        }
        if (oreAssegnate > cfg.getOreMassime() + EPSILON) {
            return ConfigurazioneOreDipendente.arrotonda(oreAssegnate - cfg.getOreMassime());
        }
        if (oreAssegnate + EPSILON < cfg.getOreMinime()) {
            return ConfigurazioneOreDipendente.arrotonda(oreAssegnate - cfg.getOreMinime());
        }
        return 0.0;
    }

    private static boolean isFuoriTolleranza(double oreAssegnate,
                                             ConfigurazioneOreDipendente cfg,
                                             boolean configurato) {
        if (!configurato) {
            return false;
        }
        return oreAssegnate > cfg.getMassimoConTolleranza() + EPSILON
                || oreAssegnate + EPSILON < cfg.getMinimoConTolleranza();
    }

    private static String calcolaIniziali(String nomeCompleto) {
        if (nomeCompleto == null || nomeCompleto.isBlank()) {
            return "ST";
        }
        String[] parti = nomeCompleto.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(2, parti.length); i++) {
            if (!parti[i].isEmpty()) {
                sb.append(Character.toUpperCase(parti[i].charAt(0)));
            }
        }
        if (sb.length() > 0) {
            return sb.toString();
        }
        return "ST";
    }

    /**
     * Calcola l'anteprima dell'assegnazione di un turno (ore risultanti, eventuale superamento
     * e verifica disponibilità) prima della conferma da parte del Maestro.
     */
    public static AnteprimaAssegnazioneBean calcolaAnteprimaAssegnazione(Dipendente dipendente,
                                                                         List<TurnoBean> tuttiTurni,
                                                                         LocalDate lunediSettimana,
                                                                         LocalDate dataTurno,
                                                                         String oraInizio,
                                                                         String oraFine) {
        double attuali = calcolaOreDipendenteNellaSettimana(dipendente.getEmail(), tuttiTurni, lunediSettimana);
        TurnoBean simulato = new TurnoBean();
        try {
            simulato.setData(dataTurno.format(FMT_DATA));
            simulato.setOraInizio(oraInizio);
            simulato.setOraFine(oraFine);
        } catch (Exception ignored) {
            // Fallback su durata intera
        }
        double oreTurno = calcolaOreTurnoNellaSettimana(simulato, lunediSettimana);
        if (oreTurno <= 0) {
            oreTurno = calcolaDurataOre(oraInizio, oraFine);
        }
        double risultanti = ConfigurazioneOreDipendente.arrotonda(attuali + oreTurno);

        ConfigurazioneOreDipendente cfg = dipendente.getConfigurazioneOre() != null
                ? dipendente.getConfigurazioneOre() : ConfigurazioneOreDipendente.nonConfigurato();
        boolean supera = cfg.isConfigurato() && risultanti > cfg.getOreMassime() + EPSILON;
        double eccesso = supera ? ConfigurazioneOreDipendente.arrotonda(risultanti - cfg.getOreMassime()) : 0.0;

        DisponibilitaDipendente disp = dipendente.getDisponibilita() != null
                ? dipendente.getDisponibilita() : DisponibilitaDipendente.tuttoDisponibile();
        String avvisoDisp = disp.verificaCompatibilita(dataTurno, oraInizio, oraFine);

        int turniAttuali = contaTurniDipendenteNellaSettimana(dipendente.getEmail(), tuttiTurni, lunediSettimana);
        Integer maxTurni = dipendente.getMaxTurniSettimanali();
        boolean superaMaxTurni = maxTurni != null && maxTurni > 0 && (turniAttuali + 1) > maxTurni;

        return new AnteprimaAssegnazioneBean(
                dipendente.getEmail(),
                dipendente.getNome() + " " + dipendente.getCognome(),
                attuali,
                oreTurno,
                risultanti,
                cfg.getEtichettaObiettivo(),
                supera,
                eccesso,
                avvisoDisp,
                turniAttuali,
                maxTurni,
                superaMaxTurni);
    }

    /**
     * Verifica se due turni si sovrappongono oppure non rispettano il riposo minimo obbligatorio
     * (in ore) tra la fine di un turno e l'inizio dell'altro, gestendo anche turni oltre la mezzanotte.
     */
    public static boolean isConflittoORiposoInsufficiente(LocalDate dataA, String inizioA, String fineA,
                                                          LocalDate dataB, String inizioB, String fineB,
                                                          int riposoMinimoOre) {
        if (dataA == null || dataB == null) {
            return false;
        }
        LocalDateTime startA = parseInizio(dataA, inizioA);
        LocalDateTime endA = parseFine(dataA, startA, fineA);
        LocalDateTime startB = parseInizio(dataB, inizioB);
        LocalDateTime endB = parseFine(dataB, startB, fineB);

        // Sovrapposizione diretta
        if (startA.isBefore(endB) && startB.isBefore(endA)) {
            return true;
        }
        if (riposoMinimoOre <= 0) {
            return false;
        }
        long gapMinuti;
        if (!endA.isAfter(startB)) {
            gapMinuti = minutiTra(endA, startB);
        } else {
            gapMinuti = minutiTra(endB, startA);
        }
        return gapMinuti < (long) riposoMinimoOre * 60L;
    }

    private static long minutiTra(LocalDateTime inizio, LocalDateTime fine) {
        return Duration.between(inizio.atZone(ZoneOffset.UTC), fine.atZone(ZoneOffset.UTC)).toMinutes();
    }

    private static boolean isTurnoEsclusoDalConteggio(TurnoBean t) {
        if (t.getStato() == null) {
            return false;
        }
        String st = t.getStato().trim().toUpperCase(Locale.ROOT);
        return st.contains("ANNULLAT") || st.contains("ELIMINAT") || st.contains("RIFIUTAT");
    }

    public static LocalDate estraiDataTurno(String campoData, LocalDate lunediRiferimento) {
        if (campoData == null || campoData.isBlank()) {
            return null;
        }
        Matcher m = DATA_PATTERN.matcher(campoData);
        if (m.find()) {
            try {
                return LocalDate.parse(m.group(1), FMT_DATA);
            } catch (Exception ignored) {
                return null;
            }
        }
        // Dati legacy senza data esplicita (es. "Lunedi"): associati solo alla settimana corrente
        LocalDate lunediCorrente = LocalDate.now().with(DayOfWeek.MONDAY);
        if (lunediRiferimento != null && !lunediRiferimento.equals(lunediCorrente)) {
            return null;
        }
        String norm = campoData.toLowerCase(Locale.ITALIAN).replace("ì", "i");
        if (norm.contains("lun")) return lunediCorrente;
        if (norm.contains("mar")) return lunediCorrente.plusDays(1);
        if (norm.contains("mer")) return lunediCorrente.plusDays(2);
        if (norm.contains("gio")) return lunediCorrente.plusDays(3);
        if (norm.contains("ven")) return lunediCorrente.plusDays(4);
        if (norm.contains("sab")) return lunediCorrente.plusDays(5);
        if (norm.contains("dom")) return lunediCorrente.plusDays(6);
        return null;
    }

    private static LocalDateTime parseInizio(LocalDate data, String oraInizio) {
        String s = oraInizio != null ? oraInizio.trim() : "00:00";
        if ("24:00".equals(s)) {
            return data.plusDays(1).atStartOfDay();
        }
        return LocalDateTime.of(data, LocalTime.parse(s));
    }

    private static LocalDateTime parseFine(LocalDate data, LocalDateTime inizio, String oraFine) {
        String s = oraFine != null ? oraFine.trim() : "00:00";
        if ("24:00".equals(s) || "00:00".equals(s)) {
            return data.plusDays(1).atStartOfDay();
        }
        LocalDateTime fine = LocalDateTime.of(data, LocalTime.parse(s));
        if (!fine.isAfter(inizio)) {
            fine = fine.plusDays(1);
        }
        return fine;
    }
}
