package org.example;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.TimeZone;

public class MainStageMain extends Application {

    static {
        //Misma zona horaria que usa la aplicación para las conexiones a la DB
        TimeZone.setDefault(TimeZone.getTimeZone("America/Santiago"));
    }

    @Override
    public void start(Stage primaryStage) throws IOException {
        URL fxmlLocation = getClass().getResource("/view/main-stage.fxml");
        if (fxmlLocation == null) {
            throw new RuntimeException("No se encontró /view/main-stage.fxml en resources");
        }

        Parent root = FXMLLoader.load(fxmlLocation);
        Scene scene = new Scene(root);

        primaryStage.setTitle("Sistema Mecánico - Panel Principal");
        primaryStage.setScene(scene);
        primaryStage.setResizable(true);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
