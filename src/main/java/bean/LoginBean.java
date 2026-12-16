package bean;

import frostly.exception.DatiNonValidiException;
import java.util.regex.Pattern;

/**
 * Bean per il Login (Sign In) e la Registrazione (Sign Up):
 * blocca input malformati direttamente nei setter prima di arrivare al Control e al Model.
 */
public class LoginBean {

    private static final Pattern LOCAL_PART_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+$");
    private static final Pattern DOMAIN_LABEL_PATTERN = Pattern.compile("^[A-Za-z0-9-]+$");
    private static final Pattern TLD_PATTERN = Pattern.compile("^[A-Za-z]{2,}$");

    private String nome;
    private String cognome;
    private String email;
    private String password;
    private String confermaPassword;
    private String ruoloScelto;
    private String ruoloAutenticato;
    private String nomeCompleto;

    public LoginBean() {
    }

    public LoginBean(String email, String password) throws DatiNonValidiException {
        setEmail(email);
        setPassword(password);
    }

    public String getNome() {
        return nome;
    }

    public final void setNome(String nome) throws DatiNonValidiException {
        if (nome == null || nome.trim().length() < 2) {
            throw new DatiNonValidiException("Nome non valido: inserire almeno 2 caratteri.");
        }
        this.nome = nome.trim();
    }

    public String getCognome() {
        return cognome;
    }

    public final void setCognome(String cognome) throws DatiNonValidiException {
        if (cognome == null || cognome.trim().length() < 2) {
            throw new DatiNonValidiException("Cognome non valido: inserire almeno 2 caratteri.");
        }
        this.cognome = cognome.trim();
    }

    public String getEmail() {
        return email;
    }

    public final void setEmail(String email) throws DatiNonValidiException {
        String pulita = email != null ? email.trim() : "";
        if (!isEmailValida(pulita)) {
            throw new DatiNonValidiException(
                    "Email non valida: inserire un indirizzo reale (es. nome@dominio.it).");
        }
        this.email = pulita;
    }

    public static boolean isEmailValida(String email) {
        if (email == null || email.isEmpty() || email.length() > 254) {
            return false;
        }
        int atIdx = email.indexOf('@');
        if (atIdx <= 0 || atIdx != email.lastIndexOf('@') || atIdx == email.length() - 1) {
            return false;
        }
        String local = email.substring(0, atIdx);
        String domain = email.substring(atIdx + 1);
        if (local.startsWith(".") || local.endsWith(".") || local.contains("..")
                || !LOCAL_PART_PATTERN.matcher(local).matches()) {
            return false;
        }
        if (domain.startsWith(".") || domain.endsWith(".") || domain.contains("..")) {
            return false;
        }
        String[] labels = domain.split("\\.");
        if (labels.length < 2) {
            return false;
        }
        for (String label : labels) {
            if (label.isEmpty() || label.startsWith("-") || label.endsWith("-")
                    || !DOMAIN_LABEL_PATTERN.matcher(label).matches()) {
                return false;
            }
        }
        return TLD_PATTERN.matcher(labels[labels.length - 1]).matches();
    }

    public String getPassword() {
        return password;
    }

    public final void setPassword(String password) throws DatiNonValidiException {
        if (password == null || password.trim().length() < 4) {
            throw new DatiNonValidiException("Password non valida: inserire almeno 4 caratteri.");
        }
        this.password = password;
    }

    /**
     * Imposta e valida password + conferma password in fase di registrazione:
     * richiede almeno 4 lettere, almeno 1 numero e piena corrispondenza tra i due campi.
     */
    public final void setPasswordRegistrazione(String password, String confermaPassword) throws DatiNonValidiException {
        validaPasswordRegistrazione(password);
        if (confermaPassword == null || !password.equals(confermaPassword)) {
            throw new DatiNonValidiException("Le due password non coincidono: reinserisci la stessa password.");
        }
        this.password = password;
        this.confermaPassword = confermaPassword;
    }

    public static void validaPasswordRegistrazione(String password) throws DatiNonValidiException {
        if (password == null || password.isBlank()) {
            throw new DatiNonValidiException("Password non valida: inserire almeno 4 lettere e 1 numero.");
        }
        int lettere = 0;
        int numeri = 0;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isLetter(c)) {
                lettere++;
            } else if (Character.isDigit(c)) {
                numeri++;
            }
        }
        if (lettere < 4 || numeri < 1) {
            throw new DatiNonValidiException(
                    "Password troppo debole: deve contenere almeno 4 lettere e 1 numero.");
        }
    }

    public String getConfermaPassword() {
        return confermaPassword;
    }

    public String getRuoloScelto() {
        return ruoloScelto;
    }

    public final void setRuoloScelto(String ruoloScelto) throws DatiNonValidiException {
        if (ruoloScelto == null || ruoloScelto.trim().isEmpty()) {
            throw new DatiNonValidiException("Selezionare un ruolo valido (CLIENTE o DIPENDENTE).");
        }
        this.ruoloScelto = ruoloScelto.trim().toUpperCase();
    }

    public String getRuoloAutenticato() {
        return ruoloAutenticato;
    }

    public void setRuoloAutenticato(String ruoloAutenticato) {
        this.ruoloAutenticato = ruoloAutenticato;
    }

    public String getNomeCompleto() {
        return nomeCompleto;
    }

    public void setNomeCompleto(String nomeCompleto) {
        this.nomeCompleto = nomeCompleto;
    }
}
