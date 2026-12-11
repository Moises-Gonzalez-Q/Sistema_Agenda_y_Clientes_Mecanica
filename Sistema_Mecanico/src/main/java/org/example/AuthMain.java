package org.example;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class AuthMain extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        // Ajusta la ruta según la ubicación exacta dentro de src/main/resources
        String rutaFxml  = "/view/auth-stage.fxml";
        URL fxmlUrl = getClass().getResource(rutaFxml);

        if (fxmlUrl == null) {
            throw new IllegalStateException("No se encontró el archivo FXML en: " + rutaFxml);
        }

        Parent root = FXMLLoader.load(fxmlUrl);
        Scene scene = new Scene(root, 980, 620);

        stage.setTitle("Sistema Mecánico - Autenticación");
        stage.setScene(scene);

        // Respeta las dimensiones exactas que definiste en Scene Builder
        stage.setMinWidth(980);
        stage.setMinHeight(620);
        stage.setResizable(false); // Cámbialo a true si quieres permitir redimensionar hasta el mínimo

        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}