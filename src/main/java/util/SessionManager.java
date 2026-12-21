package util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class SessionManager {

    private static SessionManager instance;    //Contenitore che tiene in memoria l'unico oggetto SessionManager
    private ModalitaEsecuzione modalita;
    private String emailUtenteLoggato;
    private String ruoloUtenteLoggato;
    private String nomeUtenteLoggato;
    private boolean gui2Attiva = true;

    private SessionManager() {
        this.modalita = caricaModalitaDaConfigurazione();
    }

    private ModalitaEsecuzione caricaModalitaDaConfigurazione() {
        try (InputStream input = SessionManager.class.getResourceAsStream("/db.properties")) {
            if (input != null) {
                Properties prop = new Properties();
                prop.load(input);
                String mode = prop.getProperty("app.mode", "FULL").trim();
                if ("DEMO".equalsIgnoreCase(mode)) {
                    return ModalitaEsecuzione.DEMO;
                }
            }
        } catch (IOException ignored) {
            // Default FULL in caso di assenza proprietà
        }
        return ModalitaEsecuzione.FULL;
    }

    //CUORE SINGLETON
    //Posso chiamare la classe anche 100 volte, verrà comunque creato un solo oggetto.
    public static synchronized SessionManager getInstance() {   //synchronized in modo che sia thread-safe
        if (instance == null) {  //Controlla se l'oggetto non è mai stato creato
            instance = new SessionManager();   // Se non è mai stato creato, lo crea ora
        }
        return instance; // Altrimenti, se già esisteva, lo restituisce.
    }
    //Incapsulamento

    public ModalitaEsecuzione getModalita() {    //Getter, serve a leggere un valore
        return modalita;
    }

    public void setModalita(ModalitaEsecuzione modalita) {   //Setter, modifica un valore
        this.modalita = modalita;   //Prende la nuova modalità ricevuta come parametro e la salva nell'attributo dell'oggetto SessionManager
    }

    public void impostaSessione(String email, String ruolo, String nome) {
        this.emailUtenteLoggato = email;
        this.ruoloUtenteLoggato = ruolo;
        this.nomeUtenteLoggato = nome;
    }

    public void logout() {
        this.emailUtenteLoggato = null;
        this.ruoloUtenteLoggato = null;
        this.nomeUtenteLoggato = null;
        this.gui2Attiva = true;
    }

    public boolean isGui2Attiva() {
        return gui2Attiva;
    }

    public void setGui2Attiva(boolean gui2Attiva) {
        this.gui2Attiva = true;
    }

    public String getEmailUtenteLoggato() {
        return emailUtenteLoggato;
    }

    public String getRuoloUtenteLoggato() {
        return ruoloUtenteLoggato;
    }

    public String getNomeUtenteLoggato() {
        return nomeUtenteLoggato;
    }

    public boolean isUtenteLoggato() {
        return emailUtenteLoggato != null && !emailUtenteLoggato.trim().isEmpty();
    }
}
