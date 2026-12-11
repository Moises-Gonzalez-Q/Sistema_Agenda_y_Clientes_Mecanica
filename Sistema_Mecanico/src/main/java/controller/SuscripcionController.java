package controller;

import dao.SuscripcionJdbcDAO;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import model.login.EstadoEmpresaSesion;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.mainmodels.EstadoSuscripcion;
import model.mainmodels.PagoSuscripcion;
import model.mainmodels.PlanSuscripcion;
import model.mainmodels.Suscripcion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class SuscripcionController {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd 'de' MMMM, yyyy", Locale.forLanguageTag("es-CL"));
    private static final DateTimeFormatter FORMATO_FECHA_TABLA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_FECHA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final SuscripcionJdbcDAO suscripcionDAO = new SuscripcionJdbcDAO();
    private Suscripcion suscripcionActual;

    @FXML
    private Label lblEstadoSuscripcion;

    @FXML
    private Label lblPlanActual;

    @FXML
    private Label lblProximoPago;

    @FXML
    private Label lblMetodoPago;

    @FXML
    private Label lblDiasRestantes;

    @FXML
    private Label lblMetricas;

    @FXML
    private Label lblBadgePlanActual;

    @FXML
    private ProgressIndicator piSuscripcion;

    @FXML
    private ProgressBar pbSuscripcion;

    @FXML
    private Button btnPagarSuscripcion;

    @FXML
    private Button btnActualizarPlan;

    @FXML
    private Button btnCambiarMetodoPago;

    @FXML
    private Button btnDescargarFacturas;

    @FXML
    private TableView<PagoSuscripcion> tvFacturas;

    @FXML
    private TableColumn<PagoSuscripcion, String> colFecha;

    @FXML
    private TableColumn<PagoSuscripcion, Long> colFactura;

    @FXML
    private TableColumn<PagoSuscripcion, String> colPlan;

    @FXML
    private TableColumn<PagoSuscripcion, BigDecimal> colMonto;

    @FXML
    private TableColumn<PagoSuscripcion, String> colEstado;

    @FXML
    private TableColumn<PagoSuscripcion, String> colAcciones;

    @FXML
    public void initialize() {
        configurarTabla();
        configurarAcciones();
        cargarSuscripcion();
    }

    private void configurarTabla() {
        colFecha.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                dato.getValue().getFechaPago() == null
                        ? "—"
                        : FORMATO_FECHA_TABLA.format(dato.getValue().getFechaPago())));

        colFactura.setCellValueFactory(new PropertyValueFactory<>("idPagoSuscripcion"));
        colPlan.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                dato.getValue().getNombrePlan() == null ? "—" : dato.getValue().getNombrePlan()));
        colMonto.setCellValueFactory(new PropertyValueFactory<>("monto"));
        colEstado.setCellValueFactory(dato -> new ReadOnlyStringWrapper("Pagado"));
        colAcciones.setCellValueFactory(dato -> new ReadOnlyStringWrapper("Descargar PDF"));

        tvFacturas.setItems(FXCollections.observableArrayList());
    }

    private void configurarAcciones() {
        btnPagarSuscripcion.setOnAction(event -> pagarSuscripcion());
        btnActualizarPlan.setOnAction(event -> accionPendiente("Actualizar Plan"));
        btnCambiarMetodoPago.setOnAction(event -> accionPendiente("Cambiar Método de Pago"));
        btnDescargarFacturas.setOnAction(event -> accionPendiente("Descargar Facturas"));
    }

    private void cargarSuscripcion() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();

        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            mostrarSinSuscripcion();
            return;
        }

        try {
            sincronizarSesionActual();
            suscripcionActual = suscripcionDAO.buscarUltimaPorEmpresa(sesion.getIdEmpresa());

            if (suscripcionActual == null) {
                mostrarSinSuscripcion();
            } else {
                mostrarSuscripcion(suscripcionActual);
            }

        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar la suscripción",
                    "No se pudo cargar la información de la suscripción.");
            e.printStackTrace();
            mostrarSinSuscripcion();
        }
    }

    /**
     * Sincroniza el estado de la suscripción de la empresa de la sesión y refresca
     * el objeto SesionUsuario con los datos reales de la base de datos.
     */
    private void sincronizarSesionActual() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            return;
        }

        EstadoEmpresaSesion estado =
                suscripcionDAO.sincronizarEstadoEmpresa(sesion.getIdEmpresa());
        GestorSesion.refrescarSesion(estado);
    }

    private void mostrarSuscripcion(Suscripcion suscripcion) {
        PlanSuscripcion plan = suscripcion.getPlan();
        EstadoSuscripcion estado = suscripcion.getEstado();

        String nombreEstado = estado == null ? "—" : estado.getNombreEstado();
        String nombrePlan = plan == null ? "—" : plan.getNombrePlan();
        boolean vigente = suscripcion.estaVigente();
        String estadoTexto = vigente ? nombreEstado.toUpperCase() : "VENCIDA";

        lblEstadoSuscripcion.setText("Estado: " + estadoTexto + " - " + nombrePlan);
        lblEstadoSuscripcion.setStyle(estiloEstado(vigente));

        lblPlanActual.setText("Plan Actual: " + nombrePlan);
        lblProximoPago.setText(vigente
                ? "Próximo Pago: " + formatearFechaHora(suscripcion.getFechaHoraFin())
                : "Suscripción vencida el " + formatearFechaHora(suscripcion.getFechaHoraFin()));

        PagoSuscripcion ultimoPago = suscripcion.getUltimoPago();
        lblMetodoPago.setText("Método de Pago: " + (ultimoPago == null
                || ultimoPago.getMetodoPago() == null
                ? "Sin pagos registrados"
                : ultimoPago.getMetodoPago().getNombreMetodo()));

        lblDiasRestantes.setText("Tiempo restante: " + suscripcion.getMinutosRestantes() + " min");
        lblMetricas.setText("Usuarios: —  |  Sucursales: —  |  Facturas este mes: "
                + contarFacturasMes());

        double progreso = vigente ? suscripcion.getProgresoPeriodo() : 1.0;
        piSuscripcion.setProgress(progreso);
        pbSuscripcion.setProgress(progreso);

        boolean planPremium = nombrePlan.toLowerCase().contains("premium");
        lblBadgePlanActual.setVisible(planPremium);
        lblBadgePlanActual.setManaged(planPremium);

        btnPagarSuscripcion.setVisible(!vigente);
        btnPagarSuscripcion.setManaged(!vigente);

        tvFacturas.setItems(FXCollections.observableArrayList(
                suscripcionDAO.listarPagosPorEmpresa(suscripcion.getIdEmpresa())));
    }

    private void mostrarSinSuscripcion() {
        suscripcionActual = null;

        lblEstadoSuscripcion.setText("Estado: SIN SUSCRIPCIÓN");
        lblEstadoSuscripcion.setStyle(estiloEstado(false));
        lblPlanActual.setText("Plan Actual: —");
        lblProximoPago.setText("Próximo Pago: —");
        lblMetodoPago.setText("Método de Pago: —");
        lblDiasRestantes.setText("Días restantes: —");
        lblMetricas.setText("Usuarios: —  |  Sucursales: —  |  Facturas este mes: 0");

        piSuscripcion.setProgress(0);
        pbSuscripcion.setProgress(0);

        lblBadgePlanActual.setVisible(false);
        lblBadgePlanActual.setManaged(false);

        btnPagarSuscripcion.setVisible(true);
        btnPagarSuscripcion.setManaged(true);

        tvFacturas.setItems(FXCollections.observableArrayList());
    }

    private long contarFacturasMes() {
        if (suscripcionActual == null) return 0;
        YearMonth mesActual = YearMonth.now();
        return suscripcionDAO.listarPagosPorEmpresa(suscripcionActual.getIdEmpresa()).stream()
                .filter(pago -> pago.getFechaPago() != null
                        && YearMonth.from(pago.getFechaPago()).equals(mesActual))
                .count();
    }

    private void pagarSuscripcion() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        try {
            long id = suscripcionDAO.pagarSuscripcionPrueba(sesion.getIdEmpresa());
            mostrarAlerta(Alert.AlertType.INFORMATION, "Pago registrado",
                    "La suscripción de prueba quedó activa. ID: " + id);
            cargarSuscripcion();
            MainStageController.refrescarBarraSuscripcion();
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al registrar el pago",
                    "No se pudo registrar el pago de la suscripción.");
            e.printStackTrace();
        }
    }

    private String formatearFechaHora(java.time.OffsetDateTime fecha) {
        return fecha == null ? "—" : FORMATO_FECHA_HORA.format(fecha);
    }

    private String formatearMonto(PlanSuscripcion plan) {
        if (plan == null || plan.getPrecio() == null) {
            return "—";
        }

        String moneda = plan.getMoneda() == null ? "" : plan.getMoneda().trim();
        String simbolo = "CLP".equalsIgnoreCase(moneda) || moneda.isEmpty()
                ? "$"
                : moneda + " ";
        String valor = String.format(Locale.forLanguageTag("es-CL"), "%,.2f", plan.getPrecio());
        return simbolo + valor;
    }

    private String formatearFecha(LocalDate fecha) {
        return fecha == null ? "—" : FORMATO_FECHA.format(fecha);
    }

    private String estiloEstado(boolean activa) {
        if (activa) {
            return "-fx-background-color: #e6f7ec; -fx-text-fill: #1f8a4c; "
                    + "-fx-background-radius: 8; -fx-padding: 6 12 6 12; "
                    + "-fx-font-size: 12px; -fx-font-weight: bold;";
        }
        return "-fx-background-color: #fff4e5; -fx-text-fill: #b76e00; "
                + "-fx-background-radius: 8; -fx-padding: 6 12 6 12; "
                + "-fx-font-size: 12px; -fx-font-weight: bold;";
    }

    private void accionPendiente(String accion) {
        String plan = suscripcionActual == null || suscripcionActual.getPlan() == null
                ? "sin plan"
                : suscripcionActual.getPlan().getNombrePlan();

        mostrarAlerta(Alert.AlertType.INFORMATION, "Acción pendiente",
                accion + " se implementará en el siguiente sprint.\nPlan actual: " + plan);
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
