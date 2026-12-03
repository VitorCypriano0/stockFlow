package br.com.stockflow;

import java.io.IOException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class StockFlowBootstrapApp extends Application {

    private static final String VIEW_BOOTSTRAP = "/br/com/stockflow/views/bootstrap-view.fxml";

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(StockFlowBootstrapApp.class.getResource(VIEW_BOOTSTRAP));
        stage.setTitle("StockFlow — Configuração inicial");
        stage.setMinWidth(480);
        stage.setMinHeight(620);
        stage.setScene(new Scene(loader.load(), 600, 760));
        stage.show();
    }
}
