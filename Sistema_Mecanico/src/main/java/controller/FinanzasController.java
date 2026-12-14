package controller;

import dao.FinanzasJdbcDAO;
import dao.ServiciosJdbcDAO;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.Node;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.mainmodels.CategoriaGasto;
import model.mainmodels.Gasto;
import model.mainmodels.MetodoPago;
import model.mainmodels.OrdenTrabajo;
import model.mainmodels.Pago;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Controller de la vista de Finanzas.
 *
 * <p>Combina pagos/facturas y gastos del período seleccionado, calcula los KPI,
 * los gráficos y los badges, y permite registrar, editar, eliminar y cambiar el
 * estado de los movimientos. Los pagos se cargan por rango a través de
 * {@link FinanzasJdbcDAO} y los gastos por el mismo DAO; el controller no
 * ejecuta SQL.</p>
 */
public class FinanzasController {

    private static final Locale LOCALE_ES = Locale.forLanguageTag("es-CL");
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String BADGE_POSITIVO = "finance-badge-positive";
    private static final String BADGE_NEGATIVO = "finance-badge-negative";
    private static final String BADGE_NEUTRO = "finance-badge-neutral";
    private static final String BADGE_ALERTA = "finance-badge-warning";
    private static final Map<String, String> ETIQUETAS_CATEGORIA = Map.of(
            "mantenimiento", "Mantenimiento",
            "mecanica_general", "Mecánica General",
            "electricidad", "Electricidad",
            "frenos_suspension", "Frenos y Suspensión",
            "chapa_pintura", "Chapa y Pintura",
            "diagnostico", "Diagnóstico Computacional"
    );

    private final FinanzasJdbcDAO finanzasDAO = new FinanzasJdbcDAO();
    private final ServiciosJdbcDAO serviciosDAO = new ServiciosJdbcDAO();

    private final ObservableList<TransaccionFinanciera> transacciones =
            FXCollections.observableArrayList();
    private final ContextMenu menuTabla = new ContextMenu();
    private final MenuItem itemEditar = new MenuItem("Editar");
    private final MenuItem itemEliminar = new MenuItem("Eliminar");
    private final MenuItem itemEstado = new MenuItem("Marcar pagado");

    private List<TransaccionFinanciera> transaccionesBase = new ArrayList<>();
    private List<Pago> pagosPeriodo = List.of();
    private List<Pago> pagosTodos = List.of();
    private List<Gasto> gastosPeriodo = List.of();
    private List<Pago> pagosAnterior = List.of();
    private List<Gasto> gastosAnterior = List.of();
    private Periodo periodoActual;

    @FXML
    private ComboBox<String> cbPeriodo;

    @FXML
    private Button btnRegistrarIngresoGasto;

    @FXML
    private AreaChart<String, Number> chartIngresosGastos;

    @FXML
    private PieChart chartCategorias;

    @FXML
    private TableView<TransaccionFinanciera> tvTransacciones;

    @FXML
    private TableColumn<TransaccionFinanciera, String> colFactura;

    @FXML
    private TableColumn<TransaccionFinanciera, String> colFecha;

    @FXML
    private TableColumn<TransaccionFinanciera, String> colCliente;

    @FXML
    private TableColumn<TransaccionFinanciera, String> colConcepto;

    @FXML
    private TableColumn<TransaccionFinanciera, String> colMonto;

    @FXML
    private TableColumn<TransaccionFinanciera, String> colMetodo;

    @FXML
    private TableColumn<TransaccionFinanciera, String> colEstado;

    @FXML
    private Label lblIngresosTotales;

    @FXML
    private Label lblGastosCostos;

    @FXML
    private Label lblGananciaNeta;

    @FXML
    private Label lblFacturasPendientes;

    @FXML
    private Label lblBadgeIngresos;

    @FXML
    private Label lblBadgeGastos;

    @FXML
    private Label lblBadgeGanancia;

