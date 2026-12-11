package controller;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.io.IOException;

public final class Navegacion {

    private static final String VISTA_AUTH = "/view/auth-stage.fxml";
    private static final String VISTA_MAIN = "/view/main-stage.fxml";

    private Navegacion() {
    }

    public static void irAlMain(Stage stage) {
        cambiarEscena(stage, VISTA_MAIN, 1230, 620, 960, 540, "Sistema Mecánico - Panel Principal", true);
    }

    public static void irAlAuth(Stage stage) {
        cambiarEscena(stage, VISTA_AUTH, 980, 620, 980, 620, "Sistema Mecánico - Autenticación", false);
    }

    private static void cambiarEscena(Stage stage, String ruta, double ancho, double alto,
                                      double minAncho, double minAlto, String titulo, boolean redimensionable) {
        try {
            Parent root = FXMLLoader.load(Navegacion.class.getResource(ruta));
            stage.setResizable(redimensionable);
            stage.setScene(new Scene(root, ancho, alto));
            stage.setMinWidth(minAncho);
            stage.setMinHeight(minAlto);
            stage.setTitle(titulo);
            stage.sizeToScene();
            stage.centerOnScreen();
        } catch (IOException e) {
            mostrarError(ruta);
            e.printStackTrace();
        }
    }

    private static void mostrarError(String ruta) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle("Error");
        alerta.setHeaderText("No se pudo cambiar de vista");
        alerta.setContentText("No se pudo cargar " + ruta);
        alerta.showAndWait();
    }
}
