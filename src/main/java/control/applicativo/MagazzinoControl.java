package control.applicativo;

import bean.GustoBean;
import bean.IngredienteBean;
import bean.RiepilogoMagazzinoBean;
import dao.DAOFactory;
import dao.GustoDAO;
import dao.IngredienteDAO;
import frostly.exception.DatiNonValidiException;
import frostly.exception.FrostlyException;
import frostly.exception.IngredienteEsauritoException;
import frostly.exception.RisorsaNonTrovataException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import model.Gusto;
import model.Ingrediente;
import model.OrdineCliente;
import model.VaschettaOrdinata;

/**
 * Controller applicativo dedicato alla gestione delle giacenze di magazzino
 * e alla produzione di vaschette di gelato nel laboratorio.
 */
public class MagazzinoControl {

    public static final double QUANTITA_RIFORNIMENTO_URGENTE = 5.0;
    private static final Pattern PATTERN_QUANTITA_RIGA = Pattern.compile("^(\\d+)x\\s+(\\S.*)$");

    private final IngredienteDAO ingredienteDAO;
    private final GustoDAO gustoDAO;

    public MagazzinoControl() {
        this(DAOFactory.getIngredienteDAO(), DAOFactory.getGustoDAO());
    }

    public static String inferisciCategoriaIngrediente(String nome, String unita) {
        return Ingrediente.inferisciCategoria(nome, unita);
    }

    public MagazzinoControl(IngredienteDAO ingredienteDAO, GustoDAO gustoDAO) {
        this.ingredienteDAO = ingredienteDAO;
        this.gustoDAO = gustoDAO;
    }

    public List<IngredienteBean> visualizzaMagazzino() {
        List<IngredienteBean> risultato = new ArrayList<>();
        for (Ingrediente ing : ingredienteDAO.caricaTuttiIngredienti()) {
            risultato.add(new IngredienteBean(
                    ing.getNome(),
                    Math.round(ing.getQuantitaDisponibile() * 100.0) / 100.0,
                    ing.getSogliaMinima(),
                    ing.getUnitaMisura(),
                    ing.isSottoSoglia(),
                    ing.getCategoria()));
        }
        return risultato;
    }

    /**
     * Interroga il DAO del magazzino, applica i filtri di dominio (categoria, scorte sotto soglia,
     * esauriti, ricerca testuale) e restituisce tutto wrappato in una RiepilogoMagazzinoBean.
     */
    public RiepilogoMagazzinoBean ottieniRiepilogoMagazzino(String categoriaFiltro, String testoRicerca) {
        List<IngredienteBean> tutti = visualizzaMagazzino();
        List<IngredienteBean> filtrati = new ArrayList<>();
        List<IngredienteBean> sottoSoglia = new ArrayList<>();
        String query = testoRicerca != null ? testoRicerca.trim().toLowerCase() : "";

        for (IngredienteBean ing : tutti) {
            if (ing.isSottoSoglia()) {
                sottoSoglia.add(ing);
            }
            if (corrispondeAlFiltro(ing, categoriaFiltro, query)) {
                filtrati.add(ing);
            }
        }

        RiepilogoMagazzinoBean riepilogo = new RiepilogoMagazzinoBean();
        riepilogo.setIngredientiFiltrati(filtrati);
        riepilogo.setIngredientiSottoSoglia(sottoSoglia);
        riepilogo.setNumeroSottoSoglia(sottoSoglia.size());
        return riepilogo;
    }

    private boolean corrispondeAlFiltro(IngredienteBean ing, String categoriaFiltro, String query) {
        if ("DA_RIORDINARE".equals(categoriaFiltro)) {
            if (!ing.isSottoSoglia()) {
                return false;
            }
        } else if ("ESAURITI".equals(categoriaFiltro)) {
            if (ing.getQuantitaDisponibile() > 0.0) {
                return false;
            }
        } else if (categoriaFiltro != null
                && !"Tutti".equalsIgnoreCase(categoriaFiltro)
                && !ing.appartieneACategoria(categoriaFiltro)) {
            return false;
        }
        if (!query.isEmpty()) {
            String nome = ing.getNome() != null ? ing.getNome().toLowerCase() : "";
            String cat = ing.getCategoria() != null ? ing.getCategoria().toLowerCase() : "";
            return nome.contains(query) || cat.contains(query);
        }
        return true;
    }

    public void rifornisciUrgente(String nomeIngrediente) throws FrostlyException {
        rifornisciIngredienteMagazzino(nomeIngrediente, QUANTITA_RIFORNIMENTO_URGENTE);
    }

