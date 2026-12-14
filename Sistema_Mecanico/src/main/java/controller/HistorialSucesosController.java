package controller;

import dao.HistorialSucesosJdbcDAO;
import javafx.animation.PauseTransition;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.stage.FileChooser;
import javafx.util.Duration;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.mainmodels.EventoHistorial;
import model.mainmodels.NivelEvento;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Controller de la vista de Historial de Sucesos y Auditoría.
 *
 * <p>Consulta los eventos existentes en {@code evento_historial} mediante
 * {@link HistorialSucesosJdbcDAO}. La vista muestra los datos que el esquema
 * actual sí respalda: fecha/hora, nivel, usuario, acción, entidad afectada,
 * ID afectado y detalle. No muestra IP ni User-Agent porque no existen como
 * columnas en la tabla.</p>
 */
public class HistorialSucesosController {

    private static final DateTimeFormatter FORMATO_FECHA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    .withResolverStyle(ResolverStyle.STRICT);
    private static final Duration ESPERA_FILTRO = Duration.millis(350.0);

    private static final String ENTIDAD_CLIENTE = "CLIENTE";
    private static final String ENTIDAD_VEHICULO = "VEHICULO";
    private static final String ENTIDAD_SERVICIO = "SERVICIO";
    private static final String ENTIDAD_ORDEN_TRABAJO = "ORDEN_TRABAJO";
    private static final String ENTIDAD_AGENDA = "AGENDA";
    private static final String ENTIDAD_EMPLEADO = "EMPLEADO";
    private static final String ENTIDAD_TURNO = "TURNO";
    private static final String ENTIDAD_PAGO = "PAGO";
    private static final String ENTIDAD_GASTO = "GASTO";
    private static final String ENTIDAD_USUARIO = "USUARIO";
    private static final String ENTIDAD_SUSCRIPCION = "SUSCRIPCION";
    private static final String ENTIDAD_EMPRESA = "EMPRESA";

    private final HistorialSucesosJdbcDAO historialDAO = new HistorialSucesosJdbcDAO();
    private final ObservableList<EventoHistorial> eventos =
            FXCollections.observableArrayList();
    private final ToggleGroup grupoNiveles = new ToggleGroup();
    private final ToggleGroup grupoCategorias = new ToggleGroup();
    private final PauseTransition esperaFiltro =
            new PauseTransition(ESPERA_FILTRO);

    private EventoHistorial eventoSeleccionado;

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
    private ToggleButton tbAgenda;

    @FXML
    private ToggleButton tbPersonal;

    @FXML
    private ToggleButton tbSuscripcion;

    @FXML
    private TableView<EventoHistorial> tvHistorial;

    @FXML
    private TableColumn<EventoHistorial, String> colTimestamp;

    @FXML
    private TableColumn<EventoHistorial, String> colNivel;

    @FXML
    private TableColumn<EventoHistorial, String> colUsuario;

    @FXML
    private TableColumn<EventoHistorial, String> colModulo;

    @FXML
    private TableColumn<EventoHistorial, String> colDescripcion;

    @FXML
    private TableColumn<EventoHistorial, String> colAccion;

    @FXML
    private Label lblDetalleFecha;

    @FXML
    private Label lblDetalleUsuario;

    @FXML
    private Label lblDetalleAccion;

    @FXML
    private Label lblDetalleNivel;

    @FXML
    private Label lblDetalleMensaje;

    @FXML
    private Label lblDetalleDatoAfectado;

    @FXML
    private Label lblDetalleIdAfectado;

    @FXML
    private Hyperlink hlVerRegistroCompleto;

    @FXML
    private void initialize() {
        configurarFiltrosNivel();
        configurarFiltrosCategoria();
        configurarTabla();
        configurarAcciones();
        configurarEsperaFiltros();
        limpiarDetalle();
        cargarEventos(false);
    }

    // ---------------------------------------------------------------------
    // Configuración
    // ---------------------------------------------------------------------

