package dao;

import frostly.exception.FrostlyException;
import java.util.List;
import java.util.Set;
import model.Cliente;
import model.ConfigurazioneOreDipendente;
import model.Dipendente;
import model.DisponibilitaDipendente;
import model.MaestroGelataio;
import model.MansioneDipendente;

/**
 * Interfaccia DAO dedicata esclusivamente alla persistenza degli Utenti (Maestro, Dipendenti, Clienti).
 */
public interface UtenteDAO {

    MaestroGelataio getMaestroGelataio();

    List<Dipendente> caricaTuttiDipendenti();

    Dipendente trovaDipendentePerEmail(String email);

    List<Cliente> caricaTuttiClienti();

    Cliente trovaClientePerEmail(String email);

    void eliminaDipendente(String email) throws FrostlyException;

    void registraNuovoUtente(String nome, String cognome, String email, String password, String ruolo)
            throws FrostlyException;

    /**
     * Registra un nuovo dipendente e salva la sua configurazione iniziale in un'unica operazione atomica.
     */
    void registraDipendenteConConfigurazione(String nome,
                                             String cognome,
                                             String email,
                                             String password,
                                             ConfigurazioneOreDipendente configurazioneOre,
                                             DisponibilitaDipendente disponibilita,
                                             Set<MansioneDipendente> mansioni,
                                             Boolean attivo,
                                             Integer maxTurniSettimanali) throws FrostlyException;

    void aggiornaConfigurazioneDipendente(String email,
                                          ConfigurazioneOreDipendente configurazioneOre,
                                          DisponibilitaDipendente disponibilita) throws FrostlyException;

    default void aggiornaConfigurazioneDipendente(String email,
                                                  ConfigurazioneOreDipendente configurazioneOre,
                                                  DisponibilitaDipendente disponibilita,
                                                  Set<MansioneDipendente> mansioni,
                                                  Boolean attivo) throws FrostlyException {
        aggiornaConfigurazioneDipendente(email, configurazioneOre, disponibilita);
    }

    default void aggiornaConfigurazioneDipendente(String email,
                                                  ConfigurazioneOreDipendente configurazioneOre,
                                                  DisponibilitaDipendente disponibilita,
                                                  Set<MansioneDipendente> mansioni,
                                                  Boolean attivo,
                                                  Integer maxTurniSettimanali) throws FrostlyException {
        aggiornaConfigurazioneDipendente(email, configurazioneOre, disponibilita, mansioni, attivo);
    }
}
