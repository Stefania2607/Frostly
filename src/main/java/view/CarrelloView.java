package view;

import bean.CarrelloBean;
import bean.VaschettaItemBean;
import control.grafico.GestoreCarrello;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Gestisce la visualizzazione grafica del carrello e della finestra di checkout.
 */
public final class CarrelloView {

    private CarrelloView() {
    }

    private static final String SVG_SHOPPING_BAG =
            "M6 2L3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4z M3 6h18 M16 10a4 4 0 0 1-8 0";
    private static final String SVG_CHEVRON_RIGHT = "M9 6l6 6-6 6";

    public static void aggiornaBottoneCarrello(Button btnCarrello, CarrelloBean carrello) {
        if (btnCarrello == null || carrello == null) return;
        int n = GestoreCarrello.getNumeroArticoli(carrello);
        double tot = GestoreCarrello.calcolaTotale(carrello);

        btnCarrello.setMinWidth(Region.USE_PREF_SIZE);
        btnCarrello.setText(null);
        btnCarrello.setStyle("");

        if (n > 0) {
            if (!btnCarrello.getStyleClass().contains("has-items")) {
                btnCarrello.getStyleClass().add("has-items");
            }
        } else {
            btnCarrello.getStyleClass().remove("has-items");
        }

        // Icona shopping bag monocromatica + badge circolare numero articoli
        SVGPath bagIcon = new SVGPath();
        bagIcon.setContent(SVG_SHOPPING_BAG);
        bagIcon.setScaleX(0.84);
        bagIcon.setScaleY(0.84);
        bagIcon.setStyle("-fx-fill: transparent; -fx-stroke: #6d427b; -fx-stroke-width: 1.8; "
                + "-fx-stroke-line-cap: round; -fx-stroke-line-join: round;");

        Label badge = new Label(String.valueOf(n));
        badge.getStyleClass().add("cliente-cart-badge");
        if (n > 0) {
            badge.getStyleClass().add("has-items");
        }
        badge.setTranslateX(9);
        badge.setTranslateY(-9);

        StackPane iconWrapper = new StackPane(bagIcon, badge);
        iconWrapper.setAlignment(Pos.CENTER);
        iconWrapper.setMinSize(30, 30);
        iconWrapper.setPrefSize(30, 30);
        iconWrapper.setPadding(new javafx.geometry.Insets(4, 4, 0, 0));

        // Etichetta "Carrello" + totale in formato italiano "0,00 €"
        Label lblTitolo = new Label("Carrello");
        lblTitolo.getStyleClass().add("cliente-cart-label");
        lblTitolo.setMinWidth(Region.USE_PREF_SIZE);

        Label lblTotale = new Label(String.format(Locale.ITALY, "%.2f €", tot));
        lblTotale.getStyleClass().add("cliente-cart-total");
        lblTotale.setMinWidth(Region.USE_PREF_SIZE);

        VBox testoBox = new VBox(0, lblTitolo, lblTotale);
        testoBox.setAlignment(Pos.CENTER_LEFT);

        // Chevron discreto di apertura
        SVGPath chevron = new SVGPath();
        chevron.setContent(SVG_CHEVRON_RIGHT);
        chevron.setScaleX(0.68);
        chevron.setScaleY(0.68);
        chevron.setStyle("-fx-fill: transparent; -fx-stroke: #8b5ca0; -fx-stroke-width: 2.0; "
                + "-fx-stroke-line-cap: round; -fx-stroke-line-join: round;");

        HBox contenuto = new HBox(10, iconWrapper, testoBox, chevron);
        contenuto.setAlignment(Pos.CENTER_LEFT);
        btnCarrello.setGraphic(contenuto);
    }

    public static void renderListaArticoliCarrello(VBox boxVaschetteOrdine,
                                                   List<VaschettaItemBean> articoli,
                                                   IntConsumer onRimuoviIndice) {
        renderListaArticoliCarrello(boxVaschetteOrdine, articoli, null, null, onRimuoviIndice);
    }

