package control.applicativo;

import bean.ScontrinoBean;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Servizio applicativo che prepara lo scontrino digitale al termine del pagamento:
 * crea il testo leggibile per il QR Code offline e salva la ricevuta HTML su disco.
 */
public class ScontrinoDigitaleService {

    private static final Logger LOGGER = Logger.getLogger(ScontrinoDigitaleService.class.getName());

    /**
     * Genera il testo offline per il QR Code e salva lo scontrino HTML in {@code scontrini/}.
     * Restituisce l'indirizzo del file locale creato (oppure {@code null} se non salvato).
     */
    public String registraScontrino(ScontrinoBean scontrino, Function<ScontrinoBean, String> renderer) {
        if (scontrino == null) {
            return null;
        }

        // 1. Prepara il testo da mostrare quando si inquadra il QR Code col telefono
        scontrino.setTestoQr(costruisciTestoQr(scontrino));

        if (renderer == null) {
            return null;
        }

        // 2. Salva la versione HTML nella cartella locale "scontrini/" per aprirla sul Mac
        try {
            Path cartella = Paths.get("scontrini");
            Files.createDirectories(cartella);

            Path fileHtml = cartella.resolve(calcolaNomeFile(scontrino));
            String html = renderer.apply(scontrino);
            Files.writeString(fileHtml, html, StandardCharsets.UTF_8);

            String uriLocale = fileHtml.toUri().toString();
            scontrino.setUrlScontrino(uriLocale);
            return uriLocale;
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Impossibile salvare lo scontrino locale: {0}", e.getMessage());
            return null;
        }
    }

    private String calcolaNomeFile(ScontrinoBean scontrino) {
        String codice = scontrino.getCodiceTransazione();
        if (codice == null || codice.isBlank()) {
            codice = "DOC-" + System.currentTimeMillis();
        }
        return codice.trim().replaceAll("[^A-Za-z0-9_-]", "_") + ".html";
    }

    private String costruisciTestoQr(ScontrinoBean s) {
        StringBuilder sb = new StringBuilder("FROSTLY - Scontrino Digitale\n");
        if (s.getCodiceOrdine() != null && !s.getCodiceOrdine().isBlank()) {
            sb.append("Ordine: ").append(s.getCodiceOrdine()).append('\n');
        }
        if (s.getCodiceTransazione() != null && !s.getCodiceTransazione().isBlank()) {
            sb.append("Transazione: ").append(s.getCodiceTransazione()).append('\n');
        }
        if (s.getNomeCliente() != null && !s.getNomeCliente().isBlank()) {
            sb.append("Cliente: ").append(s.getNomeCliente()).append('\n');
        }
        if (s.getDataOra() != null && !s.getDataOra().isBlank()) {
            sb.append("Data: ").append(s.getDataOra()).append('\n');
        }
        sb.append("Totale: ").append(String.format(Locale.ITALY, "%.2f EUR", s.getImportoTotale()));
        return sb.toString();
    }
}