    private void configurarFiltrosNivel() {
        tbTodos.setToggleGroup(grupoNiveles);
        tbInfo.setToggleGroup(grupoNiveles);
        tbAdvertencia.setToggleGroup(grupoNiveles);
        tbError.setToggleGroup(grupoNiveles);
        tbExito.setToggleGroup(grupoNiveles);

        grupoNiveles.selectedToggleProperty().addListener(
                (observable, anterior, actual) -> {
                    if (actual == null && anterior != null) {
                        grupoNiveles.selectToggle(anterior);
                        return;
                    }
                    programarFiltro();
                });

        grupoNiveles.selectToggle(tbTodos);
    }

    private void configurarFiltrosCategoria() {
        tbClientes.setToggleGroup(grupoCategorias);
        tbVehiculos.setToggleGroup(grupoCategorias);
        tbFacturacion.setToggleGroup(grupoCategorias);
        tbAutenticacion.setToggleGroup(grupoCategorias);
        tbServicios.setToggleGroup(grupoCategorias);
        tbAgenda.setToggleGroup(grupoCategorias);
        tbPersonal.setToggleGroup(grupoCategorias);
        tbSuscripcion.setToggleGroup(grupoCategorias);

        grupoCategorias.selectedToggleProperty().addListener(
                (observable, anterior, actual) -> programarFiltro());
    }