    public static void renderListaArticoliCarrello(VBox boxVaschetteOrdine,
                                                   List<VaschettaItemBean> articoli,
                                                   IntConsumer onIncrementaIndice,
                                                   IntConsumer onDecrementaIndice,
                                                   IntConsumer onRimuoviIndice) {
        if (boxVaschetteOrdine == null) return;
        boxVaschetteOrdine.getChildren().clear();

        if (articoli == null || articoli.isEmpty()) {
            VBox emptyBox = new VBox(3);
            emptyBox.setAlignment(Pos.CENTER);
            emptyBox.setStyle("-fx-padding: 14; -fx-background-color: rgba(28,26,30,0.85); -fx-background-radius: 8; -fx-border-color: rgba(186,164,135,0.25); -fx-border-radius: 8;");
            Label vuoto = new Label("Il tuo carrello è vuoto.");
            vuoto.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px; -fx-text-fill: #baa487;");
            Label hint = new Label("Seleziona i prodotti dal menu per aggiungerli al carrello.");
            hint.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #ded7cd;");
            emptyBox.getChildren().addAll(vuoto, hint);
            boxVaschetteOrdine.getChildren().add(emptyBox);
        } else {
            for (int i = 0; i < articoli.size(); i++) {
                final int idx = i;
                VaschettaItemBean vib = articoli.get(i);

                VBox card = new VBox(4);
                card.getStyleClass().add("carrello-item");
                card.setStyle("-fx-padding: 8 12; -fx-background-color: rgba(26,24,28,0.92); -fx-border-color: rgba(186,164,135,0.25); -fx-border-radius: 8; -fx-background-radius: 8;");

                HBox header = new HBox(8);
                header.setAlignment(Pos.CENTER_LEFT);

                String dLower = vib.ottieniDescrizione().toLowerCase();
                String icon = "🍨";
                if (dLower.contains("panna") && vib.ottieniGusti().isEmpty()) icon = "☁️";
                else if (dLower.contains("crepe") || dLower.contains("pancake")) icon = "🥞";
                else if (dLower.contains("coca") || dLower.contains("fanta") || dLower.contains("bibita")) icon = "🥤";
                else if (dLower.contains("acqua")) icon = "💧";
                else if (dLower.contains("crostata")) icon = "🥧";
                else if (dLower.contains("cantucci") || dLower.contains("baci")) icon = "🍪";
                else if (dLower.contains("caffe") || dLower.contains("caffè") || dLower.contains("cappuccino") || dLower.contains("cioccolata")) icon = "☕";
                else if (dLower.contains("tisana")) icon = "🍵";

                Label lblIcon = new Label(icon);
                lblIcon.setStyle("-fx-font-size: 16px;");
                lblIcon.setMinWidth(Region.USE_PREF_SIZE);

                String titolo;
                if (vib.ottieniPesoKg() > 0 && !vib.ottieniGusti().isEmpty()) {
                    titolo = "Vaschetta #" + (idx + 1) + " • " + ((int) (vib.ottieniPesoKg() * 1000)) + "g";
                } else if (dLower.contains("panna") && vib.ottieniPesoKg() > 0) {
                    titolo = "Panna d'Asporto • " + ((int) (vib.ottieniPesoKg() * 1000)) + "g";
                } else {
                    titolo = vib.ottieniDescrizione();
                }
                Label lblTitolo = new Label(titolo);
                lblTitolo.setWrapText(true);
                lblTitolo.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #f5ebe0;");
                HBox.setHgrow(lblTitolo, Priority.ALWAYS);

                HBox boxQta = new HBox(4);
                boxQta.setAlignment(Pos.CENTER);
                boxQta.setStyle("-fx-background-color: rgba(35,32,38,0.85); -fx-border-color: rgba(186,164,135,0.30); -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 2 6;");

                Button btnMeno = new Button("−");
                btnMeno.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px; -fx-padding: 1 7; -fx-background-color: rgba(45,42,48,0.85); -fx-text-fill: #baa487; -fx-background-radius: 6; -fx-cursor: hand; -fx-border-color: rgba(186,164,135,0.25); -fx-border-radius: 6;");
                btnMeno.setMinWidth(Region.USE_PREF_SIZE);
                if (onDecrementaIndice != null) {
                    btnMeno.setOnAction(ev -> onDecrementaIndice.accept(idx));
                }

                Label lblQta = new Label(String.valueOf(vib.getQuantita()));
                lblQta.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #f5ebe0; -fx-min-width: 22px; -fx-alignment: center;");

                Button btnPiu = new Button("+");
                btnPiu.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px; -fx-padding: 1 7; -fx-background-color: #baa487; -fx-text-fill: #141312; -fx-background-radius: 6; -fx-cursor: hand;");
                btnPiu.setMinWidth(Region.USE_PREF_SIZE);
                if (onIncrementaIndice != null) {
                    btnPiu.setOnAction(ev -> onIncrementaIndice.accept(idx));
                }

                boxQta.getChildren().addAll(btnMeno, lblQta, btnPiu);

                String testoPrezzo;
                if (vib.getQuantita() > 1) {
                    testoPrezzo = String.format(Locale.US, "EUR %.2f\n(%.2f cad.)", vib.ottieniPrezzo(), vib.getPrezzoUnitario());
                } else {
                    testoPrezzo = String.format(Locale.US, "EUR %.2f", vib.ottieniPrezzo());
                }
                Label lblP = new Label(testoPrezzo);
                lblP.setStyle("-fx-font-family: 'Georgia'; -fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #baa487; -fx-text-alignment: right;");
                lblP.setMinWidth(Region.USE_PREF_SIZE);

                Button btnCanc = new Button("✕");
                btnCanc.setStyle("-fx-font-size: 12.5px; -fx-padding: 4 8; -fx-background-color: rgba(70,20,25,0.85); -fx-text-fill: #fca5a5; -fx-font-weight: bold; -fx-background-radius: 6; -fx-cursor: hand; -fx-border-color: #ef4444; -fx-border-radius: 6;");
                btnCanc.setMinWidth(Region.USE_PREF_SIZE);
                btnCanc.setOnAction(ev -> onRimuoviIndice.accept(idx));

                header.getChildren().addAll(lblIcon, lblTitolo, boxQta, lblP, btnCanc);

                Label lblDet = new Label(vib.ottieniDescrizione());
                lblDet.setWrapText(true);
                lblDet.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #ded7cd;");

                card.getChildren().addAll(header, lblDet);
                boxVaschetteOrdine.getChildren().add(card);
            }
        }
    }