    public GustoBean avviaProduzioneGusto(String nomeGusto, int numeroVaschette) throws FrostlyException {
        if (numeroVaschette <= 0) {
            throw new DatiNonValidiException("Il numero di vaschette da produrre deve essere maggiore di zero.");
        }
        Gusto gusto = gustoDAO.trovaGustoPerNome(nomeGusto);
        if (gusto == null) {
            throw new RisorsaNonTrovataException("Gusto non trovato: " + nomeGusto);
        }

        gusto.getRicetta().consumaIngredientiPerProduzione(numeroVaschette);
        gusto.incrementaProduzione(numeroVaschette);

        for (Ingrediente ing : ingredienteDAO.caricaTuttiIngredienti()) {
            ingredienteDAO.aggiornaIngrediente(ing);
        }

        return new GustoBean(gusto.getNome(), gusto.getDescrizione(), gusto.getAllergeni(),
                gusto.getPrezzoAlKg(), gusto.isDisponibileOggi(), gusto.getVaschetteDisponibili());
    }

    public void rifornisciIngredienteMagazzino(String nomeIngrediente, double quantitaAggiunta)
            throws FrostlyException {
        if (quantitaAggiunta <= 0) {
            throw new DatiNonValidiException("La quantita' di rifornimento deve essere positiva.");
        }
        Ingrediente ing = ingredienteDAO.trovaIngredientePerNome(nomeIngrediente);
        if (ing == null) {
            throw new RisorsaNonTrovataException("Ingrediente non trovato: " + nomeIngrediente);
        }
        ing.rifornisci(quantitaAggiunta);
        ingredienteDAO.aggiornaIngrediente(ing);
    }

    public void scaricaIngredienteMagazzino(String nomeIngrediente, double quantitaDaScaricare)
            throws FrostlyException {
        if (quantitaDaScaricare <= 0) {
            throw new DatiNonValidiException("La quantita' di scarico deve essere positiva.");
        }
        Ingrediente ing = ingredienteDAO.trovaIngredientePerNome(nomeIngrediente);
        if (ing == null) {
            throw new RisorsaNonTrovataException("Ingrediente non trovato: " + nomeIngrediente);
        }
        ing.consuma(quantitaDaScaricare);
        ingredienteDAO.aggiornaIngrediente(ing);
    }

    public void aggiungiNuovoIngrediente(IngredienteBean bean) throws FrostlyException {
        if (bean == null) {
            throw new DatiNonValidiException("I dati del nuovo prodotto non possono essere nulli.");
        }
        String nome = bean.getNome() != null ? bean.getNome().trim() : "";
        if (nome.isEmpty()) {
            throw new DatiNonValidiException("Inserire il nome del prodotto o materia prima.");
        }
        if (bean.getQuantitaDisponibile() < 0) {
            throw new DatiNonValidiException("La quantita' iniziale non puo' essere negativa.");
        }
        if (bean.getSogliaMinima() < 0) {
            throw new DatiNonValidiException("La soglia minima non puo' essere negativa.");
        }
        String unita = bean.getUnitaMisura() != null ? bean.getUnitaMisura().trim() : "";
        if (unita.isEmpty()) {
            throw new DatiNonValidiException("Selezionare un'unita' di misura valida (es. Kg, Litri, Bustine, Bottiglie, Porzioni, Pezzi).");
        }
        if (ingredienteDAO.trovaIngredientePerNome(nome) != null) {
            throw new DatiNonValidiException("La voce '" + nome + "' e' gia' presente a magazzino.");
        }

        String categoria = (bean.getCategoria() != null && !bean.getCategoria().trim().isEmpty())
                ? bean.getCategoria().trim()
                : Ingrediente.inferisciCategoria(nome, unita);
        Ingrediente nuovo = new Ingrediente(nome, bean.getQuantitaDisponibile(), bean.getSogliaMinima(), unita, categoria);
        ingredienteDAO.salvaNuovoIngrediente(nuovo);
    }

    public void eliminaIngredienteMagazzino(String nomeIngrediente) throws FrostlyException {
        if (nomeIngrediente == null || nomeIngrediente.trim().isEmpty()) {
            throw new DatiNonValidiException("Selezionare la voce di magazzino da eliminare.");
        }
        String nome = nomeIngrediente.trim();
        Ingrediente ing = ingredienteDAO.trovaIngredientePerNome(nome);
        if (ing == null) {
            throw new RisorsaNonTrovataException("Voce '" + nome + "' non trovata nel magazzino.");
        }
        ingredienteDAO.eliminaIngrediente(nome);
    }

