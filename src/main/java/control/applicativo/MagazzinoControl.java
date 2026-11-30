package control.applicativo;

import bean.GustoBean;
import bean.IngredienteBean;
import bean.RiepilogoMagazzinoBean;
import dao.DAOFactory;
import dao.GustoDAO;
import dao.IngredienteDAO;
import frostly.exception.DatiNonValidiException;
import frostly.exception.FrostlyException;
import frostly.exception.RisorsaNonTrovataException;
import java.util.ArrayList;
import java.util.List;
import model.Gusto;
import model.Ingrediente;

/**
 * Controller applicativo dedicato alla gestione delle giacenze di magazzino
 * e alla produzione di vaschette di gelato nel laboratorio.
 */
public class MagazzinoControl {

    public static final double QUANTITA_RIFORNIMENTO_URGENTE = 5.0;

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
}
