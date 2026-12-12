package controller;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;

/**
 * Controller de la vista de Historial de Sucesos y Auditoría.
 *
 * <p>La tabla {@code evento_historial} existe en la base de datos, pero todavía
 * no hay DAO ni modelo Java para consultarla. Por eso esta entrega deja la
 * vista operativa sin inventar datos: la tabla se mantiene vacía, el panel de
 * detalle conserva sus valores iniciales y las acciones que requieren
 * persistencia avisan que están pendientes. Los filtros sí quedan agrupados y
 * "Limpiar Filtros" restablece el estado visual.</p>
 */
public class HistorialSucesosController {

    private static final String TITULO_PENDIENTE = "Acción pendiente";
    private static final String MENSAJE_PENDIENTE =
            "Esta acción se habilitará cuando el módulo de historial esté conectado "
                    + "a la base de datos.";

    private final ToggleGroup grupoNiveles = new ToggleGroup();
    private final ToggleGroup grupoCategorias = new ToggleGroup();

    @FXML
    private TextField tfFiltroSucesos;

    @FXML
    private TextField tfRangoFechas;

    @FXML
    private Button btnExportarLog;

    @FXML
    private Button btnLimpiarFiltros;

    @FXML
    private ToggleButton tbTodos;

    @FXML
    private ToggleButton tbInfo;

    @FXML
    private ToggleButton tbAdvertencia;

    @FXML
    private ToggleButton tbError;

    @FXML
    private ToggleButton tbExito;

    @FXML
    private ToggleButton tbClientes;

    @FXML
    private ToggleButton tbVehiculos;

    @FXML
    private ToggleButton tbFacturacion;

    @FXML
    private ToggleButton tbAutenticacion;

    @FXML
    private ToggleButton tbServicios;

    @FXML
    private TableView<?> tvHistorial;

    @FXML
    private Label lblDetalleFecha;

    @FXML
    private Label lblDetalleNivel;

    @FXML
    private Label lblDetalleMensaje;

    @FXML
    private Label lblDetalleMetadatos;

    @FXML
    private Label lblDetalleDatoAfectado;

    @FXML
    private Label lblDetalleIdAfectado;

    @FXML
    private Label lblDetalleUserAgent;

    @FXML
    private Hyperlink hlVerRegistroCompleto;

    @FXML
    private void initialize() {
        configurarFiltrosNivel();
        configurarFiltrosCategoria();
        configurarTabla();
        configurarAcciones();
        limpiarDetalle();
    }

    private void configurarFiltrosNivel() {
        tbTodos.setToggleGroup(grupoNiveles);
        tbInfo.setToggleGroup(grupoNiveles);
        tbAdvertencia.setToggleGroup(grupoNiveles);
        tbError.setToggleGroup(grupoNiveles);
        tbExito.setToggleGroup(grupoNiveles);

        grupoNiveles.selectedToggleProperty().addListener((observable, anterior, actual) -> {
            // Siempre debe quedar un nivel activo para poder filtrar.
            if (actual == null && anterior != null) {
                grupoNiveles.selectToggle(anterior);
            }
        });
        grupoNiveles.selectToggle(tbTodos);
    }

    private void configurarFiltrosCategoria() {
        tbClientes.setToggleGroup(grupoCategorias);
        tbVehiculos.setToggleGroup(grupoCategorias);
        tbFacturacion.setToggleGroup(grupoCategorias);
        tbAutenticacion.setToggleGroup(grupoCategorias);
        tbServicios.setToggleGroup(grupoCategorias);
    }

    private void configurarTabla() {
        // Sin EventoHistorialJdbcDAO todavía no hay filas que mostrar.
        tvHistorial.getItems().clear();
    }

    private void configurarAcciones() {
        btnExportarLog.setOnAction(evento ->
                mostrarPendiente("Exportar el historial de sucesos a CSV."));
        btnLimpiarFiltros.setOnAction(evento -> limpiarFiltros());
        hlVerRegistroCompleto.setOnAction(evento ->
                mostrarPendiente("Abrir el registro completo del suceso seleccionado."));
    }

    private void limpiarFiltros() {
        tfFiltroSucesos.clear();
        tfRangoFechas.clear();
        grupoNiveles.selectToggle(tbTodos);
        grupoCategorias.selectToggle(null);
        limpiarDetalle();
    }

    private void limpiarDetalle() {
        lblDetalleFecha.setText("—");
        lblDetalleNivel.setText("—");
        lblDetalleMensaje.setText("Selecciona un suceso para ver el detalle.");
        lblDetalleMetadatos.setText("—");
        lblDetalleDatoAfectado.setText("—");
        lblDetalleIdAfectado.setText("—");
        lblDetalleUserAgent.setText("—");
    }

    private void mostrarPendiente(String detalle) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle(TITULO_PENDIENTE);
        alerta.setHeaderText(TITULO_PENDIENTE);
        alerta.setContentText(detalle + "\n\n" + MENSAJE_PENDIENTE);
        alerta.showAndWait();
    }
}