    /**
     * Verifica in sola lettura che tutte le giacenze necessarie all'ordine siano sufficienti.
     */
    public void verificaDisponibilitaScorteOrdine(OrdineCliente ordine) throws FrostlyException {
        if (ordine == null || ingredienteDAO == null) {
            return;
        }
        Map<Ingrediente, Double> consumiTotali = calcolaConsumiAggregati(ordine);
        verificaScorteSufficienti(consumiTotali);
    }

    /**
     * Scarica in modo atomico tutte le giacenze associate a un ordine.
     * Se un ingrediente non basta non modifica nulla; se un aggiornamento fallisce a meta'
     * ciclo ripristina le giacenze gia' scalate prima di rilanciare l'eccezione.
     */
    public void scalaGiacenzePerOrdine(OrdineCliente ordine) throws FrostlyException {
        if (ordine == null || ingredienteDAO == null) {
            return;
        }
        Map<Ingrediente, Double> consumiTotali = calcolaConsumiAggregati(ordine);
        verificaScorteSufficienti(consumiTotali);

        Map<Ingrediente, Double> scaricati = new LinkedHashMap<>();
        try {
            for (Map.Entry<Ingrediente, Double> entry : consumiTotali.entrySet()) {
                Ingrediente ing = entry.getKey();
                double quantita = entry.getValue();
                if (quantita <= 0.0) {
                    continue;
                }
                ing.consuma(quantita);
                ingredienteDAO.aggiornaIngrediente(ing);
                scaricati.put(ing, quantita);
            }
        } catch (FrostlyException | RuntimeException ex) {
            for (Map.Entry<Ingrediente, Double> entry : scaricati.entrySet()) {
                Ingrediente ing = entry.getKey();
                double quantita = entry.getValue();
                ing.rifornisci(quantita);
                try {
                    ingredienteDAO.aggiornaIngrediente(ing);
                } catch (RuntimeException ignored) {
                    // Prosegue il rollback sugli altri ingredienti gia' scaricati
                }
            }
            throw ex;
        }
    }

    /**
     * Ripristina le giacenze precedentemente scaricate per un ordine (es. disdetta o errore di salvataggio).
     */
    public void ripristinaGiacenzePerOrdine(OrdineCliente ordine) {
        if (ordine == null || ingredienteDAO == null) {
            return;
        }
        Map<Ingrediente, Double> consumiTotali = calcolaConsumiAggregati(ordine);
        for (Map.Entry<Ingrediente, Double> entry : consumiTotali.entrySet()) {
            Ingrediente ing = entry.getKey();
            double quantita = entry.getValue();
            if (quantita <= 0.0) {
                continue;
            }
            ing.rifornisci(quantita);
            ingredienteDAO.aggiornaIngrediente(ing);
        }
    }

    private void verificaScorteSufficienti(Map<Ingrediente, Double> consumiTotali)
            throws IngredienteEsauritoException {
        for (Map.Entry<Ingrediente, Double> entry : consumiTotali.entrySet()) {
            Ingrediente ing = entry.getKey();
            double richiesto = entry.getValue();
            if (!ing.haScortaSufficiente(richiesto)) {
                double mancante = richiesto - ing.getQuantitaDisponibile();
                throw new IngredienteEsauritoException(ing.getNome(), mancante);
            }
        }
    }

    private Map<Ingrediente, Double> calcolaConsumiAggregati(OrdineCliente ordine) {
        Map<Ingrediente, Double> totali = new LinkedHashMap<>();
        if (ordine == null || ingredienteDAO == null) {
            return totali;
        }

        if (!ordine.getVaschette().isEmpty()) {
            for (VaschettaOrdinata vo : ordine.getVaschette()) {
                if (vo.getPesoKg() > 0.0) {
                    accumulaConsumiGelato(totali, vo.getGusti(), vo.getPesoKg(),
                            vo.isConPanna(), vo.isConGranellaBronte());
                } else {
                    accumulaConsumiArticoloMenu(totali, vo.getGusti(), vo.getDescrizione(), 1);
                }
            }
        } else if (ordine.getDescrizioneDettagliata() != null && !ordine.getDescrizioneDettagliata().isBlank()) {
            accumulaConsumiDaDescrizione(totali, ordine);
        } else if (ordine.getGusto() != null || ordine.getPesoKg() > 0.0) {
            List<Gusto> gusti = new ArrayList<>();
            if (ordine.getGusto() != null) {
                gusti.add(ordine.getGusto());
            }
            accumulaConsumiGelato(totali, gusti, ordine.getPesoKg(), false, false);
        }
        return totali;
    }

