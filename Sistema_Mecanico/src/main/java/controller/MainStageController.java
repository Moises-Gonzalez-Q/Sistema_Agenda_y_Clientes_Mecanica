package controller;

import dao.SuscripcionJdbcDAO;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import model.login.EstadoEmpresaSesion;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.mainmodels.PlanSuscripcion;
import model.mainmodels.Suscripcion;

import java.io.IOException;
import java.net.URL;
import java.util.Optional;
import javafx.util.Duration;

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

    private static MainStageController instancia;

    private final SuscripcionJdbcDAO suscripcionDAO = new SuscripcionJdbcDAO();
    private Timeline controlSuscripcion;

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
    private Label lblEmpresa;

    @FXML
    private Label lblUsuario;

    @FXML
    private Label lblEstado;

    @FXML
    private Label lblUsoSuscripcion;

    @FXML
    private ProgressBar pbUsoSuscripcion;

    @FXML
    private Label lblTiempoSuscripcion;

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

        instancia = this;
        sincronizarYRefrescarSesion();
        mostrarSesion(sesion);
        actualizarProgresoSuscripcion();
        iniciarControlSuscripcion();
        configurarCierreVentana();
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

    private void mostrarSesion(SesionUsuario sesion) {
        lblEmpresa.setText("Empresa: " + sesion.getNombreEmpresa());
        lblUsuario.setText("Usuario: " + sesion.getNombreUsuario());
        lblEstado.setText("Estado: " + textoEstado(sesion));
    }

    public static void refrescarBarraSuscripcion() {
        if (instancia != null) {
            Platform.runLater(instancia::actualizarProgresoSuscripcion);
        }
    }

    private void iniciarControlSuscripcion() {
        detenerTimeline();
        controlSuscripcion = new Timeline(new KeyFrame(Duration.seconds(60), event -> {
            sincronizarYRefrescarSesion();
            actualizarProgresoSuscripcion();
        }));
        controlSuscripcion.setCycleCount(Animation.INDEFINITE);
        controlSuscripcion.play();
    }

    /**
     * Sincroniza el estado de la suscripción de la empresa de la sesión y refresca
     * el objeto SesionUsuario con los datos reales de la base de datos.
     */
    private void sincronizarYRefrescarSesion() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            return;
        }

        try {
            EstadoEmpresaSesion estado =
                    suscripcionDAO.sincronizarEstadoEmpresa(sesion.getIdEmpresa());
            GestorSesion.refrescarSesion(estado);
        } catch (RuntimeException e) {
            // Un fallo de sincronización no debe romper la interfaz.
            e.printStackTrace();
        }
    }

    private void detenerTimeline() {
        if (controlSuscripcion != null) {
            controlSuscripcion.stop();
            controlSuscripcion = null;
        }
    }

    /**
     * Detiene el control periódico y libera la referencia estática del controller.
     * Se llama al cerrar sesión y al cerrar la ventana.
     */
    private void detenerControlSuscripcion() {
        detenerTimeline();
        instancia = null;
    }

    private void configurarCierreVentana() {
        Platform.runLater(() -> {
            if (vbMenuLateral.getScene() != null
                    && vbMenuLateral.getScene().getWindow() != null) {
                vbMenuLateral.getScene().getWindow()
                        .setOnCloseRequest(event -> detenerControlSuscripcion());
            }
        });
    }

    private void actualizarProgresoSuscripcion() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) return;

        try {
            Suscripcion suscripcion = suscripcionDAO.buscarUltimaPorEmpresa(sesion.getIdEmpresa());

            if (suscripcion == null) {
                lblUsoSuscripcion.setText("Suscripción: sin pago");
                pbUsoSuscripcion.setProgress(0);
                lblTiempoSuscripcion.setText("Realiza el pago para activar.");
                return;
            }

            PlanSuscripcion plan = suscripcion.getPlan();
            String nombrePlan = plan == null ? "—" : plan.getNombrePlan();

            if (suscripcion.estaVigente()) {
                lblUsoSuscripcion.setText("Suscripción: " + nombrePlan);
                pbUsoSuscripcion.setProgress(suscripcion.getProgresoPeriodo());
                lblTiempoSuscripcion.setText("Tiempo restante: "
                        + suscripcion.getMinutosRestantes() + " min");
                lblEstado.setText("Estado: Activa");
            } else {
                lblUsoSuscripcion.setText("Suscripción: " + nombrePlan + " (vencida)");
                pbUsoSuscripcion.setProgress(1);
                lblTiempoSuscripcion.setText("Renueva para reactivar.");
                lblEstado.setText("Estado: Impaga");
            }

        } catch (RuntimeException e) {
            e.printStackTrace();
        }
    }

    private String textoEstado(SesionUsuario sesion) {
        if (sesion.esEmpresaNueva()) {
            return "Nueva";
        }
        if (sesion.esEmpresaActiva()) {
            return "Activa";
        }
        if (sesion.esEmpresaImpaga()) {
            return "Impaga";
        }
        return "Desconocida";
    }

    private void cerrarSesion() {
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Cerrar sesión");
        confirmacion.setHeaderText("¿Deseas cerrar la sesión actual?");
        confirmacion.setContentText("Volverás a la pantalla de inicio de sesión.");

        Optional<ButtonType> resultado = confirmacion.showAndWait();

        if (resultado.isPresent() && resultado.get() == ButtonType.OK) {
            detenerControlSuscripcion();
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
