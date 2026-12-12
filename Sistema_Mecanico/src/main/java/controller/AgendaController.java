package controller;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;

/**
 * Controller de la vista de Agenda.
 *
 * <p>La vista es un calendario vacío sin DAO de agenda; este controller deja
 * preparadas las acciones de navegación, filtros y ficha de cita. No ejecuta SQL
 * ni abre conexiones.</p>
 */
public class AgendaController {

    private static final String TITULO_PENDIENTE = "Acción pendiente";
    private static final String MENSAJE_PENDIENTE =
            "Esta acción se habilitará cuando el módulo se conecte con la base de datos.";

    @FXML
    private ToggleGroup tgVistaAgenda;

    @FXML
    private Button btnPeriodoAnterior;

    @FXML
    private Button btnHoy;

    @FXML
    private Button btnPeriodoSiguiente;

    @FXML
    private Button btnNuevaCita;

    @FXML
    private Button btnMiniAnterior;

    @FXML
    private Button btnMiniSiguiente;

    @FXML
    private CheckBox chkBox1;

    @FXML
    private CheckBox chkBox2;

    @FXML
    private CheckBox chkBox3;

    @FXML
    private Button btnConfirmarEntrada;

    @FXML
    private Button btnReprogramar;

    @FXML
    private Button btnCancelarCita;

    @FXML
    private void initialize() {
        tgVistaAgenda.selectedToggleProperty().addListener(
                (observable, anterior, seleccionado) -> {
                    if (seleccionado instanceof ToggleButton boton) {
                        mostrarPendiente("Cambiar a la vista " + boton.getText() + ".");
                    }
                });
        configurarAcciones();
    }

    private void configurarAcciones() {
        btnPeriodoAnterior.setOnAction(evento ->
                mostrarPendiente("Retroceder el período."));
        btnHoy.setOnAction(evento ->
                mostrarPendiente("Ir al período actual."));
        btnPeriodoSiguiente.setOnAction(evento ->
                mostrarPendiente("Avanzar el período."));
        btnNuevaCita.setOnAction(evento ->
                mostrarPendiente("Crear una nueva cita o turno."));

        btnMiniAnterior.setOnAction(evento ->
                mostrarPendiente("Retroceder el mes del mini-calendario."));
        btnMiniSiguiente.setOnAction(evento ->
                mostrarPendiente("Avanzar el mes del mini-calendario."));

        chkBox1.setOnAction(evento ->
                mostrarPendiente("Filtrar por Box 1."));
        chkBox2.setOnAction(evento ->
                mostrarPendiente("Filtrar por Box 2."));
        chkBox3.setOnAction(evento ->
                mostrarPendiente("Filtrar por Box 3."));

        btnConfirmarEntrada.setOnAction(evento ->
                mostrarPendiente("Confirmar la entrada de la cita."));
        btnReprogramar.setOnAction(evento ->
                mostrarPendiente("Reprogramar la cita."));
        btnCancelarCita.setOnAction(evento ->
                mostrarPendiente("Cancelar la cita."));
    }

    private void mostrarPendiente(String accion) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle(TITULO_PENDIENTE);
        alerta.setHeaderText(TITULO_PENDIENTE);
        alerta.setContentText(accion + "\n\n" + MENSAJE_PENDIENTE);
        alerta.showAndWait();
    }
}