    private void accumulaConsumiDaDescrizione(Map<Ingrediente, Double> totali, OrdineCliente ordine) {
        String[] segmenti = ordine.getDescrizioneDettagliata().split("\\|");
        for (String seg : segmenti) {
            String testo = seg.trim();
            if (testo.isEmpty()) {
                continue;
            }
            int quantita = 1;
            Matcher matcher = PATTERN_QUANTITA_RIGA.matcher(testo);
            if (matcher.matches()) {
                quantita = Integer.parseInt(matcher.group(1));
                testo = matcher.group(2).trim();
            }
            String testoLower = testo.toLowerCase(Locale.ROOT);
            if (testoLower.startsWith("vaschetta")) {
                double peso = estraiPesoDaDescrizioneVaschetta(testoLower, ordine.getPesoKg());
                List<Gusto> gusti = new ArrayList<>();
                if (ordine.getGusto() != null) {
                    gusti.add(ordine.getGusto());
                }
                boolean conPanna = testoLower.contains("panna");
                boolean conGranella = testoLower.contains("granella");
                for (int q = 0; q < quantita; q++) {
                    accumulaConsumiGelato(totali, gusti, peso, conPanna, conGranella);
                }
            } else {
                accumulaConsumiArticoloMenu(totali, null, testo, quantita);
            }
        }
    }

    private double estraiPesoDaDescrizioneVaschetta(String descLower, double pesoDefault) {
        if (descLower.contains("1000g") || descLower.contains("1 kg") || descLower.contains("1kg")) {
            return 1.0;
        }
        if (descLower.contains("750g")) {
            return 0.75;
        }
        if (descLower.contains("500g")) {
            return 0.50;
        }
        if (descLower.contains("350g")) {
            return 0.35;
        }
        if (pesoDefault > 0.0) {
            return pesoDefault;
        }
        return 0.50;
    }

    private void accumulaConsumiArticoloMenu(Map<Ingrediente, Double> totali,
                                             List<Gusto> gusti,
                                             String descrizione,
                                             int quantita) {
        String nomeProdotto = null;
        String categoria = "";
        if (gusti != null && !gusti.isEmpty()) {
            nomeProdotto = gusti.get(0).getNome();
            categoria = gusti.get(0).getCategoria();
        }
        if (nomeProdotto == null && descrizione != null) {
            int idx = descrizione.indexOf('(');
            if (idx > 0) {
                nomeProdotto = descrizione.substring(0, idx).trim();
            } else {
                nomeProdotto = descrizione.trim();
            }
        }
        if (nomeProdotto == null || nomeProdotto.isEmpty() || quantita <= 0) {
            return;
        }

        Map<String, Double> consumiRicetta = CorrelazioneMagazzino.calcolaConsumoArticolo(nomeProdotto, categoria);
        for (Map.Entry<String, Double> entry : consumiRicetta.entrySet()) {
            aggiungiSePresente(totali, entry.getKey(), entry.getValue() * quantita);
        }

        if (!CorrelazioneMagazzino.isProdottoEspresso(nomeProdotto, categoria)) {
            Ingrediente ing = ingredienteDAO.trovaIngredientePerNome(nomeProdotto);
            if (ing == null) {
                ing = CorrelazioneMagazzino.trovaArticoloDiretto(
                        ingredienteDAO.caricaTuttiIngredienti(), nomeProdotto);
            }
            if (ing != null) {
                sommaConsumo(totali, ing, 1.0 * quantita);
            }
        }
    }

    private void accumulaConsumiGelato(Map<Ingrediente, Double> totali,
                                       List<Gusto> gusti,
                                       double pesoKg,
                                       boolean conPanna,
                                       boolean conGranella) {
        Map<String, Double> consumiGelato = CorrelazioneMagazzino.calcolaConsumoVaschettaGelato(
                gusti, pesoKg, conPanna, conGranella);
        for (Map.Entry<String, Double> entry : consumiGelato.entrySet()) {
            aggiungiSePresente(totali, entry.getKey(), entry.getValue());
        }
    }

    private void aggiungiSePresente(Map<Ingrediente, Double> totali, String nomeIngrediente, double quantita) {
        if (quantita <= 0.0 || ingredienteDAO == null) {
            return;
        }
        Ingrediente ing = ingredienteDAO.trovaIngredientePerNome(nomeIngrediente);
        if (ing != null) {
            sommaConsumo(totali, ing, quantita);
        }
    }

    private void sommaConsumo(Map<Ingrediente, Double> totali, Ingrediente ing, double quantita) {
        Double precedente = totali.get(ing);
        if (precedente == null) {
            totali.put(ing, quantita);
        } else {
            totali.put(ing, precedente + quantita);
        }
    }
}
