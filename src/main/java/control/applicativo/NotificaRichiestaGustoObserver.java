package control.applicativo;

import dao.NotificaDAO;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import model.Ingrediente;
import model.Notifica;
import model.Observer;
import model.RichiestaGustoPersonalizzato;
import model.StatoRichiesta;

/**
 * Partecipante ConcreteObserver del Design Pattern GoF Observer (Lezioni 33-34).
 * Mantiene un riferimento al ConcreteSubject (RichiestaGustoPersonalizzato):
 * alla chiamata di update() interroga lo stato del subject (modello pull)
 * e genera le notifiche attive verso Cliente e/o Maestro Gelataio tramite NotificaDAO.
 */
public class NotificaRichiestaGustoObserver implements Observer {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final RichiestaGustoPersonalizzato subject;
    private final NotificaDAO notificaDAO;
    private final String emailMaestro;
    private final boolean controllaSottoSoglia;

    public NotificaRichiestaGustoObserver(RichiestaGustoPersonalizzato subject,
                                          NotificaDAO notificaDAO,
                                          String emailMaestro,
                                          boolean controllaSottoSoglia) {
        this.subject = subject;
        this.notificaDAO = notificaDAO;
        this.emailMaestro = emailMaestro;
        this.controllaSottoSoglia = controllaSottoSoglia;
    }

    @Override
    public void update() {
        if (subject == null || notificaDAO == null) {
            return;
        }
        StatoRichiesta stato = subject.getStato();
        String ora = "Oggi " + LocalTime.now().format(TIME_FMT);

        if (stato == StatoRichiesta.IN_ATTESA) {
            notificaDAO.inviaNotifica(new Notifica(
                    emailMaestro,
                    "Nuova Richiesta Gusto Personalizzato",
                    subject.getCliente().getNome() + " " + subject.getCliente().getCognome()
                            + " ha richiesto '" + subject.getNomeGustoProposto() + "' ("
                            + subject.getQuantitaRichiestaKg() + " kg) con "
                            + subject.getIngredientePrincipale().getNome()
                            + " per " + subject.getDataRitiroDesiderata() + ".",
                    ora));
        } else if (stato == StatoRichiesta.APPROVATA) {
            notificaDAO.inviaNotifica(new Notifica(
                    subject.getCliente().getEmail(),
                    "Gusto Personalizzato Approvato!",
                    "Il Maestro Gelataio ha approvato il tuo gusto '" + subject.getNomeGustoProposto()
                            + "' per " + subject.getDataRitiroDesiderata()
                            + ". Messaggio: " + subject.getRispostaMaestro(),
                    ora));
            Ingrediente ing = subject.getIngredientePrincipale();
            if (controllaSottoSoglia && ing != null && ing.isSottoSoglia()) {
                notificaDAO.inviaNotifica(new Notifica(
                        emailMaestro,
                        "Allerta Magazzino Sotto Soglia",
                        "L'ingrediente '" + ing.getNome() + "' e' sceso a " + ing.getQuantitaDisponibile()
                                + " " + ing.getUnitaMisura() + " (soglia: " + ing.getSogliaMinima() + ").",
                        ora));
            }
        } else if (stato == StatoRichiesta.RIFIUTATA) {
            notificaDAO.inviaNotifica(new Notifica(
                    subject.getCliente().getEmail(),
                    "Richiesta Gusto Non Approvata",
                    "La richiesta per il gusto '" + subject.getNomeGustoProposto()
                            + "' e' stata rifiutata. Motivo: " + subject.getRispostaMaestro(),
                    ora));
        }
    }
}
