package bean;

import java.util.ArrayList;
import java.util.List;

/**
 * Bean che incapsula il riepilogo del magazzino elaborato dal controller applicativo:
 * elenco filtrato per la vista corrente ed elenco delle materie prime sotto soglia.
 */
public class RiepilogoMagazzinoBean {

    private List<IngredienteBean> ingredientiFiltrati = new ArrayList<>();
    private List<IngredienteBean> ingredientiSottoSoglia = new ArrayList<>();
    private int numeroSottoSoglia;

    public RiepilogoMagazzinoBean() {
        // Costruttore vuoto POJO
    }

    public List<IngredienteBean> getIngredientiFiltrati() {
        return ingredientiFiltrati;
    }

    public void setIngredientiFiltrati(List<IngredienteBean> ingredientiFiltrati) {
        this.ingredientiFiltrati = ingredientiFiltrati != null ? ingredientiFiltrati : new ArrayList<>();
    }

    public List<IngredienteBean> getIngredientiSottoSoglia() {
        return ingredientiSottoSoglia;
    }

    public void setIngredientiSottoSoglia(List<IngredienteBean> ingredientiSottoSoglia) {
        this.ingredientiSottoSoglia = ingredientiSottoSoglia != null ? ingredientiSottoSoglia : new ArrayList<>();
    }

    public int getNumeroSottoSoglia() {
        return numeroSottoSoglia;
    }

    public void setNumeroSottoSoglia(int numeroSottoSoglia) {
        this.numeroSottoSoglia = numeroSottoSoglia;
    }
}
