package controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;

public class MainStageController {

    private static final String VISTA_SUSCRIPCION = "/view/Suscripcion.fxml";

    @FXML
    private Button btnSuscripcion;

    @FXML
    private StackPane spContenido;

    @FXML
    private void initialize() {
        btnSuscripcion.setOnAction(event -> mostrarSuscripcion());
    }

    private void mostrarSuscripcion() {
        URL vistaUrl = getClass().getResource(VISTA_SUSCRIPCION);

        if (vistaUrl == null) {
            mostrarError("No se encontró la vista de Suscripción.");
            return;
        }

        try {
            Parent vista = FXMLLoader.load(vistaUrl);
            // setAll reemplaza el contenido actual: solo queda visible Suscripción.
            spContenido.getChildren().setAll(vista);
        } catch (IOException e) {
            mostrarError("No se pudo cargar la vista de Suscripción.");
            e.printStackTrace();
        }
    }

    private void mostrarError(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle("Error");
        alerta.setHeaderText("No se pudo abrir Suscripción");
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
