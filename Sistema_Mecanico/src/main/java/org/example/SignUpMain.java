package org.example;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.TimeZone;

public class SignUpMain extends Application {

    static {
        //Zona horaria independiente, soluciona dependencia de la zona horaria que causa errores de conexion en la DB
        TimeZone.setDefault(TimeZone.getTimeZone("America/Santiago"));
    }

    @Override
    public void start(Stage primaryStage) throws IOException {
        URL fxmlLocation = getClass().getResource("/view/ui-signup.fxml");
        if (fxmlLocation == null) {
            throw new RuntimeException("No se encontró /view/ui-signup.fxml en resources");
        }

        Parent root = FXMLLoader.load(fxmlLocation);
        Scene scene = new Scene(root);

        primaryStage.setTitle("Sistema Mecánico - Registro de Empresa");
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
