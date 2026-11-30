package bean;

/**
 * Bean (POJO) che incapsula l'esito della verifica di disponibilita' di un prodotto
 * rispetto al magazzino e alle quantita' gia' presenti nel carrello.
 */
public class EsitoDisponibilitaBean {

    private String nomeProdotto;
    private boolean disponibile;
    private boolean esaurito;
    private int maxOrdinabile;
    private int giaNelCarrello;
    private String messaggio;

    public EsitoDisponibilitaBean() {
        // Costruttore vuoto POJO
    }

    public String getNomeProdotto() {
        return nomeProdotto;
    }

    public void setNomeProdotto(String nomeProdotto) {
        this.nomeProdotto = nomeProdotto;
    }

    public boolean isDisponibile() {
        return disponibile;
    }

    public void setDisponibile(boolean disponibile) {
        this.disponibile = disponibile;
    }

    public boolean isEsaurito() {
        return esaurito;
    }

    public void setEsaurito(boolean esaurito) {
        this.esaurito = esaurito;
    }

    public int getMaxOrdinabile() {
        return maxOrdinabile;
    }

    public void setMaxOrdinabile(int maxOrdinabile) {
        this.maxOrdinabile = maxOrdinabile;
    }

    public int getGiaNelCarrello() {
        return giaNelCarrello;
    }

    public void setGiaNelCarrello(int giaNelCarrello) {
        this.giaNelCarrello = giaNelCarrello;
    }

    public String getMessaggio() {
        return messaggio;
    }

    public void setMessaggio(String messaggio) {
        this.messaggio = messaggio;
    }
}
