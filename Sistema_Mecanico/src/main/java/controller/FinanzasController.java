package controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * Controller de la vista de Finanzas.
 *
 * <p>El módulo de finanzas todavía no cuenta con DAO ni modelos de
 * transacciones. Por eso esta entrega deja la vista operativa sin inventar
 * datos: la tabla se mantiene vacía, los gráficos sin series y las acciones que
 * requieren persistencia avisan que están pendientes. Los indicadores conservan
 * los valores de maqueta definidos en el FXML hasta que exista la capa de
 * datos.</p>
 */
public class FinanzasController {

    private static final Locale LOCALE_ES = Locale.forLanguageTag("es-CL");
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String TITULO_PENDIENTE = "Acción pendiente";
    private static final String MENSAJE_PENDIENTE =
            "Esta acción se habilitará cuando el módulo de finanzas esté conectado "
                    + "a la base de datos.";

    @FXML
    private ComboBox<String> cbPeriodo;

    @FXML
    private Button btnRegistrarIngresoGasto;

    @FXML
    private Button btnExportar;

    @FXML
    private Button btnReporteFiscal;

    @FXML
    private AreaChart<String, Number> chartIngresosGastos;

    @FXML
    private PieChart chartCategorias;

    @FXML
    private TableView<?> tvTransacciones;

    @FXML
    private Button btnRegistrar;

    @FXML
    private Button btnCapturarFiltros;

    @FXML
    private TextField tfBuscar;

    @FXML
    private DatePicker dpFecha;

    @FXML
    private void initialize() {
        configurarPeriodos();
        configurarGraficos();
        configurarTabla();
        configurarAcciones();
    }

    private void configurarPeriodos() {
        YearMonth mesActual = YearMonth.now();
        YearMonth mesAnterior = mesActual.minusMonths(1);

        cbPeriodo.setItems(FXCollections.observableArrayList(
                "Este Mes (" + nombreMes(mesActual) + ")",
                "Mes Anterior (" + nombreMes(mesAnterior) + ")",
                "Últimos 3 meses",
                "Año " + mesActual.getYear()
        ));
        cbPeriodo.getSelectionModel().selectFirst();
    }

    private String nombreMes(YearMonth mes) {
        String nombre = mes.getMonth().getDisplayName(TextStyle.FULL, LOCALE_ES);
        return Character.toUpperCase(nombre.charAt(0))
                + nombre.substring(1) + " " + mes.getYear();
    }

    private void configurarGraficos() {
        // Sin DAO todavía no hay series que mostrar; se dejan los gráficos vacíos.
        chartIngresosGastos.setData(FXCollections.observableArrayList());
        chartCategorias.setData(FXCollections.observableArrayList());
    }

    private void configurarTabla() {
        tvTransacciones.getItems().clear();
    }

    private void configurarAcciones() {
        btnRegistrarIngresoGasto.setOnAction(evento ->
                mostrarPendiente("Registrar un ingreso o un gasto."));
        btnExportar.setOnAction(evento ->
                mostrarPendiente("Exportar el balance a PDF o Excel."));
        btnReporteFiscal.setOnAction(evento ->
                mostrarPendiente("Generar el reporte fiscal."));
        btnRegistrar.setOnAction(evento ->
                mostrarPendiente("Registrar una transacción manual."));
        btnCapturarFiltros.setOnAction(evento ->
                mostrarPendiente(describirFiltros()));
    }

    private String describirFiltros() {
        String busqueda = tfBuscar.getText() == null || tfBuscar.getText().isBlank()
                ? "sin texto"
                : "\"" + tfBuscar.getText().trim() + "\"";
        LocalDate fecha = dpFecha.getValue();
        String textoFecha = fecha == null ? "sin fecha" : FORMATO_FECHA.format(fecha);

        return "Capturar los filtros actuales (búsqueda: " + busqueda
                + ", fecha: " + textoFecha + ").";
    }

    private void mostrarPendiente(String detalle) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle(TITULO_PENDIENTE);
        alerta.setHeaderText(TITULO_PENDIENTE);
        alerta.setContentText(detalle + "\n\n" + MENSAJE_PENDIENTE);
        alerta.showAndWait();
    }
}