    private void configurarTabla() {
        colTimestamp.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(
                        formatearFechaHora(dato.getValue().getFechaHora())));
        colNivel.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(
                        valorOTexto(dato.getValue().getNivel(), "—")));
        colUsuario.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(
                        valorOTexto(dato.getValue().getNombreUsuario(), "—")));
        colModulo.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(
                        formatearEntidad(dato.getValue().getEntidad())));
        colDescripcion.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(
                        valorOTexto(dato.getValue().getDetalle(), "—")));
        colAccion.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(
                        formatearAccion(dato.getValue().getNombreAccion())));

        tvHistorial.setItems(eventos);
        tvHistorial.getSelectionModel().selectedItemProperty().addListener(
                (observable, anterior, seleccionado) -> {
                    eventoSeleccionado = seleccionado;
                    actualizarDetalle();
                });
    }

    private void configurarAcciones() {
        btnExportarLog.setOnAction(evento -> exportarCsv());
        btnLimpiarFiltros.setOnAction(evento -> limpiarFiltros());
        hlVerRegistroCompleto.setOnAction(evento -> verRegistroCompleto());
    }

    private void configurarEsperaFiltros() {
        esperaFiltro.setOnFinished(evento -> cargarEventos(false));

        tfFiltroSucesos.textProperty().addListener(
                (observable, anterior, actual) -> programarFiltro());
        tfRangoFechas.textProperty().addListener(
                (observable, anterior, actual) -> programarFiltro());

        tfFiltroSucesos.setOnAction(evento -> cargarEventos(true));
        tfRangoFechas.setOnAction(evento -> cargarEventos(true));
    }

    private void programarFiltro() {
        esperaFiltro.playFromStart();
    }

    // ---------------------------------------------------------------------
    // Carga y filtros
    // ---------------------------------------------------------------------

    private void cargarEventos(boolean avisarError) {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            eventos.clear();
            eventoSeleccionado = null;
            limpiarDetalle();
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        RangoFechas rango;
        try {
            rango = parsearRango(tfRangoFechas.getText());
        } catch (IllegalArgumentException e) {
            if (avisarError) {
                mostrarAlerta(Alert.AlertType.WARNING, "Rango inválido",
                        e.getMessage());
            }
            return;
        }

        Long idSeleccionado = eventoSeleccionado == null
                ? null
                : eventoSeleccionado.getIdEventoHistorial();

        try {
            List<EventoHistorial> encontrados = historialDAO.buscarEventos(
                    sesion.getIdEmpresa(),
                    tfFiltroSucesos.getText(),
                    rango.desde(),
                    rango.hasta(),
                    nivelSeleccionado(),
                    entidadesSeleccionadas());

            eventos.setAll(encontrados);
            eventoSeleccionado = idSeleccionado == null
                    ? null
                    : buscarEvento(idSeleccionado);

            if (eventoSeleccionado == null) {
                tvHistorial.getSelectionModel().clearSelection();
            } else {
                tvHistorial.getSelectionModel().select(eventoSeleccionado);
            }
            actualizarDetalle();
        } catch (IllegalArgumentException e) {
            if (avisarError) {
                mostrarAlerta(Alert.AlertType.WARNING, "Filtros inválidos",
                        e.getMessage());
            }
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar el historial",
                    "No se pudieron cargar los sucesos.");
            e.printStackTrace();
        }
    }

    private EventoHistorial buscarEvento(long idEvento) {
        for (EventoHistorial evento : eventos) {
            if (evento.getIdEventoHistorial() == idEvento) {
                return evento;
            }
        }
        return null;
    }

    private String nivelSeleccionado() {
        ToggleButton seleccionado = (ToggleButton)
                grupoNiveles.getSelectedToggle();
        if (seleccionado == null || seleccionado == tbTodos) {
            return null;
        }
        if (seleccionado == tbInfo) {
            return NivelEvento.INFO;
        }
        if (seleccionado == tbAdvertencia) {
            return NivelEvento.ADVERTENCIA;
        }
        if (seleccionado == tbError) {
            return NivelEvento.ERROR;
        }
        if (seleccionado == tbExito) {
            return NivelEvento.EXITO;
        }
        return null;
    }

    private List<String> entidadesSeleccionadas() {
        ToggleButton seleccionado = (ToggleButton)
                grupoCategorias.getSelectedToggle();
        if (seleccionado == null) {
            return null;
        }

        List<String> entidades = new ArrayList<>();
        if (seleccionado == tbClientes) {
            entidades.add(ENTIDAD_CLIENTE);
        } else if (seleccionado == tbVehiculos) {
            entidades.add(ENTIDAD_VEHICULO);
        } else if (seleccionado == tbFacturacion) {
            entidades.add(ENTIDAD_PAGO);
            entidades.add(ENTIDAD_GASTO);
        } else if (seleccionado == tbAutenticacion) {
            entidades.add(ENTIDAD_USUARIO);
        } else if (seleccionado == tbServicios) {
            entidades.add(ENTIDAD_SERVICIO);
            entidades.add(ENTIDAD_ORDEN_TRABAJO);
        } else if (seleccionado == tbAgenda) {
            entidades.add(ENTIDAD_AGENDA);
        } else if (seleccionado == tbPersonal) {
            entidades.add(ENTIDAD_EMPLEADO);
            entidades.add(ENTIDAD_TURNO);
        } else if (seleccionado == tbSuscripcion) {
            entidades.add(ENTIDAD_SUSCRIPCION);
            entidades.add(ENTIDAD_EMPRESA);
        }

        return entidades.isEmpty() ? null : entidades;
    }

    private RangoFechas parsearRango(String texto) {
        if (texto == null || texto.isBlank()) {
            return new RangoFechas(null, null);
        }

        String limpio = texto.trim()
                .replaceAll("(?i)desde\\s*:", "")
                .replaceAll("(?i)hasta\\s*:", "")
                .trim();
        String[] partes = limpio.split("\\s*-\\s*", 2);
        if (partes.length != 2) {
            throw new IllegalArgumentException(
                    "Usa el formato DD/MM/AAAA - DD/MM/AAAA.");
        }

        try {
            LocalDate desde = LocalDate.parse(partes[0].trim(), FORMATO_FECHA);
            LocalDate hasta = LocalDate.parse(partes[1].trim(), FORMATO_FECHA);

            if (hasta.isBefore(desde)) {
                throw new IllegalArgumentException(
                        "La fecha de fin no puede ser anterior a la de inicio.");
            }

            ZoneId zona = ZoneId.systemDefault();
            OffsetDateTime inicio = desde.atStartOfDay(zona).toOffsetDateTime();
            OffsetDateTime fin = hasta.atTime(LocalTime.of(23, 59, 59))
                    .atZone(zona)
                    .toOffsetDateTime();
            return new RangoFechas(inicio, fin);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Usa el formato DD/MM/AAAA - DD/MM/AAAA.");
        }
    }

    // ---------------------------------------------------------------------
    // Detalle
    // ---------------------------------------------------------------------

    private void actualizarDetalle() {
        if (eventoSeleccionado == null) {
            limpiarDetalle();
            return;
        }

        EventoHistorial evento = eventoSeleccionado;
        lblDetalleFecha.setText(formatearFechaHora(evento.getFechaHora()));
        lblDetalleUsuario.setText(
                valorOTexto(evento.getNombreUsuario(), "—"));
        lblDetalleAccion.setText(
                formatearAccion(evento.getNombreAccion()));
        lblDetalleNivel.setText(
                valorOTexto(evento.getNivel(), "—"));
        lblDetalleMensaje.setText(
                valorOTexto(evento.getDetalle(), "—"));
        lblDetalleDatoAfectado.setText(
                formatearEntidad(evento.getEntidad()));
        lblDetalleIdAfectado.setText(
                String.valueOf(evento.getIdEntidad()));
    }

    private void limpiarDetalle() {
        lblDetalleFecha.setText("—");
        lblDetalleUsuario.setText("—");
        lblDetalleAccion.setText("—");
        lblDetalleNivel.setText("—");
        lblDetalleMensaje.setText("Selecciona un suceso para ver el detalle.");
        lblDetalleDatoAfectado.setText("—");
        lblDetalleIdAfectado.setText("—");
    }

    private void limpiarFiltros() {
        esperaFiltro.stop();
        tfFiltroSucesos.clear();
        tfRangoFechas.clear();
        grupoNiveles.selectToggle(tbTodos);
        grupoCategorias.selectToggle(null);
        eventoSeleccionado = null;
        tvHistorial.getSelectionModel().clearSelection();
        limpiarDetalle();
        cargarEventos(false);
    }

    // ---------------------------------------------------------------------
    // Exportación y registro completo
    // ---------------------------------------------------------------------

    private void exportarCsv() {
        if (eventos.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin sucesos",
                    "No hay sucesos para exportar con los filtros actuales.");
            return;
        }

        FileChooser selector = new FileChooser();
        selector.setTitle("Exportar historial de sucesos");
        selector.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Archivo CSV", "*.csv"));
        selector.setInitialFileName("historial_sucesos.csv");

        java.io.File archivo = tvHistorial.getScene() == null
                ? selector.showSaveDialog(null)
                : selector.showSaveDialog(
                        tvHistorial.getScene().getWindow());

        if (archivo == null) {
            return;
        }

        try (BufferedWriter escritor = Files.newBufferedWriter(
                archivo.toPath(), StandardCharsets.UTF_8)) {
            escritor.write("Fecha y hora,Nivel,Usuario,Accion,Entidad,"
                    + "ID afectado,Detalle");
            escritor.newLine();

            for (EventoHistorial evento : eventos) {
                escritor.write(csv(formatearFechaHora(evento.getFechaHora())));
                escritor.write(",");
                escritor.write(csv(evento.getNivel()));
                escritor.write(",");
                escritor.write(csv(evento.getNombreUsuario()));
                escritor.write(",");
                escritor.write(csv(formatearAccion(evento.getNombreAccion())));
                escritor.write(",");
                escritor.write(csv(formatearEntidad(evento.getEntidad())));
                escritor.write(",");
                escritor.write(csv(String.valueOf(evento.getIdEntidad())));
                escritor.write(",");
                escritor.write(csv(evento.getDetalle()));
                escritor.newLine();
            }

            mostrarAlerta(Alert.AlertType.INFORMATION, "Exportación completa",
                    "El historial se exportó correctamente.");
        } catch (IOException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al exportar",
                    "No se pudo escribir el archivo CSV.");
            e.printStackTrace();
        }
    }

    private void verRegistroCompleto() {
        if (eventoSeleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Suceso no seleccionado",
                    "Selecciona un suceso para ver su registro completo.");
            return;
        }

        EventoHistorial evento = eventoSeleccionado;
        TextArea contenido = new TextArea(
                "ID del suceso: " + evento.getIdEventoHistorial()
                        + "\nEmpresa: " + evento.getIdEmpresa()
                        + "\nUsuario: " + valorOTexto(evento.getNombreUsuario(), "—")
                        + "\nAcción: " + formatearAccion(evento.getNombreAccion())
                        + "\nNivel: " + valorOTexto(evento.getNivel(), "—")
                        + "\nEntidad: " + formatearEntidad(evento.getEntidad())
                        + "\nID afectado: " + evento.getIdEntidad()
                        + "\nFecha y hora: " + formatearFechaHora(evento.getFechaHora())
                        + "\n\nDetalle:\n"
                        + valorOTexto(evento.getDetalle(), "—"));
        contenido.setEditable(false);
        contenido.setWrapText(true);
        contenido.setPrefWidth(560.0);
        contenido.setPrefHeight(320.0);

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Registro completo del suceso");
        dialogo.setHeaderText("Detalle de auditoría");
        if (tvHistorial.getScene() != null) {
            dialogo.initOwner(tvHistorial.getScene().getWindow());
        }

        ButtonType cerrar = new ButtonType("Cerrar",
                ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().add(cerrar);
        dialogo.getDialogPane().setContent(contenido);
        dialogo.showAndWait();
    }

    // ---------------------------------------------------------------------
    // Utilidades
    // ---------------------------------------------------------------------

    private static String formatearFechaHora(OffsetDateTime fecha) {
        return fecha == null ? "—" : FORMATO_FECHA_HORA.format(fecha);
    }

    private static String formatearEntidad(String entidad) {
        if (entidad == null || entidad.isBlank()) {
            return "—";
        }

        return switch (entidad.trim().toUpperCase(Locale.ROOT)) {
            case ENTIDAD_CLIENTE -> "Cliente";
            case ENTIDAD_VEHICULO -> "Vehículo";
            case ENTIDAD_SERVICIO -> "Servicio";
            case ENTIDAD_ORDEN_TRABAJO -> "Orden de trabajo";
            case ENTIDAD_AGENDA -> "Agenda";
            case ENTIDAD_EMPLEADO -> "Empleado";
            case ENTIDAD_TURNO -> "Turno";
            case ENTIDAD_PAGO -> "Pago";
            case ENTIDAD_GASTO -> "Gasto";
            case ENTIDAD_USUARIO -> "Usuario";
            case ENTIDAD_SUSCRIPCION -> "Suscripción";
            case ENTIDAD_EMPRESA -> "Empresa";
            default -> capitalizar(entidad.replace('_', ' '));
        };
    }

    private static String formatearAccion(String accion) {
        if (accion == null || accion.isBlank()) {
            return "—";
        }
        return capitalizar(accion);
    }

    private static String capitalizar(String texto) {
        if (texto == null || texto.isBlank()) {
            return "—";
        }
        String limpio = texto.trim();
        return Character.toUpperCase(limpio.charAt(0)) + limpio.substring(1);
    }

    private static String valorOTexto(String valor, String defecto) {
        return valor == null || valor.isBlank() ? defecto : valor;
    }

    private static String csv(String valor) {
        String limpio = valor == null
                ? ""
                : valor.replace("\r", " ").replace("\n", " ");
        return "\"" + limpio.replace("\"", "\"\"") + "\"";
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    private record RangoFechas(OffsetDateTime desde, OffsetDateTime hasta) {
    }
}
