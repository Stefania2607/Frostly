package control.grafico;

import bean.GustoBean;
import bean.LoginBean;
import control.applicativo.GestioneMenuControl;
import control.applicativo.LoginControl;
import frostly.exception.FrostlyException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import util.ModalitaEsecuzione;
import util.SessionManager;
import view.CatalogoProvenzaGui2View;
import view.RecensioniPubblicheView;
import view.VetrinaMenuView;

/**
 * Controller Grafico JavaFX collegato a 'login.fxml', 'registrazione.fxml', 'menu_pubblico.fxml' e 'recensioni_pubbliche.fxml'.
 * Gestisce Log In, Registrazione e consultazione libera del Menu e delle Recensioni senza autenticazione.
 */
public class LoginControlGrafico extends Application {

    private static final List<String> ORDINE_CATEGORIE = Arrays.asList(
            "Gelati", "Crepes", "Panna", "Cioccolate calde", "Bevande",
            "Caffetteria", "Biscotti", "Crostate", "Tisane");

    private static Stage finestraPrincipale;

    @FXML
    private ComboBox<ModalitaEsecuzione> comboModalita;
    @FXML
    private TextField campoEmail;
    @FXML
    private PasswordField campoPassword;
    @FXML
    private TextField campoPasswordVisibile;
    @FXML
    private Button btnMostraPassword;

    @FXML
    private TextField campoNomeReg;
    @FXML
    private TextField campoCognomeReg;
    @FXML
    private TextField campoEmailReg;
    @FXML
    private PasswordField campoPasswordReg;
    @FXML
    private TextField campoPasswordRegVisibile;
    @FXML
    private Button btnMostraPasswordReg;
    @FXML
    private PasswordField campoConfermaPasswordReg;
    @FXML
    private TextField campoConfermaPasswordRegVisibile;
    @FXML
    private Button btnMostraConfermaPasswordReg;

    @FXML
    private VBox boxCatalogoPubblico;
    @FXML
    private VBox boxContenutoRecensioniPubbliche;

    @FXML
    private Label etichettaMessaggio;

    @Override
    public void start(Stage stage) {
        finestraPrincipale = stage;
        finestraPrincipale.setTitle("Frostly — Maestri Gelatieri dal 1984");
        cambiaSchermata("/login.fxml");
        finestraPrincipale.show();
    }

    public static void cambiaSchermata(String fileFxml) {
        try {
            Parent root = FXMLLoader.load(LoginControlGrafico.class.getResource(fileFxml));
            finestraPrincipale.setScene(new Scene(root));
            finestraPrincipale.sizeToScene();
            finestraPrincipale.centerOnScreen();
        } catch (IOException e) {
            throw new IllegalStateException("Errore caricamento FXML: " + fileFxml, e);
        }
    }

    @FXML
    public void initialize() {
        if (comboModalita != null) {
            comboModalita.setItems(FXCollections.observableArrayList(ModalitaEsecuzione.values()));
            comboModalita.setValue(SessionManager.getInstance().getModalita());
        }
        if (campoPassword != null && campoPasswordVisibile != null) {
            campoPassword.textProperty().bindBidirectional(campoPasswordVisibile.textProperty());
        }
        if (campoPasswordReg != null && campoPasswordRegVisibile != null) {
            campoPasswordReg.textProperty().bindBidirectional(campoPasswordRegVisibile.textProperty());
        }
        if (campoConfermaPasswordReg != null && campoConfermaPasswordRegVisibile != null) {
            campoConfermaPasswordReg.textProperty().bindBidirectional(campoConfermaPasswordRegVisibile.textProperty());
        }
        if (boxCatalogoPubblico != null) {
            caricaMenuPubblico();
        }
        if (boxContenutoRecensioniPubbliche != null) {
            new RecensioniPubblicheView(boxContenutoRecensioniPubbliche, this::onClickTornaALogin).carica();
        }
    }

    @FXML
    public void onClickMostraNascondiPassword() {
        toggleVisibilitaPassword(campoPassword, campoPasswordVisibile, btnMostraPassword);
    }

    @FXML
    public void onClickMostraNascondiPasswordReg() {
        toggleVisibilitaPassword(campoPasswordReg, campoPasswordRegVisibile, btnMostraPasswordReg);
    }

    @FXML
    public void onClickMostraNascondiConfermaPasswordReg() {
        toggleVisibilitaPassword(campoConfermaPasswordReg, campoConfermaPasswordRegVisibile, btnMostraConfermaPasswordReg);
    }

