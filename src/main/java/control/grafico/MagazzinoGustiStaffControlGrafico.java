package control.grafico;

import bean.IngredienteBean;
import bean.RichiestaGustoBean;
import bean.RiepilogoMagazzinoBean;
import control.applicativo.MagazzinoControl;
import control.applicativo.RichiestaGustoControl;
import frostly.exception.FrostlyException;
import java.util.function.BiConsumer;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import view.MagazzinoStaffView;
import view.StaffMenuEditorView;

/**
 * Controller Grafico dedicato alla gestione del Magazzino Materie Prime
 * e delle Richieste di Gusto su Misura da parte dello Staff (Maestro e Dipendenti):
 * - Visualizzazione scorte e segnalazioni sotto soglia
 * - Registrazione carichi manuali, scarichi manuali e rifornimenti urgenti (+5 Kg/L)
 * - Aggiunta ed eliminazione di voci a magazzino
 * - Approvazione, approvazione con rifornimento urgente e rifiuto delle proposte "Gusto su Misura".
 */
public class MagazzinoGustiStaffControlGrafico {

    private ListView<IngredienteBean> listaMagazzino;
    private Label lblRiepilogoMagazzino;
    private ListView<String> listaUrgenzeMagazzino;
    private TextField campoNomeIngredienteRifornimento;
    private TextField campoKgRifornimento;
    private TextField campoIngredienteUrgente;
    private TextField campoNuovoNomeIngrediente;
    private TextField campoNuovaQtaIngrediente;
    private TextField campoNuovaSogliaIngrediente;
    private ComboBox<String> comboNuovaUnitaIngrediente;
    private ListView<String> listaRichiesteGusto;
    private TextField campoCodRichiesta;
    private TextField campoRispostaGusto;
    private ComboBox<String> comboCategoriaMagazzino;
    private TextField campoRicercaMagazzino;
    private String categoriaMagazzinoSelezionata = "Tutti";
    private String testoRicercaCorrente = "";
    private final BiConsumer<String, Boolean> notificaEsito;
    private final Runnable onAggiornaGlobale;

    public MagazzinoGustiStaffControlGrafico(BiConsumer<String, Boolean> notificaEsito,
                                             Runnable onAggiornaGlobale) {
        this.notificaEsito = notificaEsito;
        this.onAggiornaGlobale = onAggiornaGlobale;
    }

    public void legaFiltriMagazzino(ComboBox<String> comboCategoriaMagazzino, TextField campoRicercaMagazzino) {
        this.comboCategoriaMagazzino = comboCategoriaMagazzino;
        this.campoRicercaMagazzino = campoRicercaMagazzino;
        if (this.comboCategoriaMagazzino != null) {
            this.comboCategoriaMagazzino.getItems().setAll(
                    "Tutte le Categorie",
                    "🔴 Da Riordinare / Sotto Soglia",
                    "⛔ Esauriti (0)",
                    "🍨 Gelati",
                    "☕ Caffetteria",
                    "🍵 Tè e Tisane",
                    "🍪 Biscotti",
                    "🥧 Crostate",
                    "🍫 Cioccolate calde",
                    "🥤 Bevande",
                    "🥞 Crepes",
                    "🥛 Panna",
                    "📦 Laboratorio & Basi"
            );
            this.comboCategoriaMagazzino.setValue("Tutte le Categorie");
            this.comboCategoriaMagazzino.valueProperty().addListener((obs, oldVal, newVal) -> {
                this.categoriaMagazzinoSelezionata = pulisciNomeCategoria(newVal);
                applicaFiltriMagazzino();
            });
        }
        if (this.campoRicercaMagazzino != null) {
            this.campoRicercaMagazzino.textProperty().addListener((obs, oldVal, newVal) -> {
                this.testoRicercaCorrente = (newVal != null) ? newVal.trim().toLowerCase() : "";
                applicaFiltriMagazzino();
            });
        }
    }

    private String pulisciNomeCategoria(String raw) {
        if (raw == null || raw.contains("Tutte")) return "Tutti";
        if (raw.contains("Da Riordinare")) return "DA_RIORDINARE";
        if (raw.contains("Esauriti")) return "ESAURITI";
        int primoSpazio = raw.indexOf(' ');
        return (primoSpazio > 0) ? raw.substring(primoSpazio + 1).trim() : raw.trim();
    }

