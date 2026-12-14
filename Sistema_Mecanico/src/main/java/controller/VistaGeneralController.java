package controller;

import dao.VistaGeneralJdbcDAO;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.mainmodels.Agenda;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Controller de la vista general del panel principal.
 *
 * <p>Los indicadores y las próximas citas se consultan desde la base de datos
 * con {@link VistaGeneralJdbcDAO}, siempre filtrados por la empresa de la
 * sesión. Lo que no existe en la base (por ejemplo sucursales) no se inventa.</p>
 */
public class VistaGeneralController {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("HH:mm");
    private static final Locale LOCALE_ES = Locale.forLanguageTag("es-CL");

    private static final String TITULO_PENDIENTE = "Acción pendiente";
    private static final String MENSAJE_PENDIENTE =
            "Esta acción se habilitará en una próxima etapa del sistema.";

    private final VistaGeneralJdbcDAO vistaGeneralDAO = new VistaGeneralJdbcDAO();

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
    private HBox vbCita1;

    @FXML
    private Label lblCita1Titulo;

    @FXML
    private Label lblCita1Sub;

    @FXML
    private Label lblCita1Estado;

    @FXML
    private HBox vbCita2;

    @FXML
    private Label lblCita2Titulo;

    @FXML
    private Label lblCita2Sub;

    @FXML
    private Label lblCita2Estado;

    @FXML
    private HBox vbCita3;

    @FXML
    private Label lblCita3Titulo;

    @FXML
    private Label lblCita3Sub;

    @FXML
    private Label lblCita3Estado;

    @FXML
    private Label lblSinCitas;

    @FXML
    private void initialize() {
        configurarGrafico();
        configurarTabla();
        configurarAcciones();
        cargarDatos();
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

    private void cargarDatos() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();

        if (sesion == null) {
            mostrarSinDatos();
            return;
        }

        try {
            long idEmpresa = sesion.getIdEmpresa();

            lblUsuarioGeneral.setText(sesion.getNombreUsuario());
            lblClientesActivos.setText(String.valueOf(
                    vistaGeneralDAO.contarClientesActivos(idEmpresa)));
            lblVehiculosTaller.setText(String.valueOf(
                    vistaGeneralDAO.contarVehiculosEnTaller(idEmpresa)));
            lblServiciosHoy.setText(String.valueOf(
                    vistaGeneralDAO.contarServiciosHoy(idEmpresa)));
            lblIngresosMes.setText(formatearMoneda(
                    vistaGeneralDAO.sumarIngresosMes(idEmpresa)));

            cargarCitas(vistaGeneralDAO.listarProximasCitas(idEmpresa, 3));
        } catch (RuntimeException e) {
            mostrarSinDatos();
        }
    }

    private void cargarCitas(List<Agenda> citas) {
        HBox[] cajas = {vbCita1, vbCita2, vbCita3};
        Label[] titulos = {lblCita1Titulo, lblCita2Titulo, lblCita3Titulo};
        Label[] subtitulos = {lblCita1Sub, lblCita2Sub, lblCita3Sub};
        Label[] estados = {lblCita1Estado, lblCita2Estado, lblCita3Estado};

        for (int i = 0; i < cajas.length; i++) {
            boolean hayCita = i < citas.size();
            cajas[i].setVisible(hayCita);
            cajas[i].setManaged(hayCita);

            if (!hayCita) {
                continue;
            }

            Agenda cita = citas.get(i);
            String fecha = cita.getFechaAgenda() == null
                    ? "—"
                    : FORMATO_FECHA.format(cita.getFechaAgenda());
            String hora = cita.getHoraAgenda() == null
                    ? "—"
                    : FORMATO_HORA.format(cita.getHoraAgenda());
            String cliente = valorOTexto(cita.getNombreCliente(), "Sin cliente");
            String patente = valorOTexto(cita.getPatenteVehiculo(), "Sin vehículo");
            String estado = cita.getEstado() == null
                    ? "—"
                    : valorOTexto(cita.getEstado().getNombreEstado(), "—");

            titulos[i].setText(fecha + " · " + hora);
            subtitulos[i].setText(cliente + " · " + patente);
            estados[i].setText(estado);
        }

        boolean sinCitas = citas.isEmpty();
        lblSinCitas.setVisible(sinCitas);
        lblSinCitas.setManaged(sinCitas);
    }

    private void mostrarSinDatos() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        lblUsuarioGeneral.setText(sesion == null ? "—" : sesion.getNombreUsuario());
        lblClientesActivos.setText("—");
        lblVehiculosTaller.setText("—");
        lblServiciosHoy.setText("—");
        lblIngresosMes.setText("—");

        for (HBox caja : List.of(vbCita1, vbCita2, vbCita3)) {
            caja.setVisible(false);
            caja.setManaged(false);
        }

        lblSinCitas.setVisible(true);
        lblSinCitas.setManaged(true);
    }

    private String formatearMoneda(BigDecimal monto) {
        if (monto == null) {
            return "—";
        }
        return NumberFormat.getCurrencyInstance(LOCALE_ES).format(monto);
    }

    private String valorOTexto(String valor, String defecto) {
        return valor == null || valor.isBlank() ? defecto : valor;
    }

    private void mostrarPendiente(String detalle) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle(TITULO_PENDIENTE);
        alerta.setHeaderText(TITULO_PENDIENTE);
        alerta.setContentText(detalle + "\n\n" + MENSAJE_PENDIENTE);
        alerta.showAndWait();
    }
}
