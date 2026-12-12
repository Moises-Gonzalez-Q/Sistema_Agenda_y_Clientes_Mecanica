package controller;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;

import java.util.List;

/**
 * Controller de la vista de Administración.
 *
 * <p>Todavía no existe un DAO de administración ni un modelo de roles y
 * permisos. Por eso esta entrega deja la vista operativa sin inventar datos:
 * la tabla de usuarios se mantiene vacía y las acciones de alta, baja,
 * restablecimiento de contraseña y respaldo muestran el aviso de "Acción
 * pendiente". El interruptor de mantenimiento se revierte para no simular un
 * cambio real de estado.</p>
 */
public class AdminController {

    private static final String TITULO_PENDIENTE = "Acción pendiente";
    private static final String MENSAJE_PENDIENTE =
            "Esta acción se habilitará cuando el módulo de administración esté "
                    + "conectado a la base de datos.";

    @FXML
    private TabPane tpAdmin;

    @FXML
    private TableView<?> tvUsuarios;

    @FXML
    private Button btnAgregarUsuario;

    @FXML
    private Button btnEditarPermisos;

    @FXML
    private Button btnRestablecerContrasena;

    @FXML
    private Button btnDarDeBaja;

    @FXML
    private CheckBox cbPermisoClientes;

    @FXML
    private CheckBox cbPermisoVehiculos;

    @FXML
    private CheckBox cbPermisoServicios;

    @FXML
    private CheckBox cbPermisoFinanzas;

    @FXML
    private CheckBox cbPermisoConfigSistema;

    @FXML
    private CheckBox cbPermisoCitas;

    @FXML
    private Label lblEstadoConexion;

    @FXML
    private Button btnCrearRespaldo;

    @FXML
    private ToggleButton tbModoMantenimiento;

    @FXML
    private TextField tfServidorNotificaciones;

    @FXML
    private void initialize() {
        configurarTabla();
        configurarAcciones();
        configurarParametros();
    }

    private void configurarTabla() {
        // Sin DAO de administración todavía no hay usuarios que mostrar.
        tvUsuarios.getItems().clear();
    }

    private void configurarAcciones() {
        btnAgregarUsuario.setOnAction(evento ->
                mostrarPendiente("Crear un nuevo usuario del sistema."));
        btnEditarPermisos.setOnAction(evento ->
                mostrarPendiente("Guardar los permisos configurados ("
                        + contarPermisosActivos() + " de 6 módulos habilitados)."));
        btnRestablecerContrasena.setOnAction(evento ->
                mostrarPendiente("Restablecer la contraseña del usuario seleccionado."));
        btnDarDeBaja.setOnAction(evento ->
                mostrarPendiente("Dar de baja al usuario seleccionado."));
        btnCrearRespaldo.setOnAction(evento ->
                mostrarPendiente("Crear un respaldo de la base de datos."));

        tbModoMantenimiento.setOnAction(evento -> {
            boolean activado = tbModoMantenimiento.isSelected();
            tbModoMantenimiento.setSelected(false);
            if (activado) {
                mostrarPendiente("Activar el modo de mantenimiento.");
            }
        });

        tfServidorNotificaciones.setOnAction(evento ->
                mostrarPendiente("Guardar la configuración del servidor de notificaciones."));
    }

    private void configurarParametros() {
        tpAdmin.getSelectionModel().selectFirst();
        lblEstadoConexion.setTooltip(new Tooltip(
                "Estado mostrado por la vista; la verificación contra la base de datos "
                        + "se habilitará con el DAO de administración."));
    }

    private int contarPermisosActivos() {
        int activos = 0;
        for (CheckBox permiso : List.of(
                cbPermisoClientes,
                cbPermisoVehiculos,
                cbPermisoServicios,
                cbPermisoFinanzas,
                cbPermisoConfigSistema,
                cbPermisoCitas)) {
            if (permiso.isSelected()) {
                activos++;
            }
        }
        return activos;
    }

    private void mostrarPendiente(String detalle) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle(TITULO_PENDIENTE);
        alerta.setHeaderText(TITULO_PENDIENTE);
        alerta.setContentText(detalle + "\n\n" + MENSAJE_PENDIENTE);
        alerta.showAndWait();
    }
}