    @FunctionalInterface
    public interface TriConsumer<A, B, C> {
        void accept(A a, B b, C c);
    }

    public static void apriPopupCarrello(Window owner,
                                         CarrelloBean carrello,
                                         IntConsumer onRimuoviArticolo,
                                         Runnable onSvuotaCarrello,
                                         TriConsumer<String, String, String> onConfermaOrdine) {
        apriPopupCarrello(
                owner,
                carrello,
                idx -> GestoreCarrello.incrementaArticolo(carrello, idx),
                idx -> GestoreCarrello.decrementaArticolo(carrello, idx),
                onRimuoviArticolo,
                onSvuotaCarrello,
                onConfermaOrdine
        );
    }

    public static void apriPopupCarrello(Window owner,
                                         CarrelloBean carrello,
                                         IntConsumer onIncrementaArticolo,
                                         IntConsumer onDecrementaArticolo,
                                         IntConsumer onRimuoviArticolo,
                                         Runnable onSvuotaCarrello,
                                         TriConsumer<String, String, String> onConfermaOrdine) {
        Stage popup = new Stage();
        popup.initModality(Modality.APPLICATION_MODAL);
        popup.setTitle("Frostly — Il Tuo Carrello & Checkout");
        if (owner != null) {
            popup.initOwner(owner);
        }

        VBox root = new VBox(12);
        root.setStyle("-fx-padding: 22 26; -fx-background-color: rgba(18, 17, 20, 0.97); -fx-border-color: rgba(186,164,135,0.40); -fx-border-width: 1.2;");
        root.setPrefWidth(680);
        root.setPrefHeight(560);

        HBox top = new HBox(10);
        top.setAlignment(Pos.CENTER_LEFT);
        Label lblTitolo = new Label("🛒 IL TUO CARRELLO FROSTLY");
        lblTitolo.setStyle("-fx-font-family: 'Georgia'; -fx-font-weight: bold; -fx-font-size: 20px; -fx-text-fill: #f5ebe0;");
        Region spTop = new Region();
        HBox.setHgrow(spTop, Priority.ALWAYS);
        Button btnSvuota = new Button("🗑️ Svuota Carrello");
        btnSvuota.setStyle("-fx-background-color: rgba(70,20,25,0.85); -fx-text-fill: #fca5a5; -fx-font-weight: bold; -fx-font-size: 12.5px; -fx-background-radius: 10; -fx-padding: 5 12; -fx-cursor: hand; -fx-border-color: #ef4444; -fx-border-radius: 10;");
        top.getChildren().addAll(lblTitolo, spTop, btnSvuota);

        VBox boxLista = new VBox(8);
        ScrollPane scroll = new ScrollPane(boxLista);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: rgba(186,164,135,0.25); -fx-border-radius: 10;");

        Label lblTotale = new Label();
        lblTotale.setStyle("-fx-font-family: 'Georgia'; -fx-font-weight: bold; -fx-font-size: 18px; -fx-text-fill: #baa487;");

        Runnable refreshInterno = new Runnable() {
            @Override
            public void run() {
                renderListaArticoliCarrello(
                        boxLista,
                        carrello.getArticoli(),
                        idx -> {
                            if (onIncrementaArticolo != null) {
                                onIncrementaArticolo.accept(idx);
                            } else {
                                GestoreCarrello.incrementaArticolo(carrello, idx);
                            }
                            this.run();
                        },
                        idx -> {
                            if (onDecrementaArticolo != null) {
                                onDecrementaArticolo.accept(idx);
                            } else {
                                GestoreCarrello.decrementaArticolo(carrello, idx);
                            }
                            this.run();
                        },
                        idx -> {
                            onRimuoviArticolo.accept(idx);
                            this.run();
                        }
                );
                lblTotale.setText(String.format(Locale.US, "Totale Ordine: EUR %.2f", GestoreCarrello.calcolaTotale(carrello)));
            }
        };
        refreshInterno.run();

        btnSvuota.setOnAction(e -> {
            onSvuotaCarrello.run();
            refreshInterno.run();
        });

        HBox footer = new HBox(14);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setStyle("-fx-padding: 8 0 0 0;");

        Button btnContinua = new Button("⬅ Continua ad Acquistare");
        btnContinua.setStyle("-fx-background-color: rgba(38,35,40,0.85); -fx-text-fill: #ded7cd; -fx-font-weight: bold; -fx-font-size: 13.5px; -fx-background-radius: 12; -fx-padding: 10 18; -fx-cursor: hand; -fx-border-color: rgba(186,164,135,0.3);");
        btnContinua.setOnAction(e -> popup.close());

        Region spF = new Region();
        HBox.setHgrow(spF, Priority.ALWAYS);

        final boolean[] procediSuccessivo = {false};
        Button btnSuccessivo = new Button("Successivo ➔");
        btnSuccessivo.setStyle("-fx-background-color: linear-gradient(to bottom, #baa487, #8c7355); -fx-text-fill: #141216; -fx-font-weight: bold; -fx-font-size: 13.5px; -fx-background-radius: 12; -fx-padding: 10 24; -fx-cursor: hand;");
        btnSuccessivo.setOnAction(e -> {
            if (GestoreCarrello.isVuoto(carrello)) {
                return;
            }
            procediSuccessivo[0] = true;
            popup.close();
        });

        footer.getChildren().addAll(btnContinua, spF, lblTotale, btnSuccessivo);

        root.getChildren().addAll(top, scroll, footer);
        Scene scene = new Scene(root);
        scene.setFill(javafx.scene.paint.Color.web("#121114"));
        popup.setScene(scene);
        TemaProvenzaHelper.applicaSeGui2(popup.getScene());
        popup.sizeToScene();
        popup.showAndWait();

        if (procediSuccessivo[0] && onConfermaOrdine != null) {
            javafx.application.Platform.runLater(() -> onConfermaOrdine.accept("SUCCESSIVO", "", ""));
        }
    }
}