    public void legaCampiMagazzino(ListView<IngredienteBean> listaMagazzino,
                                   Label lblRiepilogoMagazzino,
                                   ListView<String> listaUrgenzeMagazzino,
                                   TextField campoNomeIngredienteRifornimento,
                                   TextField campoKgRifornimento,
                                   TextField campoIngredienteUrgente) {
        this.listaMagazzino = listaMagazzino;
        this.lblRiepilogoMagazzino = lblRiepilogoMagazzino;
        this.listaUrgenzeMagazzino = listaUrgenzeMagazzino;
        this.campoNomeIngredienteRifornimento = campoNomeIngredienteRifornimento;
        this.campoKgRifornimento = campoKgRifornimento;
        this.campoIngredienteUrgente = campoIngredienteUrgente;
    }

    public void legaCampiNuovoIngrediente(TextField campoNuovoNomeIngrediente,
                                          TextField campoNuovaQtaIngrediente,
                                          TextField campoNuovaSogliaIngrediente,
                                          ComboBox<String> comboNuovaUnitaIngrediente) {
        this.campoNuovoNomeIngrediente = campoNuovoNomeIngrediente;
        this.campoNuovaQtaIngrediente = campoNuovaQtaIngrediente;
        this.campoNuovaSogliaIngrediente = campoNuovaSogliaIngrediente;
        this.comboNuovaUnitaIngrediente = comboNuovaUnitaIngrediente;
        if (this.comboNuovaUnitaIngrediente != null) {
            this.comboNuovaUnitaIngrediente.getItems().setAll(
                    "Kg", "Litri", "Bustine", "Bottiglie", "Porzioni", "Pezzi"
            );
            this.comboNuovaUnitaIngrediente.setValue("Kg");
        }
    }

    public void legaCampiRichiesteGusto(ListView<String> listaRichiesteGusto,
                                        TextField campoCodRichiesta,
                                        TextField campoRispostaGusto) {
        this.listaRichiesteGusto = listaRichiesteGusto;
        this.campoCodRichiesta = campoCodRichiesta;
        this.campoRispostaGusto = campoRispostaGusto;
    }

