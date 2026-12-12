package controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import model.login.GestorSesion;
import model.login.SesionUsuario;

import java.util.List;

/**
 * Controller de la vista general del panel principal.
 *
 * <p>La vista reúne indicadores de varios módulos que todavía no tienen DAO
 * (servicios, agenda y finanzas). Por eso las tarjetas conservan las cifras de
 * maqueta del FXML, la tabla se mantiene vacía y el botón de notificaciones
 * muestra el aviso de "Acción pendiente". El nombre del usuario sí se toma de
 * la sesión activa.</p>
 */
public class VistaGeneralController {

    private static final String TITULO_PENDIENTE = "Acción pendiente";
    private static final String MENSAJE_PENDIENTE =
            "Esta acción se habilitará cuando la vista general esté conectada "
                    + "a la base de datos.";
    private static final String TEXTO_INDICADOR_MAQUETA =
            "Dato de maqueta: se actualizará cuando la vista general esté conectada "
                    + "a la base de datos.";

    @FXML
    private Button btnNotificaciones;

    @FXML
    private Label lblUsuarioGeneral;

    @FXML
    private Label lblClientesActivos;

    @FXML
    private Label lblVehiculosTaller;

    @FXML
    private Label lblServiciosHoy;

    @FXML
    private Label lblIngresosMes;

    @FXML
    private BarChart<String, Number> chartServiciosProgreso;

    @FXML
    private TableView<?> tvUltimosMovimientos;

    @FXML
    private void initialize() {
        configurarUsuario();
        configurarIndicadores();
        configurarGrafico();
        configurarTabla();
        configurarAcciones();
    }

    private void configurarUsuario() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion != null) {
            lblUsuarioGeneral.setText(sesion.getNombreUsuario());
        }
    }

    private void configurarIndicadores() {
        // Los valores del FXML son de maqueta hasta que exista el DAO del módulo.
        for (Label indicador : List.of(
                lblClientesActivos,
                lblVehiculosTaller,
                lblServiciosHoy,
                lblIngresosMes)) {
            indicador.setTooltip(new Tooltip(TEXTO_INDICADOR_MAQUETA));
        }
    }

    private void configurarGrafico() {
        chartServiciosProgreso.setData(FXCollections.observableArrayList());
    }

    private void configurarTabla() {
        tvUltimosMovimientos.getItems().clear();
    }

    private void configurarAcciones() {
        btnNotificaciones.setOnAction(evento ->
                mostrarPendiente("Ver las notificaciones del sistema."));
    }

    private void mostrarPendiente(String detalle) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle(TITULO_PENDIENTE);
        alerta.setHeaderText(TITULO_PENDIENTE);
        alerta.setContentText(detalle + "\n\n" + MENSAJE_PENDIENTE);
        alerta.showAndWait();
    }
}
