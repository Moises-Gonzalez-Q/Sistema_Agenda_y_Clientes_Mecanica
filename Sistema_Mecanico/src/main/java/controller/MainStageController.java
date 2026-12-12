package controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import model.login.GestorSesion;
import model.login.SesionUsuario;

import java.io.IOException;
import java.net.URL;
import java.util.Optional;

public class  MainStageController {

    private static final String VISTA_GENERAL = "/view/vista_general-view.fxml";
    private static final String VISTA_CLIENTES = "/view/cliente-view.fxml";
    private static final String VISTA_VEHICULOS = "/view/vehiculo-view.fxml";
    private static final String VISTA_SERVICIOS = "/view/servicios-view.fxml";
    private static final String VISTA_PERSONAL_INTERNO = "/view/personal_interno-view.fxml";
    private static final String VISTA_AGENDA = "/view/agenda-view.fxml";
    private static final String VISTA_FINANZAS = "/view/finanzas-view.fxml";
    private static final String VISTA_HISTORIAL = "/view/historial_sucesos_view.fxml";
    private static final String VISTA_ADMIN = "/view/admin-view.fxml";
    private static final String VISTA_SUSCRIPCION = "/view/Suscripcion.fxml";

    @FXML
    private Button btnGeneral;

    @FXML
    private Button btnClientes;

    @FXML
    private Button btnVehiculos;

    @FXML
    private Button btnServicios;

    @FXML
    private Button btnPersonalInterno;

    @FXML
    private Button btnAgenda;

    @FXML
    private Button btnFinanzas;

    @FXML
    private Button btnHistorial;

    @FXML
    private Button btnAdmin;

    @FXML
    private Button btnSuscripcion;

    @FXML
    private Button btnCerrarSesion;

    @FXML
    private VBox vbMenuLateral;

    @FXML
    private StackPane spContenido;

    @FXML
    private void initialize() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();

        if (sesion == null) {
            Platform.runLater(() -> {
                if (vbMenuLateral.getScene() != null) {
                    Navegacion.irAlAuth((Stage) vbMenuLateral.getScene().getWindow());
                }
            });
            return;
        }

        btnGeneral.setOnAction(event -> mostrarVista(VISTA_GENERAL, "General"));
        btnClientes.setOnAction(event -> mostrarVista(VISTA_CLIENTES, "Clientes"));
        btnVehiculos.setOnAction(event -> mostrarVista(VISTA_VEHICULOS, "Vehículos"));
        btnServicios.setOnAction(event -> mostrarVista(VISTA_SERVICIOS, "Servicios"));
        btnPersonalInterno.setOnAction(event ->
                mostrarVista(VISTA_PERSONAL_INTERNO, "Personal interno"));
        btnAgenda.setOnAction(event -> mostrarVista(VISTA_AGENDA, "Agenda"));
        btnFinanzas.setOnAction(event -> mostrarVista(VISTA_FINANZAS, "Finanzas"));
        btnHistorial.setOnAction(event -> mostrarVista(VISTA_HISTORIAL, "Historial"));
        btnAdmin.setOnAction(event -> mostrarVista(VISTA_ADMIN, "Administración"));
        btnSuscripcion.setOnAction(event -> mostrarVista(VISTA_SUSCRIPCION, "Suscripción"));
        btnCerrarSesion.setOnAction(event -> cerrarSesion());
    }

    private void cerrarSesion() {
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Cerrar sesión");
        confirmacion.setHeaderText("¿Deseas cerrar la sesión actual?");
        confirmacion.setContentText("Volverás a la pantalla de inicio de sesión.");

        Optional<ButtonType> resultado = confirmacion.showAndWait();

        if (resultado.isPresent() && resultado.get() == ButtonType.OK) {
            GestorSesion.cerrarSesion();
            Navegacion.irAlAuth((Stage) btnCerrarSesion.getScene().getWindow());
        }
    }

    private void mostrarVista(String ruta, String nombre) {
        URL vistaUrl = getClass().getResource(ruta);

        if (vistaUrl == null) {
            mostrarError("No se encontró la vista de " + nombre + ".");
            return;
        }

        try {
            Parent vista = FXMLLoader.load(vistaUrl);
            // setAll deja una sola vista visible en el contenido central.
            spContenido.getChildren().setAll(vista);
        } catch (IOException e) {
            mostrarError("No se pudo cargar la vista de " + nombre + ".");
            e.printStackTrace();
        }
    }

    private void mostrarError(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle("Error");
        alerta.setHeaderText("No se pudo abrir la vista");
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