    private void toggleVisibilitaPassword(PasswordField nascosta, TextField visibile, Button btnOcchio) {
        if (nascosta == null || visibile == null) return;
        boolean mostra = !visibile.isVisible();
        visibile.setVisible(mostra);
        visibile.setManaged(mostra);
        nascosta.setVisible(!mostra);
        nascosta.setManaged(!mostra);
        if (btnOcchio != null) {
            btnOcchio.setText(mostra ? "🙈" : "👁");
        }
        if (mostra) {
            visibile.requestFocus();
            visibile.positionCaret(visibile.getText().length());
        } else {
            nascosta.requestFocus();
            nascosta.positionCaret(nascosta.getText().length());
        }
    }

    private void caricaMenuPubblico() {
        List<GustoBean> tutti = new GestioneMenuControl().visualizzaMenuGusti();
        Set<String> presenti = new LinkedHashSet<>();
        for (String cat : ORDINE_CATEGORIE) {
            for (GustoBean g : tutti) {
                if (cat.equalsIgnoreCase(g.getCategoria())) {
                    presenti.add(cat);
                    break;
                }
            }
        }
        for (GustoBean g : tutti) {
            if (g.getCategoria() != null && !g.getCategoria().isBlank()) {
                presenti.add(g.getCategoria().trim());
            }
        }
        CatalogoProvenzaGui2View catalogoPubblico = new CatalogoProvenzaGui2View(
                boxCatalogoPubblico, null, null, null);
        catalogoPubblico.aggiornaDati(new ArrayList<>(presenti), tutti, Collections.emptyList());
    }

    @FXML
    public void onClickLogin() {
        try {
            if (comboModalita != null && comboModalita.getValue() != null) {
                SessionManager.getInstance().setModalita(comboModalita.getValue());
            }

            LoginBean bean = new LoginBean(campoEmail.getText(), campoPassword.getText());
            LoginControl appControl = new LoginControl();
            LoginBean autenticato = appControl.autenticaUtente(bean);

            if (LoginControl.RUOLO_MAESTRO.equals(autenticato.getRuoloAutenticato())) {
                cambiaSchermata("/maestro.fxml");
            } else if (LoginControl.RUOLO_DIPENDENTE.equals(autenticato.getRuoloAutenticato())) {
                cambiaSchermata("/dipendente.fxml");
            } else {
                cambiaSchermata("/cliente.fxml");
            }
        } catch (FrostlyException e) {
            VetrinaMenuView.mostraMessaggioEsito(etichettaMessaggio, e.getMessage(), true);
        }
    }

    @FXML
    public void onClickApriMenuPubblico() {
        if (comboModalita != null && comboModalita.getValue() != null) {
            SessionManager.getInstance().setModalita(comboModalita.getValue());
        }
        cambiaSchermata("/menu_pubblico.fxml");
    }

    @FXML
    public void onClickApriRecensioniPubbliche() {
        if (comboModalita != null && comboModalita.getValue() != null) {
            SessionManager.getInstance().setModalita(comboModalita.getValue());
        }
        cambiaSchermata("/recensioni_pubbliche.fxml");
    }

    @FXML
    public void onClickVaiARegistrazione() {
        if (comboModalita != null && comboModalita.getValue() != null) {
            SessionManager.getInstance().setModalita(comboModalita.getValue());
        }
        cambiaSchermata("/registrazione.fxml");
    }

    @FXML
    public void onClickTornaALogin() {
        cambiaSchermata("/login.fxml");
    }

    @FXML
    public void onClickConfermaRegistrazione() {
        try {
            LoginBean regBean = new LoginBean();
            regBean.setNome(campoNomeReg.getText());
            regBean.setCognome(campoCognomeReg.getText());
            regBean.setEmail(campoEmailReg.getText());
            regBean.setPasswordRegistrazione(campoPasswordReg.getText(), campoConfermaPasswordReg.getText());
            regBean.setRuoloScelto(LoginControl.RUOLO_CLIENTE);

            LoginControl appControl = new LoginControl();
            LoginBean creato = appControl.registraUtente(regBean);
            appControl.autenticaUtente(new LoginBean(regBean.getEmail(), regBean.getPassword()));

            cambiaSchermata("/cliente.fxml");

            if (finestraPrincipale != null) {
                VetrinaMenuView.mostraNotifica(finestraPrincipale,
                        "Benvenuto in Frostly, " + creato.getNome() + "!",
                        "Registrazione completata! Seleziona i prodotti dal menu per aggiungerli al tuo carrello.");
            }
        } catch (FrostlyException e) {
            VetrinaMenuView.mostraMessaggioEsito(etichettaMessaggio, e.getMessage(), true);
        }
    }
}