    public void inizializza(Runnable onSelezionaTabMagazzino) {
        MagazzinoStaffView.configuraCelleMagazzino(listaMagazzino);
        MagazzinoStaffView.configuraCelleUrgenzeMagazzino(listaUrgenzeMagazzino);

        if (listaUrgenzeMagazzino != null) {
            listaUrgenzeMagazzino.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal != null && newVal.contains("|")) {
                    String nome = newVal.split("\\|")[0].replace("⚠️", "").trim();
                    onSelezionaTabMagazzino.run();
                    if (campoNomeIngredienteRifornimento != null) {
                        campoNomeIngredienteRifornimento.setText(nome);
                    }
                    if (campoKgRifornimento != null) {
                        campoKgRifornimento.requestFocus();
                    }
                }
            });
        }

        if (listaMagazzino != null) {
            listaMagazzino.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal != null && campoNomeIngredienteRifornimento != null) {
                    campoNomeIngredienteRifornimento.setText(newVal.getNome());
                    if (campoKgRifornimento != null) {
                        campoKgRifornimento.requestFocus();
                    }
                }
            });
        }

        if (listaRichiesteGusto != null) {
            listaRichiesteGusto.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal != null && newVal.contains("|") && campoCodRichiesta != null) {
                    campoCodRichiesta.setText(newVal.split("\\|")[0].trim());
                }
            });
        }
    }

    /**
     * Aggiorna le liste di magazzino e richieste gusto interpretando le Bean restituite
     * dai controller applicativi e restituisce il numero di materie prime sotto soglia.
     */
    public int aggiornaMagazzinoERichieste() {
        if (listaRichiesteGusto != null) {
            listaRichiesteGusto.getItems().clear();
            for (RichiestaGustoBean r : new RichiestaGustoControl().visualizzaTutteRichieste()) {
                listaRichiesteGusto.getItems().add(r.getCodiceRichiesta() + " | Cliente: " + r.getNomeCliente()
                        + " | Gusto: '" + r.getNomeGustoProposto() + "' (" + r.getQuantitaRichiestaKg() + " kg)"
                        + " | Ing: " + r.getNomeIngredientePrincipale() + " | Stato: " + r.getStato());
            }
        }

        RiepilogoMagazzinoBean riepilogo = new MagazzinoControl()
                .ottieniRiepilogoMagazzino(categoriaMagazzinoSelezionata, testoRicercaCorrente);
        int sottoSoglia = riepilogo.getNumeroSottoSoglia();

        if (listaMagazzino != null) {
            listaMagazzino.getItems().setAll(riepilogo.getIngredientiFiltrati());
            if (lblRiepilogoMagazzino != null) {
                lblRiepilogoMagazzino.setText(sottoSoglia == 0
                        ? "✅ Tutte le scorte sono sufficienti"
                        : "⚠️ " + sottoSoglia + " ingredienti sotto soglia: da riordinare");
            }
        }

        if (listaUrgenzeMagazzino != null) {
            listaUrgenzeMagazzino.getItems().clear();
            for (IngredienteBean ing : riepilogo.getIngredientiSottoSoglia()) {
                listaUrgenzeMagazzino.getItems().add(ing.getNome() + " | Rimanenti: "
                        + ing.getQuantitaDisponibile() + " " + ing.getUnitaMisura()
                        + " (Min: " + ing.getSogliaMinima() + ")");
            }
            if (sottoSoglia == 0) {
                listaUrgenzeMagazzino.getItems().add("✅ Nessuna mancanza: materie prime ottimali");
            }
        }
        return sottoSoglia;
    }

    private void applicaFiltriMagazzino() {
        if (listaMagazzino == null) {
            return;
        }
        RiepilogoMagazzinoBean riepilogo = new MagazzinoControl()
                .ottieniRiepilogoMagazzino(categoriaMagazzinoSelezionata, testoRicercaCorrente);
        listaMagazzino.getItems().setAll(riepilogo.getIngredientiFiltrati());
    }

    public void registraRifornimentoManuale() {
        try {
            String nome = campoNomeIngredienteRifornimento != null ? campoNomeIngredienteRifornimento.getText() : null;
            if (nome == null || nome.trim().isEmpty()) {
                notificaEsito.accept("⚠️ Seleziona prima una materia prima dalla lista.", true);
                return;
            }
            IngredienteBean bean = new IngredienteBean();
            bean.setNome(nome.trim());
            bean.setQuantitaDaTesto(
                    campoKgRifornimento != null ? campoKgRifornimento.getText() : null,
                    false,
                    "Inserisci la quantita' arrivata (in Kg o Litri).");
            new MagazzinoControl().rifornisciIngredienteMagazzino(bean.getNome(), bean.getQuantitaDisponibile());
            notificaEsito.accept("✅ Carico registrato: aggiunti " + bean.getQuantitaDisponibile()
                    + " a '" + bean.getNome() + "' in magazzino!", false);
            if (campoKgRifornimento != null) {
                campoKgRifornimento.clear();
            }
            onAggiornaGlobale.run();
        } catch (FrostlyException e) {
            notificaEsito.accept("⚠️ " + e.getMessage(), true);
        }
    }

    public void registraScaricoManuale() {
        try {
            String nome = campoNomeIngredienteRifornimento != null ? campoNomeIngredienteRifornimento.getText() : null;
            if (nome == null || nome.trim().isEmpty()) {
                notificaEsito.accept("⚠️ Seleziona prima una voce dalla lista del magazzino.", true);
                return;
            }
            IngredienteBean bean = new IngredienteBean();
            bean.setNome(nome.trim());
            bean.setQuantitaDaTesto(
                    campoKgRifornimento != null ? campoKgRifornimento.getText() : null,
                    false,
                    "Inserisci la quantita' da scaricare.");
            new MagazzinoControl().scaricaIngredienteMagazzino(bean.getNome(), bean.getQuantitaDisponibile());
            notificaEsito.accept("📤 Scarico registrato: scaricati " + bean.getQuantitaDisponibile()
                    + " di '" + bean.getNome() + "' dal magazzino!", false);
            if (campoKgRifornimento != null) {
                campoKgRifornimento.clear();
            }
            onAggiornaGlobale.run();
        } catch (FrostlyException e) {
            notificaEsito.accept("⚠️ " + e.getMessage(), true);
        }
    }

    private Window ricavaFinestraAttiva() {
        if (listaMagazzino != null && listaMagazzino.getScene() != null) {
            return listaMagazzino.getScene().getWindow();
        }
        if (campoNomeIngredienteRifornimento != null && campoNomeIngredienteRifornimento.getScene() != null) {
            return campoNomeIngredienteRifornimento.getScene().getWindow();
        }
        return null;
    }

    public void aggiungiNuovoIngrediente() {
        try {
            String nome = campoNuovoNomeIngrediente != null ? campoNuovoNomeIngrediente.getText() : null;
            if (nome == null || nome.trim().isEmpty()) {
                Window win = ricavaFinestraAttiva();
                if (win != null) {
                    StaffMenuEditorView.mostraPopupAvviso(win, "Nome Mancante", "Inserisci il nome del prodotto o materia prima da aggiungere al magazzino.");
                }
                notificaEsito.accept("⚠️ Inserisci il nome della nuova voce di magazzino.", true);
                return;
            }
            String qtaStr = campoNuovaQtaIngrediente != null ? campoNuovaQtaIngrediente.getText() : null;
            String sogliaStr = campoNuovaSogliaIngrediente != null ? campoNuovaSogliaIngrediente.getText() : null;
            String unita = comboNuovaUnitaIngrediente != null ? comboNuovaUnitaIngrediente.getValue() : null;

            IngredienteBean bean = new IngredienteBean();
            bean.setNome(nome.trim());
            bean.setQuantitaDaTesto(qtaStr, true, "");
            bean.setSogliaMinimaDaTesto(sogliaStr);
            bean.setUnitaMisura(unita);

            new MagazzinoControl().aggiungiNuovoIngrediente(bean);

            notificaEsito.accept("✅ Nuova voce '" + nome.trim() + "' aggiunta con successo al magazzino!", false);
            if (campoNuovoNomeIngrediente != null) campoNuovoNomeIngrediente.clear();
            if (campoNuovaQtaIngrediente != null) campoNuovaQtaIngrediente.clear();
            if (campoNuovaSogliaIngrediente != null) campoNuovaSogliaIngrediente.clear();

            onAggiornaGlobale.run();
        } catch (FrostlyException e) {
            Window win = ricavaFinestraAttiva();
            if (win != null) {
                StaffMenuEditorView.mostraPopupAvviso(win, "Attenzione", e.getMessage());
            }
            notificaEsito.accept("⚠️ " + e.getMessage(), true);
        }
    }

    public void eliminaIngredienteSelezionato() {
        try {
            String nome = campoNomeIngredienteRifornimento != null ? campoNomeIngredienteRifornimento.getText() : null;
            if (nome == null || nome.trim().isEmpty()) {
                Window win = ricavaFinestraAttiva();
                if (win != null) {
                    StaffMenuEditorView.mostraPopupAvviso(win, "Selezione Mancante", "Seleziona prima dalla lista del magazzino la voce da eliminare.");
                }
                notificaEsito.accept("⚠️ Seleziona prima dalla lista la voce da eliminare dal magazzino.", true);
                return;
            }
            new MagazzinoControl().eliminaIngredienteMagazzino(nome.trim());
            notificaEsito.accept("🗑 Voce '" + nome.trim() + "' eliminata definitivamente dal magazzino!", false);
            if (campoNomeIngredienteRifornimento != null) campoNomeIngredienteRifornimento.clear();
            if (campoKgRifornimento != null) campoKgRifornimento.clear();

            onAggiornaGlobale.run();
        } catch (FrostlyException e) {
            Window win = ricavaFinestraAttiva();
            if (win != null) {
                StaffMenuEditorView.mostraPopupAvviso(win, "Attenzione", e.getMessage());
            }
            notificaEsito.accept("⚠️ " + e.getMessage(), true);
        }
    }

    public void rifornisciUrgente() {
        try {
            String nome = campoIngredienteUrgente != null ? campoIngredienteUrgente.getText() : null;
            if (nome == null || nome.trim().isEmpty()) {
                notificaEsito.accept("⚠️ Seleziona prima una materia prima sotto soglia dalla lista.", true);
                return;
            }
            new MagazzinoControl().rifornisciUrgente(nome.trim());
            notificaEsito.accept("⚡ Scorte rifornite con successo (rifornimento urgente) per: " + nome.trim(), false);
            onAggiornaGlobale.run();
        } catch (FrostlyException e) {
            notificaEsito.accept("⚠️ " + e.getMessage(), true);
        }
    }

    public void approvaGusto() {
        try {
            new RichiestaGustoControl().approvaRichiestaGusto(
                    campoCodRichiesta.getText(), campoRispostaGusto.getText());
            notificaEsito.accept("✅ Richiesta gusto approvata e ingrediente scalato dal magazzino!", false);
            onAggiornaGlobale.run();
        } catch (FrostlyException e) {
            notificaEsito.accept("⚠️ " + e.getMessage(), true);
        }
    }

    public void rifornisciEAprovaGusto() {
        try {
            new RichiestaGustoControl().approvaConRifornimentoUrgente(
                    campoCodRichiesta.getText(), campoRispostaGusto.getText());
            notificaEsito.accept("✅ Rifornimento urgente effettuato e gusto approvato!", false);
            onAggiornaGlobale.run();
        } catch (FrostlyException e) {
            notificaEsito.accept("⚠️ " + e.getMessage(), true);
        }
    }

    public void rifiutaGusto() {
        try {
            new RichiestaGustoControl().rifiutaRichiestaGusto(
                    campoCodRichiesta.getText(), campoRispostaGusto.getText());
            notificaEsito.accept("ℹ️ Richiesta gusto rifiutata.", false);
            onAggiornaGlobale.run();
        } catch (FrostlyException e) {
            notificaEsito.accept("⚠️ " + e.getMessage(), true);
        }
    }
}
