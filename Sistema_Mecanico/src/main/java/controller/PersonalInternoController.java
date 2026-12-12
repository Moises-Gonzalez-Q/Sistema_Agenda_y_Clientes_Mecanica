package controller;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Controller de la vista de Personal Interno.
 *
 * <p>La vista todavía no tiene DAO ni modelo de datos; este controller deja
 * preparada la tabla, los filtros y las acciones para cuando se implemente la
 * capa de persistencia. No ejecuta SQL ni abre conexiones.</p>
 */
public class PersonalInternoController {

    private static final String TITULO_PENDIENTE = "Acción pendiente";
    private static final String MENSAJE_PENDIENTE =
            "Esta acción se habilitará cuando el módulo se conecte con la base de datos.";

    @FXML
    private TextField tfBuscarPersonal;

    @FXML
    private TextField tfFiltrarPersonal;

    @FXML
    private Button btnRegistrarPersonal;

    @FXML
    private Button btnAsignarTurnos;

    @FXML
    private Button btnReporteProductividad;

    @FXML
    private TableView<?> tvPersonal;

    @FXML
    private Button btnEditarPerfil;

    @FXML
    private Button btnRegistrarAsistencia;

    @FXML
    private Button btnHistorialTrabajos;

    @FXML
    private void initialize() {
        tvPersonal.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        configurarAcciones();
    }

    private void configurarAcciones() {
        btnRegistrarPersonal.setOnAction(evento ->
                mostrarPendiente("Registrar personal."));
        btnAsignarTurnos.setOnAction(evento ->
                mostrarPendiente("Asignar turnos."));
        btnReporteProductividad.setOnAction(evento ->
                mostrarPendiente("Generar el reporte de productividad."));
        btnEditarPerfil.setOnAction(evento ->
                mostrarPendiente("Editar el perfil del empleado."));
        btnRegistrarAsistencia.setOnAction(evento ->
                mostrarPendiente("Registrar la asistencia del empleado."));
        btnHistorialTrabajos.setOnAction(evento ->
                mostrarPendiente("Consultar el historial de trabajos."));

        tfBuscarPersonal.setOnAction(evento ->
                mostrarPendiente("Buscar personal."));
        tfFiltrarPersonal.setOnAction(evento ->
                mostrarPendiente("Filtrar el personal."));
    }

    private void mostrarPendiente(String accion) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle(TITULO_PENDIENTE);
        alerta.setHeaderText(TITULO_PENDIENTE);
        alerta.setContentText(accion + "\n\n" + MENSAJE_PENDIENTE);
        alerta.showAndWait();
    }
}
