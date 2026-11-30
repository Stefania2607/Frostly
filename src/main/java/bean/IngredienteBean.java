package bean;

/**
 * JavaBean puro per il trasporto dei dati di un Ingrediente tra Boundary e Control.
 */
public class IngredienteBean {

    private String nome;
    private double quantitaDisponibile;
    private double sogliaMinima;
    private String unitaMisura;
    private boolean sottoSoglia;
    private String categoria;

    public IngredienteBean() {
    }

    public IngredienteBean(String nome, double quantitaDisponibile, double sogliaMinima,
                           String unitaMisura, boolean sottoSoglia) {
        this(nome, quantitaDisponibile, sogliaMinima, unitaMisura, sottoSoglia, "");
    }

    public IngredienteBean(String nome, double quantitaDisponibile, double sogliaMinima,
                           String unitaMisura, boolean sottoSoglia, String categoria) {
        this.nome = nome;
        this.quantitaDisponibile = quantitaDisponibile;
        this.sogliaMinima = sogliaMinima;
        this.unitaMisura = unitaMisura;
        this.sottoSoglia = sottoSoglia;
        this.categoria = categoria;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public boolean appartieneACategoria(String macroCategoria) {
        return util.CategoriaMagazzinoHelper.appartieneACategoria(this.nome, getCategoria(), this.unitaMisura, macroCategoria);
    }

    public String getNome() {
        return nome;
    }

    public double getQuantitaDisponibile() {
        return quantitaDisponibile;
    }

    public double getSogliaMinima() {
        return sogliaMinima;
    }

    public String getUnitaMisura() {
        return unitaMisura;
    }

    public boolean isSottoSoglia() {
        return sottoSoglia;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public void setQuantitaDisponibile(double quantitaDisponibile) {
        this.quantitaDisponibile = quantitaDisponibile;
    }

    public void setQuantitaDaTesto(String testo, boolean opzionale, String messaggioVuoto)
            throws frostly.exception.DatiNonValidiException {
        if (testo == null || testo.trim().isEmpty()) {
            if (opzionale) {
                this.quantitaDisponibile = 0.0;
                return;
            }
            throw new frostly.exception.DatiNonValidiException(messaggioVuoto);
        }
        try {
            this.quantitaDisponibile = Double.parseDouble(testo.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            throw new frostly.exception.DatiNonValidiException("Inserisci un valore numerico valido (es. 10.0).");
        }
    }

    public void setSogliaMinima(double sogliaMinima) {
        this.sogliaMinima = sogliaMinima;
    }

    public void setSogliaMinimaDaTesto(String testo) throws frostly.exception.DatiNonValidiException {
        if (testo == null || testo.trim().isEmpty()) {
            this.sogliaMinima = 0.0;
            return;
        }
        try {
            this.sogliaMinima = Double.parseDouble(testo.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            throw new frostly.exception.DatiNonValidiException("Inserisci una soglia minima valida (es. 5 o 1.0).");
        }
    }

    public void setUnitaMisura(String unitaMisura) {
        this.unitaMisura = unitaMisura;
    }

    public void setSottoSoglia(boolean sottoSoglia) {
        this.sottoSoglia = sottoSoglia;
    }
}
