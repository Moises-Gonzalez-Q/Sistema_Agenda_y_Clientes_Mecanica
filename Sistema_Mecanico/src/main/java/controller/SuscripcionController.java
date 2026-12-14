package controller;

import dao.SuscripcionJdbcDAO;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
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
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

public class SuscripcionController {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd 'de' MMMM, yyyy", Locale.forLanguageTag("es-CL"));
    private static final DateTimeFormatter FORMATO_FECHA_TABLA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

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
    private HBox hbPlanes;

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

        // La tabla pago_suscripcion no tiene columna de estado: cada fila es un
        // pago registrado, por lo que el estado se deriva de su fecha de pago.
        colEstado.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                dato.getValue().getFechaPago() == null ? "Pendiente" : "Pagado"));

        tvFacturas.setItems(FXCollections.observableArrayList());
    }

    private void configurarAcciones() {
        btnPagarSuscripcion.setOnAction(event -> pagarSuscripcion());
        btnActualizarPlan.setOnAction(event -> accionPendiente("Actualizar Plan"));
        btnCambiarMetodoPago.setOnAction(event -> accionPendiente("Cambiar Método de Pago"));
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
        aplicarEstiloEstadoSuscripcion(vigente);

        lblPlanActual.setText("Plan Actual: " + nombrePlan);
        String precioPlan = plan == null || plan.getPrecio() == null
                ? ""
                : " (" + formatearMonto(plan) + " / " + plan.getDuracionDias()
                    + (plan.getDuracionDias() == 1 ? " día)" : " días)");
        lblProximoPago.setText(vigente
                ? "Próximo Pago: " + formatearFecha(suscripcion.getFechaFin()) + precioPlan
                : "Suscripción vencida el " + formatearFecha(suscripcion.getFechaFin()));

        PagoSuscripcion ultimoPago = suscripcion.getUltimoPago();
        lblMetodoPago.setText("Método de Pago: " + (ultimoPago == null
                || ultimoPago.getMetodoPago() == null
                ? "Sin pagos registrados"
                : ultimoPago.getMetodoPago().getNombreMetodo()));

        lblDiasRestantes.setText("Días restantes: " + diasRestantes(suscripcion));
        lblMetricas.setText("Usuarios: " + contarUsuariosActual()
                + "  |  Facturas este mes: " + contarFacturasMes());

        double progreso = progreso(suscripcion);
        piSuscripcion.setProgress(progreso);
        pbSuscripcion.setProgress(progreso);

        btnPagarSuscripcion.setVisible(!vigente);
        btnPagarSuscripcion.setManaged(!vigente);

        mostrarPlanes(plan);

        tvFacturas.setItems(FXCollections.observableArrayList(
                suscripcionDAO.listarPagosPorEmpresa(suscripcion.getIdEmpresa())));
    }

    private void mostrarSinSuscripcion() {
        suscripcionActual = null;

        lblEstadoSuscripcion.setText("Estado: SIN SUSCRIPCIÓN");
        aplicarEstiloEstadoSuscripcion(false);
        lblPlanActual.setText("Plan Actual: —");
        lblProximoPago.setText("Próximo Pago: —");
        lblMetodoPago.setText("Método de Pago: —");
        lblDiasRestantes.setText("Días restantes: —");
        lblMetricas.setText("Usuarios: " + contarUsuariosActual()
                + "  |  Facturas este mes: 0");

        piSuscripcion.setProgress(0);
        pbSuscripcion.setProgress(0);

        btnPagarSuscripcion.setVisible(true);
        btnPagarSuscripcion.setManaged(true);

        mostrarPlanes(null);
        tvFacturas.setItems(FXCollections.observableArrayList());
    }

    /**
     * Construye las tarjetas de plan con los datos de {@code plan_suscripcion}.
     * Las características comerciales no existen en la base y no se inventan.
     */
    private void mostrarPlanes(PlanSuscripcion planActual) {
        hbPlanes.getChildren().clear();

        List<PlanSuscripcion> planes;
        try {
            planes = suscripcionDAO.listarPlanes();
        } catch (RuntimeException e) {
            Label error = new Label("No se pudieron cargar los planes.");
            error.getStyleClass().add("subscription-hero-text");
            hbPlanes.getChildren().add(error);
            return;
        }

        if (planes.isEmpty()) {
            Label vacio = new Label("No hay planes configurados en la base de datos.");
            vacio.getStyleClass().add("subscription-hero-text");
            hbPlanes.getChildren().add(vacio);
            return;
        }

        for (PlanSuscripcion plan : planes) {
            boolean esActual = planActual != null && plan.getIdPlan() == planActual.getIdPlan();

            VBox tarjeta = new VBox(6);
            tarjeta.getStyleClass().add(esActual
                    ? "subscription-plan-card-active"
                    : "card");
            HBox.setHgrow(tarjeta, Priority.ALWAYS);

            HBox cabecera = new HBox(8);
            cabecera.setAlignment(Pos.CENTER_LEFT);

            Label nombre = new Label(plan.getNombrePlan());
            nombre.getStyleClass().add("subscription-plan-title");

            Region separadorCabecera = new Region();
            HBox.setHgrow(separadorCabecera, Priority.ALWAYS);

            cabecera.getChildren().addAll(nombre, separadorCabecera);

            if (esActual) {
                Label actual = new Label("TU PLAN ACTUAL");
                actual.getStyleClass().add("subscription-plan-badge");
                cabecera.getChildren().add(actual);
            }

            Label descripcion = new Label(plan.getDescripcion() == null
                    ? "" : plan.getDescripcion());
            descripcion.getStyleClass().add("subscription-plan-feature");
            descripcion.setWrapText(true);

            Region separadorVertical = new Region();
            VBox.setVgrow(separadorVertical, Priority.ALWAYS);

            Label precio = new Label(formatearMonto(plan));
            precio.getStyleClass().add("subscription-plan-price");

            Label duracion = new Label(" / " + plan.getDuracionDias()
                    + (plan.getDuracionDias() == 1 ? " día" : " días"));
            duracion.getStyleClass().add("subscription-plan-period");

            HBox filaPrecio = new HBox(2, precio, duracion);
            filaPrecio.setAlignment(Pos.BASELINE_LEFT);

            tarjeta.getChildren().addAll(cabecera, descripcion, separadorVertical, filaPrecio);
            hbPlanes.getChildren().add(tarjeta);
        }
    }

    private String diasRestantes(Suscripcion suscripcion) {
        if (suscripcion == null || suscripcion.getFechaFin() == null) {
            return "—";
        }
        long dias = ChronoUnit.DAYS.between(LocalDate.now(), suscripcion.getFechaFin());
        return String.valueOf(Math.max(dias, 0));
    }

    private double progreso(Suscripcion suscripcion) {
        if (suscripcion == null
                || suscripcion.getFechaInicio() == null
                || suscripcion.getFechaFin() == null) {
            return 0;
        }

        long total = ChronoUnit.DAYS.between(
                suscripcion.getFechaInicio(), suscripcion.getFechaFin());
        if (total <= 0) {
            return suscripcion.estaVigente() ? 1 : 0;
        }

        long transcurrido = ChronoUnit.DAYS.between(
                suscripcion.getFechaInicio(), LocalDate.now());
        double valor = (double) transcurrido / total;
        return Math.max(0, Math.min(1, valor));
    }

    private String contarUsuariosActual() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            return "—";
        }
        try {
            return String.valueOf(
                    suscripcionDAO.contarUsuariosEmpresa(sesion.getIdEmpresa()));
        } catch (RuntimeException e) {
            return "—";
        }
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
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al registrar el pago",
                    "No se pudo registrar el pago de la suscripción.");
            e.printStackTrace();
        }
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

    private void aplicarEstiloEstadoSuscripcion(boolean activa) {
        lblEstadoSuscripcion.getStyleClass().removeAll(
                "subscription-status-active", "subscription-status-expired");
        lblEstadoSuscripcion.getStyleClass().add(activa
                ? "subscription-status-active"
                : "subscription-status-expired");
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