    @FXML
    private Label lblBadgePendientes;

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
        configurarPeriodo();
        configurarTabla();
        configurarAcciones();
        cargarDatos();
    }

    // ---------------------------------------------------------------------
    // Configuración
    // ---------------------------------------------------------------------

    private void configurarPeriodo() {
        YearMonth mesActual = YearMonth.now();
        YearMonth mesAnterior = mesActual.minusMonths(1);

        cbPeriodo.setItems(FXCollections.observableArrayList(
                "Este Mes (" + nombreMes(mesActual) + ")",
                "Mes Anterior (" + nombreMes(mesAnterior) + ")",
                "Últimos 3 meses",
                "Año " + mesActual.getYear()
        ));
        cbPeriodo.getSelectionModel().selectFirst();
        cbPeriodo.getSelectionModel().selectedIndexProperty().addListener(
                (observable, anterior, seleccionado) -> cargarDatos());
    }

    private void configurarTabla() {
        tvTransacciones.setItems(transacciones);

        colFactura.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().factura()));
        colFecha.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(formatearFecha(dato.getValue().fecha())));
        colCliente.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().cliente()));
        colConcepto.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().concepto()));
        colMonto.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(formatearMoneda(dato.getValue().monto())));
        colMetodo.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().metodo()));
        colEstado.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().estado()));

        configurarMenuContexto();
    }

    private void configurarMenuContexto() {
        itemEditar.setOnAction(evento -> editarSeleccion());
        itemEliminar.setOnAction(evento -> eliminarSeleccion());
        itemEstado.setOnAction(evento -> alternarEstadoSeleccion());

        menuTabla.getItems().addAll(itemEditar, itemEliminar,
                new SeparatorMenuItem(), itemEstado);
        menuTabla.setOnShowing(evento -> actualizarMenuContexto());

        tvTransacciones.setRowFactory(tabla -> {
            TableRow<TransaccionFinanciera> fila = new TableRow<>();
            fila.setContextMenu(menuTabla);
            fila.setOnContextMenuRequested(evento -> {
                if (!fila.isEmpty()) {
                    tvTransacciones.getSelectionModel().select(fila.getItem());
                }
            });
            fila.setOnMouseClicked(evento -> {
                if (evento.getClickCount() == 2 && !fila.isEmpty()) {
                    tvTransacciones.getSelectionModel().select(fila.getItem());
                    editarSeleccion();
                }
            });
            return fila;
        });
    }

    private void configurarAcciones() {
        btnRegistrarIngresoGasto.setOnAction(evento -> abrirDialogoRegistrar());
        btnRegistrar.setOnAction(evento -> abrirDialogoRegistrar());
        btnCapturarFiltros.setOnAction(evento -> aplicarFiltros());
        tfBuscar.setOnAction(evento -> aplicarFiltros());
    }

    // ---------------------------------------------------------------------
    // Catálogos y datos
    // ---------------------------------------------------------------------

    private void cargarDatos() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        periodoActual = calcularPeriodo();
        long idEmpresa = sesion.getIdEmpresa();

        try {
            pagosPeriodo = finanzasDAO.listarPagosPorRango(
                    idEmpresa, periodoActual.inicio(), periodoActual.fin());
            gastosPeriodo = finanzasDAO.listarGastosPorRango(
                    idEmpresa, periodoActual.inicio(), periodoActual.fin());
            pagosAnterior = finanzasDAO.listarPagosPorRango(
                    idEmpresa, periodoActual.inicioAnterior(),
                    periodoActual.finAnterior());
            gastosAnterior = finanzasDAO.listarGastosPorRango(
                    idEmpresa, periodoActual.inicioAnterior(),
                    periodoActual.finAnterior());
            pagosTodos = finanzasDAO.listarPagos(idEmpresa);
        } catch (RuntimeException e) {
            pagosPeriodo = List.of();
            gastosPeriodo = List.of();
            pagosAnterior = List.of();
            gastosAnterior = List.of();
            pagosTodos = List.of();
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar finanzas",
                    "No se pudieron cargar los pagos o gastos.");
            e.printStackTrace();
        }

        actualizarKpis();
        actualizarGraficos();
        construirTransacciones();
    }

    private Periodo calcularPeriodo() {
        int indice = cbPeriodo.getSelectionModel().getSelectedIndex();
        YearMonth actual = YearMonth.now();

        return switch (indice) {
            case 1 -> {
                YearMonth anterior = actual.minusMonths(1);
                YearMonth previo = anterior.minusMonths(1);
                yield new Periodo(anterior.atDay(1), anterior.atEndOfMonth(),
                        previo.atDay(1), previo.atEndOfMonth());
            }
            case 2 -> {
                LocalDate inicio = actual.minusMonths(2).atDay(1);
                LocalDate fin = actual.atEndOfMonth();
                LocalDate inicioAnterior = inicio.minusMonths(3);
                LocalDate finAnterior = inicio.minusDays(1);
                yield new Periodo(inicio, fin, inicioAnterior, finAnterior);
            }
            case 3 -> {
                LocalDate inicio = LocalDate.of(actual.getYear(), 1, 1);
                LocalDate fin = LocalDate.of(actual.getYear(), 12, 31);
                LocalDate inicioAnterior = LocalDate.of(actual.getYear() - 1, 1, 1);
                LocalDate finAnterior = LocalDate.of(actual.getYear() - 1, 12, 31);
                yield new Periodo(inicio, fin, inicioAnterior, finAnterior);
            }
            default -> {
                LocalDate inicio = actual.atDay(1);
                LocalDate fin = actual.atEndOfMonth();
                YearMonth anterior = actual.minusMonths(1);
                yield new Periodo(inicio, fin, anterior.atDay(1),
                        anterior.atEndOfMonth());
            }
        };
    }

    private void construirTransacciones() {
        List<TransaccionFinanciera> base = new ArrayList<>();

        for (Pago pago : pagosPeriodo) {
            base.add(new TransaccionFinanciera(
                    pago.getFechaPago(),
                    "#" + pago.getCodigoPago(),
                    valorOTexto(pago.getNombreCliente(), "—"),
                    valorOTexto(pago.getNombreServicio(),
                            "Pago de orden #" + pago.getIdOrdenTrabajo()),
                    pago.getMontoAPagar(),
                    pago.getMetodoPago() == null
                            ? "—"
                            : valorOTexto(pago.getMetodoPago().getNombreMetodo(), "—"),
                    pago.isPagado() ? "Pagado" : "Pendiente",
                    pago,
                    null));
        }

        for (Gasto gasto : gastosPeriodo) {
            base.add(new TransaccionFinanciera(
                    gasto.getFecha(),
                    "—",
                    "—",
                    "Gasto: " + gasto.getConcepto(),
                    gasto.getMonto(),
                    "—",
                    "Gasto",
                    null,
                    gasto));
        }

        base.sort(Comparator.comparing(TransaccionFinanciera::fecha,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(TransaccionFinanciera::factura,
                        Comparator.nullsLast(Comparator.naturalOrder())));

        transaccionesBase = base;
        aplicarFiltros();
    }

    private void aplicarFiltros() {
        String texto = tfBuscar.getText() == null
                ? ""
                : tfBuscar.getText().trim().toLowerCase(Locale.ROOT);
        LocalDate fecha = dpFecha.getValue();

        List<TransaccionFinanciera> filtradas = transaccionesBase.stream()
                .filter(transaccion -> fecha == null
                        || fecha.equals(transaccion.fecha()))
                .filter(transaccion -> texto.isEmpty()
                        || coincide(transaccion, texto))
                .toList();

        transacciones.setAll(filtradas);
    }

    private boolean coincide(TransaccionFinanciera transaccion, String texto) {
        return (transaccion.factura() + " "
                + transaccion.cliente() + " "
                + transaccion.concepto() + " "
                + transaccion.metodo() + " "
                + transaccion.estado())
                .toLowerCase(Locale.ROOT)
                .contains(texto);
    }

    // ---------------------------------------------------------------------
    // KPI y badges
    // ---------------------------------------------------------------------

    private void actualizarKpis() {
        BigDecimal ingresos = sumarPagosPagados(pagosPeriodo);
        BigDecimal gastos = sumarGastos(gastosPeriodo);
        BigDecimal neto = ingresos.subtract(gastos);
        BigDecimal pendientes = sumarPagosPendientes(pagosTodos);
        int cantidadPendientes = contarPagosPendientes(pagosTodos);

        lblIngresosTotales.setText(formatearMoneda(ingresos));
        lblGastosCostos.setText(formatearMoneda(gastos));
        lblGananciaNeta.setText(formatearMoneda(neto));
        lblFacturasPendientes.setText(formatearMoneda(pendientes));

        BigDecimal ingresosPrevios = sumarPagosPagados(pagosAnterior);
        BigDecimal gastosPrevios = sumarGastos(gastosAnterior);

        actualizarBadgeIngresos(ingresos, ingresosPrevios);
        actualizarBadgeGastos(gastos, gastosPrevios);
        actualizarBadgeGanancia(neto);
        actualizarBadgePendientes(cantidadPendientes);
    }

    private void actualizarBadgeIngresos(BigDecimal actual, BigDecimal anterior) {
        BigDecimal variacion = calcularVariacion(actual, anterior);
        if (variacion == null) {
            aplicarBadge(lblBadgeIngresos, "Sin base", BADGE_NEUTRO);
            return;
        }

        aplicarBadge(lblBadgeIngresos, textoVariacion(variacion),
                variacion.signum() >= 0 ? BADGE_POSITIVO : BADGE_NEGATIVO);
    }

    private void actualizarBadgeGastos(BigDecimal actual, BigDecimal anterior) {
        BigDecimal variacion = calcularVariacion(actual, anterior);
        if (variacion == null) {
            aplicarBadge(lblBadgeGastos, "Sin base", BADGE_NEUTRO);
            return;
        }

        // Menos gasto es positivo; más gasto es negativo.
        aplicarBadge(lblBadgeGastos, textoVariacion(variacion),
                variacion.signum() <= 0 ? BADGE_POSITIVO : BADGE_NEGATIVO);
    }

    private void actualizarBadgeGanancia(BigDecimal neto) {
        if (neto.signum() > 0) {
            aplicarBadge(lblBadgeGanancia, "Positivo", BADGE_POSITIVO);
        } else if (neto.signum() < 0) {
            aplicarBadge(lblBadgeGanancia, "Negativo", BADGE_NEGATIVO);
        } else {
            aplicarBadge(lblBadgeGanancia, "Equilibrio", BADGE_NEUTRO);
        }
    }

    private void actualizarBadgePendientes(int cantidad) {
        if (cantidad == 0) {
            aplicarBadge(lblBadgePendientes, "Al día", BADGE_POSITIVO);
        } else {
            aplicarBadge(lblBadgePendientes,
                    cantidad + (cantidad == 1 ? " pendiente" : " pendientes"),
                    BADGE_ALERTA);
        }
    }

    private void aplicarBadge(Label etiqueta, String texto, String estilo) {
        etiqueta.getStyleClass().removeAll(
                BADGE_POSITIVO, BADGE_NEGATIVO, BADGE_NEUTRO, BADGE_ALERTA);
        etiqueta.getStyleClass().add(estilo);
        etiqueta.setText(texto);
    }

    private BigDecimal calcularVariacion(BigDecimal actual, BigDecimal anterior) {
        if (anterior == null || anterior.signum() == 0) {
            return null;
        }
        return actual.subtract(anterior)
                .divide(anterior, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }

    private String textoVariacion(BigDecimal variacion) {
        String signo = variacion.signum() >= 0 ? "+" : "";
        return signo + variacion.setScale(0, RoundingMode.HALF_UP).toPlainString()
                + "%";
    }

    private BigDecimal sumarPagosPagados(List<Pago> pagos) {
        return pagos.stream()
                .filter(Pago::isPagado)
                .map(Pago::getMontoAPagar)
                .filter(monto -> monto != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumarPagosPendientes(List<Pago> pagos) {
        return pagos.stream()
                .filter(pago -> !pago.isPagado())
                .map(Pago::getMontoAPagar)
                .filter(monto -> monto != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private int contarPagosPendientes(List<Pago> pagos) {
        return (int) pagos.stream().filter(pago -> !pago.isPagado()).count();
    }

    private BigDecimal sumarGastos(List<Gasto> gastos) {
        return gastos.stream()
                .map(Gasto::getMonto)
                .filter(monto -> monto != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ---------------------------------------------------------------------
    // Gráficos
    // ---------------------------------------------------------------------

    private void actualizarGraficos() {
        actualizarGraficoIngresosGastos();
        actualizarGraficoCategorias();
    }

    private void actualizarGraficoIngresosGastos() {
        chartIngresosGastos.getData().clear();

        Map<YearMonth, BigDecimal> ingresosPorMes = new LinkedHashMap<>();
        Map<YearMonth, BigDecimal> gastosPorMes = new LinkedHashMap<>();
        List<String> etiquetas = new ArrayList<>();

        YearMonth desde = YearMonth.from(periodoActual.inicio());
        YearMonth hasta = YearMonth.from(periodoActual.fin());

        for (YearMonth mes = desde; !mes.isAfter(hasta); mes = mes.plusMonths(1)) {
            ingresosPorMes.put(mes, BigDecimal.ZERO);
            gastosPorMes.put(mes, BigDecimal.ZERO);
            etiquetas.add(nombreMesCorto(mes));
        }

        for (Pago pago : pagosPeriodo) {
            if (!pago.isPagado() || pago.getFechaPago() == null
                    || pago.getMontoAPagar() == null) {
                continue;
            }
            YearMonth mes = YearMonth.from(pago.getFechaPago());
            if (ingresosPorMes.containsKey(mes)) {
                ingresosPorMes.merge(mes, pago.getMontoAPagar(), BigDecimal::add);
            }
        }

        for (Gasto gasto : gastosPeriodo) {
            if (gasto.getFecha() == null || gasto.getMonto() == null) {
                continue;
            }
            YearMonth mes = YearMonth.from(gasto.getFecha());
            if (gastosPorMes.containsKey(mes)) {
                gastosPorMes.merge(mes, gasto.getMonto(), BigDecimal::add);
            }
        }

        XYChart.Series<String, Number> serieIngresos = new XYChart.Series<>();
        serieIngresos.setName("Ingresos");
        XYChart.Series<String, Number> serieGastos = new XYChart.Series<>();
        serieGastos.setName("Gastos");

        for (Map.Entry<YearMonth, BigDecimal> entrada : ingresosPorMes.entrySet()) {
            String etiqueta = nombreMesCorto(entrada.getKey());
            serieIngresos.getData().add(new XYChart.Data<>(
                    etiqueta, entrada.getValue().doubleValue()));
            serieGastos.getData().add(new XYChart.Data<>(
                    etiqueta, gastosPorMes.get(entrada.getKey()).doubleValue()));
        }

        chartIngresosGastos.getData().add(serieIngresos);
        chartIngresosGastos.getData().add(serieGastos);

        if (chartIngresosGastos.getXAxis() instanceof CategoryAxis ejeX) {
            ejeX.getCategories().setAll(etiquetas);
        }
    }

    private void actualizarGraficoCategorias() {
        chartCategorias.getData().clear();

        Map<String, BigDecimal> porCategoria = new LinkedHashMap<>();
        for (Pago pago : pagosPeriodo) {
            if (!pago.isPagado() || pago.getMontoAPagar() == null) {
                continue;
            }
            String categoria = etiquetaCategoria(pago.getTipoMantenimiento());
            porCategoria.merge(categoria, pago.getMontoAPagar(), BigDecimal::add);
        }

        for (Map.Entry<String, BigDecimal> entrada : porCategoria.entrySet()) {
            chartCategorias.getData().add(new PieChart.Data(
                    entrada.getKey(), entrada.getValue().doubleValue()));
        }
    }

    // ---------------------------------------------------------------------
    // Registro de movimientos
    // ---------------------------------------------------------------------

    private void abrirDialogoRegistrar() {
        List<String> opciones = List.of("Ingreso (pago de orden)", "Gasto");
        ComboBox<String> tipo = new ComboBox<>(
                FXCollections.observableArrayList(opciones));
        tipo.getSelectionModel().selectFirst();
        tipo.getStyleClass().add("form-field");
        tipo.setMaxWidth(Double.MAX_VALUE);

        GridPane formulario = crearGridFormulario();
        formulario.addRow(0, etiquetaFormulario("Tipo:"), tipo);

        VBox seccion = crearSeccionFormulario("Tipo de movimiento", formulario);
        VBox contenido = crearPopupFormulario("Registrar movimiento",
                "Selecciona el tipo de movimiento que deseas registrar.",
                440.0, 220.0, seccion);

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Registrar movimiento");
        if (btnRegistrarIngresoGasto.getScene() != null) {
            dialogo.initOwner(btnRegistrarIngresoGasto.getScene().getWindow());
        }

        ButtonType continuar = new ButtonType("Continuar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar",
                ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(continuar, cancelar);
        dialogo.getDialogPane().setContent(contenido);
        dialogo.getDialogPane().setPrefWidth(480.0);
        aplicarEstiloDialogo(dialogo);
        aplicarEstiloBotones(dialogo, continuar, cancelar);

        Optional<ButtonType> resultado = dialogo.showAndWait();
        if (resultado.isEmpty() || resultado.get() != continuar) {
            return;
        }

        if (tipo.getValue() != null && tipo.getValue().startsWith("Ingreso")) {
            abrirDialogoPago(null);
        } else {
            abrirDialogoGasto(null);
        }
    }

    private void abrirDialogoPago(Pago existente) {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        long idEmpresa = sesion.getIdEmpresa();
        List<OrdenTrabajo> ordenes;
        List<MetodoPago> metodosPago;
        try {
            ordenes = serviciosDAO.listarOrdenes(idEmpresa);
            metodosPago = finanzasDAO.listarMetodosPago();
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar datos",
                    "No se pudieron cargar las órdenes o métodos de pago.");
            e.printStackTrace();
            return;
        }

        if (ordenes.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin órdenes",
                    "No hay órdenes de trabajo para registrar un pago.");
            return;
        }
        if (metodosPago.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin métodos de pago",
                    "El catálogo metodo_de_pago está vacío.");
            return;
        }

        FormularioPago formulario = new FormularioPago(
                ordenes, metodosPago, existente);

        String titulo = existente == null
                ? "Registrar ingreso" : "Editar ingreso";
        String subtitulo = existente == null
                ? "Registra el pago de una orden de trabajo."
                : "Actualiza los datos del pago seleccionado.";

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle(titulo);
        if (tvTransacciones.getScene() != null) {
            dialogo.initOwner(tvTransacciones.getScene().getWindow());
        }

        ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar",
                ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(guardar, cancelar);
        dialogo.getDialogPane().setContent(formulario.contenido(titulo, subtitulo));
        dialogo.getDialogPane().setPrefWidth(600.0);
        aplicarEstiloDialogo(dialogo);
        aplicarEstiloBotones(dialogo, guardar, cancelar);

        Button botonGuardar = (Button) dialogo.getDialogPane().lookupButton(guardar);
        botonGuardar.addEventFilter(ActionEvent.ACTION, evento -> {
            String error = formulario.validar();
            if (error != null) {
                evento.consume();
                mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", error);
            }
        });

        Optional<ButtonType> resultado = dialogo.showAndWait();
        if (resultado.isEmpty() || resultado.get() != guardar) {
            return;
        }

        try {
            Pago pago = formulario.construir();
            long idPago;

            if (existente == null) {
                idPago = finanzasDAO.registrarPago(pago, idEmpresa);
            } else {
                boolean actualizado = finanzasDAO.actualizarPago(pago, idEmpresa);
                if (!actualizado) {
                    mostrarAlerta(Alert.AlertType.WARNING, "Sin cambios",
                            "No se encontró el pago en la empresa actual.");
                    return;
                }
                idPago = pago.getIdPago();
            }

            cargarDatos();
            seleccionarPago(idPago);

            mostrarAlerta(Alert.AlertType.INFORMATION,
                    existente == null ? "Pago registrado" : "Pago actualizado",
                    "El movimiento se guardó correctamente.");
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al guardar",
                    "No se pudo guardar el pago.");
            e.printStackTrace();
        }
    }

    private void abrirDialogoGasto(Gasto existente) {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        long idEmpresa = sesion.getIdEmpresa();
        List<CategoriaGasto> categoriasGasto;
        try {
            categoriasGasto = finanzasDAO.listarCategoriasGasto();
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar categorías",
                    "No se pudieron cargar las categorías de gasto.");
            e.printStackTrace();
            return;
        }

        FormularioGasto formulario = new FormularioGasto(
                categoriasGasto, existente);

        String titulo = existente == null
                ? "Registrar gasto" : "Editar gasto";
        String subtitulo = existente == null
                ? "Registra un gasto del taller."
                : "Actualiza los datos del gasto seleccionado.";

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle(titulo);
        if (tvTransacciones.getScene() != null) {
            dialogo.initOwner(tvTransacciones.getScene().getWindow());
        }

        ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar",
                ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(guardar, cancelar);
        dialogo.getDialogPane().setContent(formulario.contenido(titulo, subtitulo));
        dialogo.getDialogPane().setPrefWidth(560.0);
        aplicarEstiloDialogo(dialogo);
        aplicarEstiloBotones(dialogo, guardar, cancelar);

        Button botonGuardar = (Button) dialogo.getDialogPane().lookupButton(guardar);
        botonGuardar.addEventFilter(ActionEvent.ACTION, evento -> {
            String error = formulario.validar();
            if (error != null) {
                evento.consume();
                mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", error);
            }
        });

        Optional<ButtonType> resultado = dialogo.showAndWait();
        if (resultado.isEmpty() || resultado.get() != guardar) {
            return;
        }

        try {
            Gasto gasto = formulario.construir();
            long idGasto;

            if (existente == null) {
                idGasto = finanzasDAO.registrarGasto(gasto, idEmpresa);
            } else {
                boolean actualizado = finanzasDAO.actualizarGasto(gasto, idEmpresa);
                if (!actualizado) {
                    mostrarAlerta(Alert.AlertType.WARNING, "Sin cambios",
                            "No se encontró el gasto en la empresa actual.");
                    return;
                }
                idGasto = gasto.getIdGasto();
            }

            cargarDatos();
            seleccionarGasto(idGasto);

            mostrarAlerta(Alert.AlertType.INFORMATION,
                    existente == null ? "Gasto registrado" : "Gasto actualizado",
                    "El movimiento se guardó correctamente.");
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al guardar",
                    "No se pudo guardar el gasto.");
            e.printStackTrace();
        }
    }

    // ---------------------------------------------------------------------
    // Acciones sobre la tabla
    // ---------------------------------------------------------------------

    private void actualizarMenuContexto() {
        TransaccionFinanciera transaccion =
                tvTransacciones.getSelectionModel().getSelectedItem();
        boolean hay = transaccion != null;

        itemEditar.setDisable(!hay);
        itemEliminar.setDisable(!hay);
        itemEstado.setVisible(hay && transaccion.esPago());
        itemEstado.setDisable(!hay || !transaccion.esPago());

        if (hay && transaccion.esPago()) {
            itemEstado.setText(transaccion.pago().isPagado()
                    ? "Marcar pendiente"
                    : "Marcar pagado");
        }
    }

    private void editarSeleccion() {
        TransaccionFinanciera transaccion =
                tvTransacciones.getSelectionModel().getSelectedItem();
        if (transaccion == null) {
            return;
        }

        if (transaccion.esPago()) {
            abrirDialogoPago(transaccion.pago());
        } else {
            abrirDialogoGasto(transaccion.gasto());
        }
    }

    private void eliminarSeleccion() {
        TransaccionFinanciera transaccion =
                tvTransacciones.getSelectionModel().getSelectedItem();
        if (transaccion == null) {
            return;
        }

        Dialog<ButtonType> confirmacion = new Dialog<>();
        confirmacion.setTitle("Eliminar movimiento");
        if (tvTransacciones.getScene() != null) {
            confirmacion.initOwner(tvTransacciones.getScene().getWindow());
        }

        ButtonType eliminar = new ButtonType("Eliminar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar",
                ButtonBar.ButtonData.CANCEL_CLOSE);
        confirmacion.getDialogPane().getButtonTypes().addAll(eliminar, cancelar);

        Label detalle = new Label(transaccion.concepto());
        detalle.getStyleClass().add("detail-value");
        detalle.setWrapText(true);

        VBox seccion = crearSeccionFormulario("Movimiento seleccionado", detalle);
        VBox contenido = crearPopupFormulario("Eliminar movimiento",
                "¿Confirmas que deseas eliminar este movimiento?",
                480.0, 220.0, seccion);
        confirmacion.getDialogPane().setContent(contenido);
        confirmacion.getDialogPane().setPrefWidth(520.0);
        aplicarEstiloDialogo(confirmacion);

        Button botonEliminar = (Button) confirmacion.getDialogPane().lookupButton(eliminar);
        if (botonEliminar != null) {
            botonEliminar.getStyleClass().add("button-danger");
        }
        Button botonCancelar = (Button) confirmacion.getDialogPane().lookupButton(cancelar);
        if (botonCancelar != null) {
            botonCancelar.getStyleClass().add("button-secondary");
        }

        Optional<ButtonType> resultado = confirmacion.showAndWait();
        if (resultado.isEmpty() || resultado.get() != eliminar) {
            return;
        }

        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        try {
            boolean eliminado = transaccion.esPago()
                    ? finanzasDAO.eliminarPago(
                            transaccion.pago().getIdPago(), sesion.getIdEmpresa())
                    : finanzasDAO.eliminarGasto(
                            transaccion.gasto().getIdGasto(), sesion.getIdEmpresa());

            if (!eliminado) {
                mostrarAlerta(Alert.AlertType.WARNING, "Sin cambios",
                        "No se encontró el movimiento en la empresa actual.");
                return;
            }

            cargarDatos();
            mostrarAlerta(Alert.AlertType.INFORMATION, "Movimiento eliminado",
                    "El movimiento se eliminó correctamente.");
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "No se puede eliminar",
                    e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al eliminar",
                    "No se pudo eliminar el movimiento.");
            e.printStackTrace();
        }
    }

    private void alternarEstadoSeleccion() {
        TransaccionFinanciera transaccion =
                tvTransacciones.getSelectionModel().getSelectedItem();
        if (transaccion == null || !transaccion.esPago()) {
            return;
        }

        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        try {
            boolean nuevoEstado = !transaccion.pago().isPagado();
            boolean actualizado = finanzasDAO.cambiarEstadoPago(
                    transaccion.pago().getIdPago(), nuevoEstado,
                    sesion.getIdEmpresa());

            if (!actualizado) {
                mostrarAlerta(Alert.AlertType.WARNING, "Sin cambios",
                        "No se encontró el pago en la empresa actual.");
                return;
            }

            long idPago = transaccion.pago().getIdPago();
            cargarDatos();
            seleccionarPago(idPago);

            mostrarAlerta(Alert.AlertType.INFORMATION, "Pago actualizado",
                    nuevoEstado ? "El pago quedó marcado como pagado."
                            : "El pago quedó marcado como pendiente.");
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al actualizar",
                    "No se pudo cambiar el estado del pago.");
            e.printStackTrace();
        }
    }

    private void seleccionarPago(long idPago) {
        for (TransaccionFinanciera transaccion : transacciones) {
            if (transaccion.esPago()
                    && transaccion.pago().getIdPago() == idPago) {
                tvTransacciones.getSelectionModel().select(transaccion);
                return;
            }
        }
    }

    private void seleccionarGasto(long idGasto) {
        for (TransaccionFinanciera transaccion : transacciones) {
            if (transaccion.esGasto()
                    && transaccion.gasto().getIdGasto() == idGasto) {
                tvTransacciones.getSelectionModel().select(transaccion);
                return;
            }
        }
    }

    // ---------------------------------------------------------------------
    // Formularios
    // ---------------------------------------------------------------------

    private static final class FormularioPago {

        private final Pago existente;
        private final ComboBox<OrdenTrabajo> orden = new ComboBox<>();
        private final ComboBox<MetodoPago> metodo = new ComboBox<>();
        private final TextField monto = new TextField();
        private final DatePicker fecha = new DatePicker(LocalDate.now());
        private final ComboBox<String> estado = new ComboBox<>();

        private FormularioPago(List<OrdenTrabajo> ordenes,
                               List<MetodoPago> metodos,
                               Pago existente) {
            this.existente = existente;

            orden.setItems(FXCollections.observableArrayList(ordenes));
            orden.setConverter(converterOrden());
            orden.setPromptText("Selecciona una orden");

            metodo.setItems(FXCollections.observableArrayList(metodos));
            metodo.setConverter(converterMetodo());
            metodo.setPromptText("Selecciona un método");

            monto.setPromptText("Ej. 15000");
            fecha.setPromptText("Fecha del pago");

            estado.setItems(FXCollections.observableArrayList("Pagado", "Pendiente"));
            estado.setValue("Pagado");

            orden.valueProperty().addListener((observable, anterior, seleccionada) -> {
                if (existente == null && seleccionada != null
                        && (monto.getText() == null || monto.getText().isBlank())
                        && seleccionada.getCostoEstimado() != null) {
                    monto.setText(seleccionada.getCostoEstimado().toPlainString());
                }
            });

            if (existente != null) {
                orden.setValue(buscarOrden(ordenes, existente.getIdOrdenTrabajo()));
                orden.setDisable(true);
                metodo.setValue(buscarMetodo(metodos,
                        existente.getMetodoPago() == null
                                ? -1
                                : existente.getMetodoPago().getIdMetodoPago()));
                monto.setText(existente.getMontoAPagar() == null
                        ? ""
                        : existente.getMontoAPagar().toPlainString());
                fecha.setValue(existente.getFechaPago());
                estado.setValue(existente.isPagado() ? "Pagado" : "Pendiente");
            } else if (!metodo.getItems().isEmpty()) {
                metodo.getSelectionModel().selectFirst();
            }
        }

        private VBox contenido(String titulo, String subtitulo) {
            GridPane grid = crearGridFormulario();
            int fila = 0;
            grid.addRow(fila++, etiquetaFormulario("Orden:"), orden);
            grid.addRow(fila++, etiquetaFormulario("Método:"), metodo);
            grid.addRow(fila++, etiquetaFormulario("Monto:"), monto);
            grid.addRow(fila++, etiquetaFormulario("Fecha:"), fecha);
            grid.addRow(fila, etiquetaFormulario("Estado:"), estado);

            for (var control : List.of(orden, metodo, monto, fecha, estado)) {
                control.getStyleClass().add("form-field");
                control.setMaxWidth(Double.MAX_VALUE);
                GridPane.setHgrow(control, Priority.ALWAYS);
            }

            VBox seccion = crearSeccionFormulario("Datos del ingreso", grid);
            return crearPopupFormulario(titulo, subtitulo, 560.0, 360.0, seccion);
        }

        private String validar() {
            if (orden.getValue() == null) {
                return "Selecciona una orden.";
            }
            if (metodo.getValue() == null) {
                return "Selecciona un método de pago.";
            }
            try {
                parsearMonto(monto.getText());
            } catch (IllegalArgumentException e) {
                return e.getMessage();
            }
            if (fecha.getValue() == null) {
                return "La fecha es obligatoria.";
            }
            if (estado.getValue() == null) {
                return "Selecciona el estado del pago.";
            }
            return null;
        }

        private Pago construir() {
            Pago pago = new Pago();
            if (existente != null) {
                pago.setIdPago(existente.getIdPago());
                pago.setCodigoPago(existente.getCodigoPago());
            }
            pago.setIdOrdenTrabajo(orden.getValue().getIdOrdenTrabajo());
            pago.setMetodoPago(metodo.getValue());
            pago.setMontoAPagar(parsearMonto(monto.getText()));
            pago.setFechaPago(fecha.getValue());
            pago.setPagado("Pagado".equals(estado.getValue()));
            return pago;
        }
    }

    private static final class FormularioGasto {

        private final Gasto existente;
        private final TextField concepto = new TextField();
        private final TextField monto = new TextField();
        private final DatePicker fecha = new DatePicker(LocalDate.now());
        private final ComboBox<CategoriaGasto> categoria = new ComboBox<>();
        private final TextArea descripcion = new TextArea();

        private FormularioGasto(List<CategoriaGasto> categorias,
                                Gasto existente) {
            this.existente = existente;

            concepto.setPromptText("Concepto del gasto");
            monto.setPromptText("Ej. 15000");
            fecha.setPromptText("Fecha del gasto");

            categoria.setItems(FXCollections.observableArrayList(categorias));
            categoria.setConverter(converterCategoria());
            categoria.setPromptText("Sin categoría");

            descripcion.setPromptText("Descripción (opcional)");
            descripcion.setPrefRowCount(3);
            descripcion.setPrefHeight(70.0);
            descripcion.setWrapText(true);

            if (existente != null) {
                concepto.setText(existente.getConcepto());
                monto.setText(existente.getMonto() == null
                        ? ""
                        : existente.getMonto().toPlainString());
                fecha.setValue(existente.getFecha());
                if (existente.getIdCategoriaGasto() != null) {
                    categoria.setValue(buscarCategoria(categorias,
                            existente.getIdCategoriaGasto()));
                }
                descripcion.setText(existente.getDescripcion());
            }
        }

        private VBox contenido(String titulo, String subtitulo) {
            GridPane grid = crearGridFormulario();
            int fila = 0;
            grid.addRow(fila++, etiquetaFormulario("Concepto:"), concepto);
            grid.addRow(fila++, etiquetaFormulario("Monto:"), monto);
            grid.addRow(fila++, etiquetaFormulario("Fecha:"), fecha);
            grid.addRow(fila++, etiquetaFormulario("Categoría:"), categoria);
            grid.addRow(fila, etiquetaFormulario("Descripción:"), descripcion);

            for (var control : List.of(concepto, monto, fecha, categoria,
                    descripcion)) {
                control.getStyleClass().add("form-field");
                control.setMaxWidth(Double.MAX_VALUE);
                GridPane.setHgrow(control, Priority.ALWAYS);
            }

            VBox seccion = crearSeccionFormulario("Datos del gasto", grid);
            return crearPopupFormulario(titulo, subtitulo, 520.0, 380.0, seccion);
        }

        private String validar() {
            if (concepto.getText() == null || concepto.getText().isBlank()) {
                return "El concepto es obligatorio.";
            }
            if (concepto.getText().trim().length() > 150) {
                return "El concepto supera los 150 caracteres.";
            }
            try {
                parsearMonto(monto.getText());
            } catch (IllegalArgumentException e) {
                return e.getMessage();
            }
            if (fecha.getValue() == null) {
                return "La fecha es obligatoria.";
            }
            return null;
        }

        private Gasto construir() {
            Gasto gasto = new Gasto();
            if (existente != null) {
                gasto.setIdGasto(existente.getIdGasto());
            }
            gasto.setConcepto(concepto.getText().trim());
            gasto.setMonto(parsearMonto(monto.getText()));
            gasto.setFecha(fecha.getValue());
            gasto.setIdCategoriaGasto(categoria.getValue() == null
                    ? null
                    : categoria.getValue().getIdCategoriaGasto());
            gasto.setDescripcion(descripcion.getText() == null
                    || descripcion.getText().isBlank()
                    ? null
                    : descripcion.getText().trim());
            return gasto;
        }
    }

    // ---------------------------------------------------------------------
    // Utilidades
    // ---------------------------------------------------------------------

    private static OrdenTrabajo buscarOrden(List<OrdenTrabajo> ordenes, long idOrden) {
        for (OrdenTrabajo orden : ordenes) {
            if (orden.getIdOrdenTrabajo() == idOrden) {
                return orden;
            }
        }
        return null;
    }

    private static MetodoPago buscarMetodo(List<MetodoPago> metodos, long idMetodo) {
        for (MetodoPago metodo : metodos) {
            if (metodo.getIdMetodoPago() == idMetodo) {
                return metodo;
            }
        }
        return null;
    }

    private static CategoriaGasto buscarCategoria(List<CategoriaGasto> categorias,
                                                  long idCategoria) {
        for (CategoriaGasto categoria : categorias) {
            if (categoria.getIdCategoriaGasto() == idCategoria) {
                return categoria;
            }
        }
        return null;
    }

    private static StringConverter<OrdenTrabajo> converterOrden() {
        return new StringConverter<>() {
            @Override
            public String toString(OrdenTrabajo orden) {
                return textoOrden(orden);
            }

            @Override
            public OrdenTrabajo fromString(String texto) {
                return null;
            }
        };
    }

    private static StringConverter<MetodoPago> converterMetodo() {
        return new StringConverter<>() {
            @Override
            public String toString(MetodoPago metodo) {
                return metodo == null ? "" : valorOTexto(metodo.getNombreMetodo(), "");
            }

            @Override
            public MetodoPago fromString(String texto) {
                return null;
            }
        };
    }

    private static StringConverter<CategoriaGasto> converterCategoria() {
        return new StringConverter<>() {
            @Override
            public String toString(CategoriaGasto categoria) {
                return categoria == null ? "" : valorOTexto(categoria.getNombre(), "");
            }

            @Override
            public CategoriaGasto fromString(String texto) {
                return null;
            }
        };
    }

    private static String textoOrden(OrdenTrabajo orden) {
        if (orden == null) {
            return "";
        }

        return "#" + orden.getIdOrdenTrabajo()
                + " · " + valorOTexto(orden.getPatenteVehiculo(), "—")
                + " · " + valorOTexto(orden.getNombreServicio(), "Sin servicio")
                + " · " + valorOTexto(orden.getNombreCliente(), "Sin cliente");
    }

    private static String nombreMes(YearMonth mes) {
        String nombre = mes.getMonth().getDisplayName(TextStyle.FULL, LOCALE_ES);
        return capitalizar(nombre) + " " + mes.getYear();
    }

    private static String nombreMesCorto(YearMonth mes) {
        String nombre = mes.getMonth().getDisplayName(TextStyle.SHORT, LOCALE_ES);
        String anio = String.valueOf(mes.getYear());
        return capitalizar(nombre) + " " + anio.substring(anio.length() - 2);
    }

    private static String capitalizar(String texto) {
        if (texto == null || texto.isBlank()) {
            return "—";
        }
        String limpio = texto.trim();
        return Character.toUpperCase(limpio.charAt(0)) + limpio.substring(1);
    }

    private static String etiquetaCategoria(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return "Sin categoría";
        }

        String etiqueta = ETIQUETAS_CATEGORIA.get(
                codigo.trim().toLowerCase(Locale.ROOT));
        return etiqueta != null
                ? etiqueta
                : capitalizar(codigo.replace('_', ' '));
    }

    private static String formatearFecha(LocalDate fecha) {
        return fecha == null ? "—" : FORMATO_FECHA.format(fecha);
    }

    private static String formatearMoneda(BigDecimal monto) {
        if (monto == null) {
            return "—";
        }
        return NumberFormat.getCurrencyInstance(LOCALE_ES).format(monto);
    }

    private static String valorOTexto(String valor, String defecto) {
        return valor == null || valor.isBlank() ? defecto : valor;
    }

    private static BigDecimal parsearMonto(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("El monto es obligatorio.");
        }

        String limpio = texto.trim().replace("$", "").replace(" ", "");
        if (limpio.matches("\\d{1,3}(\\.\\d{3})+")) {
            limpio = limpio.replace(".", "");
        } else if (limpio.contains(",") && limpio.contains(".")) {
            limpio = limpio.replace(".", "").replace(",", ".");
        } else if (limpio.contains(",")) {
            limpio = limpio.replace(",", ".");
        }

        try {
            BigDecimal monto = new BigDecimal(limpio);
            if (monto.signum() < 0) {
                throw new IllegalArgumentException("El monto no puede ser negativo.");
            }
            return monto;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El monto debe ser un número válido.");
        }
    }

    // ---------------------------------------------------------------------
    // Estructura visual compartida de los diálogos de formulario
    // ---------------------------------------------------------------------

    private static VBox crearPopupFormulario(String titulo, String subtitulo,
            double ancho, double altoViewport, VBox... secciones) {
        Label lblTitulo = new Label(titulo);
        lblTitulo.getStyleClass().add("page-title");

        Label lblSubtitulo = new Label(subtitulo);
        lblSubtitulo.getStyleClass().add("text-muted-sm");
        lblSubtitulo.setWrapText(true);

        VBox cabecera = new VBox(2.0, lblTitulo, lblSubtitulo);

        VBox contenido = new VBox(12.0, secciones);
        ScrollPane scroll = new ScrollPane(contenido);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        // Mantiene visible la barra de botones del diálogo.
        scroll.setPrefViewportHeight(altoViewport);
        scroll.setMaxHeight(Double.MAX_VALUE);
        scroll.getStyleClass().add("view-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox popup = new VBox(12.0, cabecera, scroll);
        popup.getStyleClass().add("form-popup");
        popup.setPrefWidth(ancho);
        return popup;
    }

    private static VBox crearSeccionFormulario(String titulo, Node contenido) {
        Label lblTitulo = new Label(titulo);
        lblTitulo.getStyleClass().add("card-title");

        VBox seccion = new VBox(10.0, lblTitulo, contenido);
        seccion.getStyleClass().add("form-section");
        return seccion;
    }

    private static Label etiquetaFormulario(String texto) {
        Label etiqueta = new Label(texto);
        etiqueta.getStyleClass().add("form-label");
        return etiqueta;
    }

    private static GridPane crearGridFormulario() {
        GridPane grid = new GridPane();
        grid.setHgap(12.0);
        grid.setVgap(10.0);
        grid.setMaxWidth(Double.MAX_VALUE);

        ColumnConstraints etiquetas = new ColumnConstraints();
        etiquetas.setMinWidth(140.0);
        etiquetas.setPrefWidth(140.0);
        ColumnConstraints controles = new ColumnConstraints();
        controles.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(etiquetas, controles);
        return grid;
    }

    private static void aplicarEstiloDialogo(Dialog<?> dialogo) {
        dialogo.setHeaderText(null);

        DialogPane panel = dialogo.getDialogPane();
        panel.getStyleClass().add("form-dialog");

        var hoja = FinanzasController.class.getResource(
                "/styles/comun/vistas-formularios.css");
        if (hoja != null) {
            panel.getStylesheets().add(hoja.toExternalForm());
        }
    }

    private static void aplicarEstiloBotones(Dialog<ButtonType> dialogo,
            ButtonType principal, ButtonType cancelar) {
        Button botonPrincipal = (Button) dialogo.getDialogPane().lookupButton(principal);
        if (botonPrincipal != null) {
            botonPrincipal.getStyleClass().add("button-primary");
        }

        Button botonCancelar = (Button) dialogo.getDialogPane().lookupButton(cancelar);
        if (botonCancelar != null) {
            botonCancelar.getStyleClass().add("button-secondary");
        }
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    private record Periodo(LocalDate inicio, LocalDate fin,
                           LocalDate inicioAnterior, LocalDate finAnterior) {
    }

    private record TransaccionFinanciera(LocalDate fecha, String factura,
                                         String cliente, String concepto,
                                         BigDecimal monto, String metodo,
                                         String estado, Pago pago, Gasto gasto) {

        private boolean esPago() {
            return pago != null;
        }

        private boolean esGasto() {
            return gasto != null;
        }
    }
}
