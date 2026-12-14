package controller;

import dao.AgendaJdbcDAO;
import dao.ServiciosJdbcDAO;
import dao.VehiculoJdbcDAO;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.mainmodels.Agenda;
import model.mainmodels.Automovil;
import model.mainmodels.EstadoAgenda;
import model.mainmodels.EstadoOrden;
import model.mainmodels.Motivo;
import model.mainmodels.OrdenTrabajo;
import model.mainmodels.Servicio;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Controller de la vista de Agenda.
 *
 * <p>Carga las citas de la semana desde {@link AgendaJdbcDAO}, las muestra en
 * una grilla semanal o en una lista y permite crear, reprogramar, confirmar la
 * entrada y cancelar citas. Cada cita queda enlazada a una orden de trabajo del
 * mismo vehículo; el servicio y la duración de la ficha se leen de esa orden.</p>
 *
 * <p>Los estados y motivos son catálogos de la base de datos; el controller no
 * fija sus IDs, solo busca los nombres normalizados para las acciones.</p>
 */
public class AgendaController {

    private static final Locale LOCALE_ES = Locale.forLanguageTag("es-CL");
    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_FECHA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String ESTADO_AGENDADO = "agendado";
    private static final String ESTADO_EN_PROCESO = "en_proceso";
    private static final String ESTADO_CANCELADO = "cancelado";
    private static final int HORA_INICIO = 8;
    private static final int HORA_FIN = 18;
    private static final double ALTO_CELDA = 28.0;
    private static final int DIAS_SEMANA = 7;

    private final AgendaJdbcDAO agendaDAO = new AgendaJdbcDAO();
    private final VehiculoJdbcDAO vehiculoDAO = new VehiculoJdbcDAO();
    private final ServiciosJdbcDAO serviciosDAO = new ServiciosJdbcDAO();

    private final ObservableList<Agenda> citas = FXCollections.observableArrayList();
    private List<EstadoAgenda> estados = List.of();
    private List<Motivo> motivos = List.of();
    private TableView<Agenda> tablaLista;
    private Agenda citaSeleccionada;
    private LocalDate fechaReferencia = LocalDate.now();
    private boolean modoLista;

    @FXML
    private ToggleGroup tgVistaAgenda;

    @FXML
    private ToggleButton btnVistaSemana;

    @FXML
    private ToggleButton btnVistaLista;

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
    private Label lblPeriodo;

    @FXML
    private Label lblMiniPeriodo;

    @FXML
    private TilePane tpMiniCalendario;

    @FXML
    private ScrollPane spSemana;

    @FXML
    private HBox hbSemana;

    @FXML
    private Label lblDetalleCliente;

    @FXML
    private Label lblDetalleAuto;

    @FXML
    private Label lblDetalleServicio;

    @FXML
    private Label lblDetalleDuracion;

    @FXML
    private Label lblDetalleContacto;

    @FXML
    private Label lblDetalleNotas;

    @FXML
    private Button btnConfirmarEntrada;

    @FXML
    private Button btnReprogramar;

    @FXML
    private Button btnCancelarCita;

    @FXML
    private void initialize() {
        configurarVista();
        configurarAcciones();
        construirTablaLista();
        cargarCatalogos();
        limpiarDetalle();
        cargarSemana();
    }

    // ---------------------------------------------------------------------
    // Configuración
    // ---------------------------------------------------------------------

    private void configurarVista() {
        modoLista = false;

        tgVistaAgenda.selectedToggleProperty().addListener(
                (observable, anterior, seleccionado) -> {
                    if (seleccionado == null) {
                        tgVistaAgenda.selectToggle(anterior);
                        return;
                    }
                    modoLista = seleccionado == btnVistaLista;
                    renderVista();
                });
    }

    private void configurarAcciones() {
        btnPeriodoAnterior.setOnAction(evento -> moverSemana(-1));
        btnPeriodoSiguiente.setOnAction(evento -> moverSemana(1));
        btnHoy.setOnAction(evento -> {
            fechaReferencia = LocalDate.now();
            cargarSemana();
        });

        btnMiniAnterior.setOnAction(evento -> moverMes(-1));
        btnMiniSiguiente.setOnAction(evento -> moverMes(1));

        btnNuevaCita.setOnAction(evento -> abrirDialogoNuevaCita());
        btnConfirmarEntrada.setOnAction(evento ->
                cambiarEstadoCita(ESTADO_EN_PROCESO, "La entrada de la cita"));
        btnReprogramar.setOnAction(evento -> abrirDialogoReprogramar());
        btnCancelarCita.setOnAction(evento -> cancelarCita());
    }

    private void moverSemana(int semanas) {
        fechaReferencia = fechaReferencia.plusWeeks(semanas);
        cargarSemana();
    }

    private void moverMes(int meses) {
        fechaReferencia = YearMonth.from(fechaReferencia)
                .plusMonths(meses)
                .atDay(1);
        cargarSemana();
    }

    private void construirTablaLista() {
        tablaLista = new TableView<>();
        tablaLista.getStyleClass().add("agenda-list");
        tablaLista.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tablaLista.setPlaceholder(new Label("No hay citas en esta semana."));
        tablaLista.setPrefHeight(520.0);
        tablaLista.setItems(citas);

        TableColumn<Agenda, String> colFecha = new TableColumn<>("Fecha / hora");
        colFecha.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearFechaHora(dato.getValue().getHoraAgenda())));

        TableColumn<Agenda, String> colCliente = new TableColumn<>("Cliente");
        colCliente.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                valorOTexto(dato.getValue().getNombreCliente(), "—")));

        TableColumn<Agenda, String> colVehiculo = new TableColumn<>("Vehículo");
        colVehiculo.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                textoVehiculo(dato.getValue())));

        TableColumn<Agenda, String> colServicio = new TableColumn<>("Servicio");
        colServicio.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                valorOTexto(dato.getValue().getNombreServicio(), "—")));

        TableColumn<Agenda, String> colEstado = new TableColumn<>("Estado");
        colEstado.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearEstado(dato.getValue().getEstado())));

        TableColumn<Agenda, String> colOrden = new TableColumn<>("Orden");
        colOrden.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                dato.getValue().getIdOrdenTrabajo() == null
                        ? "—"
                        : "#" + dato.getValue().getIdOrdenTrabajo()));

        TableColumn<Agenda, String> colMotivo = new TableColumn<>("Motivo");
        colMotivo.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearMotivo(dato.getValue().getMotivo())));

        tablaLista.getColumns().addAll(List.of(colFecha, colCliente,
                colVehiculo, colServicio, colEstado, colOrden, colMotivo));

        tablaLista.getSelectionModel().selectedItemProperty().addListener(
                (observable, anterior, seleccionada) -> {
                    if (seleccionada != null) {
                        seleccionarCita(seleccionada);
                    } else if (modoLista) {
                        citaSeleccionada = null;
                        actualizarDetalle();
                    }
                });
    }

    // ---------------------------------------------------------------------
    // Carga de datos
    // ---------------------------------------------------------------------

    private void cargarCatalogos() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            estados = List.of();
            motivos = List.of();
            return;
        }

        try {
            estados = agendaDAO.listarEstadosCita();
            motivos = agendaDAO.listarMotivosCita();
        } catch (RuntimeException e) {
            estados = List.of();
            motivos = List.of();
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar catálogos",
                    "No se pudieron cargar los estados y motivos de la agenda.");
            e.printStackTrace();
        }
    }

    private void cargarSemana() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        Long idSeleccionada = citaSeleccionada == null
                ? null
                : citaSeleccionada.getIdAgenda();

        if (sesion == null) {
            citas.clear();
            citaSeleccionada = null;
            actualizarPeriodo();
            renderMiniCalendario();
            renderVista();
            actualizarDetalle();
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        LocalDate inicio = inicioSemana();
        LocalDate fin = inicio.plusDays(DIAS_SEMANA - 1);

        try {
            citas.setAll(agendaDAO.listarCitasPorRango(
                    sesion.getIdEmpresa(), inicio, fin));
        } catch (RuntimeException e) {
            citas.clear();
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar la agenda",
                    "No se pudieron cargar las citas de la semana.");
            e.printStackTrace();
        }

        citaSeleccionada = idSeleccionada == null
                ? null
                : buscarCita(idSeleccionada);

        actualizarPeriodo();
        renderMiniCalendario();
        renderVista();
        actualizarDetalle();
    }

    private LocalDate inicioSemana() {
        return fechaReferencia.with(
                TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private void actualizarPeriodo() {
        LocalDate inicio = inicioSemana();
        LocalDate fin = inicio.plusDays(DIAS_SEMANA - 1);

        lblPeriodo.setText(FORMATO_FECHA.format(inicio)
                + " – " + FORMATO_FECHA.format(fin));
        lblMiniPeriodo.setText(nombreMes(YearMonth.from(fechaReferencia)));
    }

    private Agenda buscarCita(long idCita) {
        for (Agenda cita : citas) {
            if (cita.getIdAgenda() == idCita) {
                return cita;
            }
        }
        return null;
    }

    private void seleccionarCitaPorId(long idCita) {
        Agenda cita = buscarCita(idCita);
        if (cita != null) {
            seleccionarCita(cita);
        }
    }

    // ---------------------------------------------------------------------
    // Grilla semanal y lista
    // ---------------------------------------------------------------------

    private void renderVista() {
        if (modoLista) {
            spSemana.setContent(tablaLista);
            tablaLista.setItems(citas);

            if (citaSeleccionada != null) {
                tablaLista.getSelectionModel().select(citaSeleccionada);
            } else {
                tablaLista.getSelectionModel().clearSelection();
            }
            return;
        }

        spSemana.setContent(hbSemana);
        renderGrilla();
    }

    private void renderGrilla() {
        hbSemana.getChildren().clear();

        VBox columnaHora = new VBox();
        columnaHora.getStyleClass().add("week-time-column");
        columnaHora.setMinWidth(64.0);

        Label esquina = new Label("Hora");
        esquina.getStyleClass().add("week-corner");
        esquina.setMinHeight(ALTO_CELDA);
        esquina.setMaxWidth(Double.MAX_VALUE);
        esquina.setAlignment(Pos.CENTER);
        columnaHora.getChildren().add(esquina);

        for (int hora = HORA_INICIO; hora <= HORA_FIN; hora++) {
            Label etiquetaHora = new Label(String.format("%02d:00", hora));
            etiquetaHora.getStyleClass().add("week-time");
            etiquetaHora.setMinHeight(ALTO_CELDA);
            etiquetaHora.setPrefHeight(ALTO_CELDA);
            etiquetaHora.setMaxWidth(Double.MAX_VALUE);
            etiquetaHora.setAlignment(Pos.CENTER);
            columnaHora.getChildren().add(etiquetaHora);
        }

        hbSemana.getChildren().add(columnaHora);

        LocalDate inicio = inicioSemana();
        for (int dia = 0; dia < DIAS_SEMANA; dia++) {
            LocalDate fecha = inicio.plusDays(dia);

            VBox columnaDia = new VBox();
            columnaDia.getStyleClass().add("week-day-column");
            columnaDia.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(columnaDia, Priority.ALWAYS);

            Label encabezado = new Label(nombreDia(fecha)
                    + " " + FORMATO_FECHA.format(fecha));
            encabezado.getStyleClass().add("week-day-header");
            encabezado.setMinHeight(ALTO_CELDA);
            encabezado.setMaxWidth(Double.MAX_VALUE);
            encabezado.setAlignment(Pos.CENTER);
            encabezado.setWrapText(true);
            columnaDia.getChildren().add(encabezado);

            for (int hora = HORA_INICIO; hora <= HORA_FIN; hora++) {
                VBox celda = new VBox(2.0);
                celda.getStyleClass().add("week-cell");
                celda.setMinHeight(ALTO_CELDA);
                celda.setPrefHeight(ALTO_CELDA);
                celda.setMaxWidth(Double.MAX_VALUE);

                for (Agenda cita : citasDelSlot(fecha, hora)) {
                    celda.getChildren().add(crearTarjetaCita(cita));
                }

                columnaDia.getChildren().add(celda);
            }

            hbSemana.getChildren().add(columnaDia);
        }
    }

    private List<Agenda> citasDelSlot(LocalDate fecha, int hora) {
        return citas.stream()
                .filter(cita -> fecha.equals(cita.getFechaAgenda()))
                .filter(cita -> {
                    if (cita.getHoraAgenda() == null) {
                        return hora == HORA_INICIO;
                    }
                    int horaCita = Math.max(HORA_INICIO,
                            Math.min(HORA_FIN, cita.getHoraAgenda().getHour()));
                    return horaCita == hora;
                })
                .toList();
    }

    private Label crearTarjetaCita(Agenda cita) {
        String texto = formatearHora(cita.getHoraAgenda())
                + "  " + valorOTexto(cita.getNombreCliente(), "Cliente")
                + " · " + valorOTexto(cita.getPatenteVehiculo(), "—");

        Label tarjeta = new Label(texto);
        tarjeta.getStyleClass().add("week-appointment");
        tarjeta.setMaxWidth(Double.MAX_VALUE);
        tarjeta.setWrapText(true);

        String claseEstado = claseEstadoCita(cita.getEstado());
        if (claseEstado != null) {
            tarjeta.getStyleClass().add(claseEstado);
        }
        if (citaSeleccionada != null
                && citaSeleccionada.getIdAgenda() == cita.getIdAgenda()) {
            tarjeta.getStyleClass().add("week-appointment-selected");
        }

        tarjeta.setOnMouseClicked(evento -> seleccionarCita(cita));
        return tarjeta;
    }

    private void renderMiniCalendario() {
        tpMiniCalendario.getChildren().clear();

        YearMonth mes = YearMonth.from(fechaReferencia);
        lblMiniPeriodo.setText(nombreMes(mes));

        for (String dia : List.of("L", "M", "X", "J", "V", "S", "D")) {
            Label etiqueta = new Label(dia);
            etiqueta.getStyleClass().add("mini-weekday");
            etiqueta.setPrefSize(30.0, 20.0);
            etiqueta.setAlignment(Pos.CENTER);
            tpMiniCalendario.getChildren().add(etiqueta);
        }

        int desplazamiento = mes.atDay(1).getDayOfWeek().getValue() - 1;
        for (int i = 0; i < desplazamiento; i++) {
            Label vacio = new Label("");
            vacio.getStyleClass().add("mini-day-muted");
            vacio.setPrefSize(30.0, 20.0);
            vacio.setAlignment(Pos.CENTER);
            tpMiniCalendario.getChildren().add(vacio);
        }

        for (int dia = 1; dia <= mes.lengthOfMonth(); dia++) {
            LocalDate fecha = mes.atDay(dia);
            Label etiqueta = new Label(String.valueOf(dia));
            etiqueta.getStyleClass().add("mini-day");
            if (fecha.equals(fechaReferencia)) {
                etiqueta.getStyleClass().add("mini-day-selected");
            }
            etiqueta.setPrefSize(30.0, 20.0);
            etiqueta.setAlignment(Pos.CENTER);
            etiqueta.setOnMouseClicked(evento -> {
                fechaReferencia = fecha;
                cargarSemana();
            });
            tpMiniCalendario.getChildren().add(etiqueta);
        }
    }

    // ---------------------------------------------------------------------
    // Ficha de la cita
    // ---------------------------------------------------------------------

    private void seleccionarCita(Agenda cita) {
        citaSeleccionada = cita;
        actualizarDetalle();

        if (modoLista) {
            if (cita != null
                    && tablaLista.getSelectionModel().getSelectedItem() != cita) {
                tablaLista.getSelectionModel().select(cita);
            }
        } else {
            renderGrilla();
        }
    }

    private void actualizarDetalle() {
        if (citaSeleccionada == null) {
            limpiarDetalle();
            return;
        }

        Agenda cita = citaSeleccionada;
        String cliente = valorOTexto(cita.getNombreCliente(), "—");
        if (cita.getRutCliente() != null && !cita.getRutCliente().isBlank()) {
            cliente += " (" + cita.getRutCliente() + ")";
        }

        lblDetalleCliente.setText("Cliente: " + cliente);
        lblDetalleAuto.setText("Auto: " + textoVehiculo(cita));
        lblDetalleServicio.setText("Servicio programado: "
                + valorOTexto(cita.getNombreServicio(), "—"));
        lblDetalleDuracion.setText("Duración estimada: "
                + formatearDuracion(cita.getDuracionMinutos()));
        lblDetalleContacto.setText("Contacto: " + textoContacto(cita));
        lblDetalleNotas.setText("Notas: " + textoNotas(cita));

        btnConfirmarEntrada.setDisable(false);
        btnReprogramar.setDisable(false);
        btnCancelarCita.setDisable(false);
    }

    private void limpiarDetalle() {
        lblDetalleCliente.setText("Cliente: —");
        lblDetalleAuto.setText("Auto: —");
        lblDetalleServicio.setText("Servicio programado: —");
        lblDetalleDuracion.setText("Duración estimada: —");
        lblDetalleContacto.setText("Contacto: —");
        lblDetalleNotas.setText("Notas: —");

        btnConfirmarEntrada.setDisable(true);
        btnReprogramar.setDisable(true);
        btnCancelarCita.setDisable(true);
    }

    // ---------------------------------------------------------------------
    // Nueva cita
    // ---------------------------------------------------------------------

    private void abrirDialogoNuevaCita() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        long idEmpresa = sesion.getIdEmpresa();
        cargarCatalogos();

        if (estados.isEmpty() || motivos.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Catálogos incompletos",
                    "No hay estados o motivos cargados en la base de datos.");
            return;
        }

        List<Automovil> vehiculos;
        List<OrdenTrabajo> ordenes;
        try {
            vehiculos = vehiculoDAO.listarPorEmpresa(idEmpresa);
            ordenes = serviciosDAO.listarOrdenes(idEmpresa);
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar datos",
                    "No se pudieron cargar los vehículos u órdenes.");
            e.printStackTrace();
            return;
        }

        if (vehiculos.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin vehículos",
                    "No hay vehículos activos en la empresa.");
            return;
        }
        if (ordenes.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin órdenes",
                    "No hay órdenes de trabajo disponibles para enlazar la cita.");
            return;
        }

        FormularioCita formulario = new FormularioCita(
                idEmpresa, vehiculos, ordenes, estados, motivos);

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Nueva Cita");
        if (btnNuevaCita.getScene() != null) {
            dialogo.initOwner(btnNuevaCita.getScene().getWindow());
        }

        ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(guardar, cancelar);
        dialogo.getDialogPane().setContent(formulario.contenido("Nueva Cita",
                "Registra la cita y enlázala a una orden de trabajo."));
        dialogo.getDialogPane().setPrefWidth(640.0);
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
            Agenda cita = formulario.construir();
            long idCita = agendaDAO.registrarCita(cita, idEmpresa);

            fechaReferencia = cita.getFechaAgenda();
            cargarSemana();
            seleccionarCitaPorId(idCita);

            mostrarAlerta(Alert.AlertType.INFORMATION, "Cita creada",
                    "La cita se registró correctamente con ID " + idCita + ".");
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al registrar",
                    "No se pudo registrar la cita.");
            e.printStackTrace();
        }
    }

    // ---------------------------------------------------------------------
    // Reprogramar y cambiar estado
    // ---------------------------------------------------------------------

    private void abrirDialogoReprogramar() {
        if (citaSeleccionada == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Cita no seleccionada",
                    "Selecciona una cita para reprogramarla.");
            return;
        }

        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        long idEmpresa = sesion.getIdEmpresa();
        DatePicker fecha = new DatePicker(citaSeleccionada.getFechaAgenda());
        TextField hora = new TextField(
                formatearHora(citaSeleccionada.getHoraAgenda()));
        hora.setPromptText("HH:mm");

        GridPane formulario = crearGrid();
        formulario.addRow(0, new Label("Nueva fecha:"), fecha);
        formulario.addRow(1, new Label("Nueva hora:"), hora);

        VBox contenido = new VBox(10.0, formulario);
        contenido.setPrefWidth(360.0);

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Reprogramar Cita");
        dialogo.setHeaderText("Reprogramar la cita seleccionada");
        if (lblPeriodo.getScene() != null) {
            dialogo.initOwner(lblPeriodo.getScene().getWindow());
        }

        ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(guardar, cancelar);
        dialogo.getDialogPane().setContent(contenido);
        dialogo.getDialogPane().setPrefWidth(440.0);

        Button botonGuardar = (Button) dialogo.getDialogPane().lookupButton(guardar);
        botonGuardar.addEventFilter(ActionEvent.ACTION, evento -> {
            String error = validarReprogramacion(
                    idEmpresa, fecha.getValue(), hora.getText());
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
            LocalDate nuevaFecha = fecha.getValue();
            LocalTime nuevaHora = parsearHora(hora.getText());
            OffsetDateTime inicio = construirInicio(nuevaFecha, nuevaHora);

            long idCita = citaSeleccionada.getIdAgenda();
            Integer duracion = citaSeleccionada.getDuracionMinutos();

            citaSeleccionada.setFechaAgenda(nuevaFecha);
            citaSeleccionada.setHoraAgenda(inicio);
            citaSeleccionada.setHoraFin(duracion == null
                    ? null
                    : inicio.plusMinutes(duracion));

            boolean guardado = agendaDAO.actualizarCita(
                    citaSeleccionada, idEmpresa);

            if (!guardado) {
                mostrarAlerta(Alert.AlertType.WARNING, "Sin cambios",
                        "No se encontró la cita en la empresa actual.");
                return;
            }

            fechaReferencia = nuevaFecha;
            cargarSemana();
            seleccionarCitaPorId(idCita);

            mostrarAlerta(Alert.AlertType.INFORMATION, "Cita reprogramada",
                    "La cita se reprogramó correctamente.");
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al reprogramar",
                    "No se pudo reprogramar la cita.");
            e.printStackTrace();
        }
    }

    private String validarReprogramacion(long idEmpresa, LocalDate fecha,
                                         String horaTexto) {
        if (fecha == null) {
            return "Selecciona la nueva fecha.";
        }

        LocalTime hora;
        try {
            hora = parsearHora(horaTexto);
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }

        OffsetDateTime inicio = construirInicio(fecha, hora);
        Integer duracion = citaSeleccionada.getDuracionMinutos();
        return validarSolape(idEmpresa, citaSeleccionada.getIdAgenda(),
                citaSeleccionada.getIdVehiculo(), inicio,
                duracion == null ? 60 : duracion);
    }

    private void cancelarCita() {
        if (citaSeleccionada == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Cita no seleccionada",
                    "Selecciona una cita para cancelarla.");
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Cancelar Cita");
        confirmacion.setHeaderText("¿Cancelar la cita seleccionada?");
        confirmacion.setContentText(
                "La cita quedará en estado cancelado. La orden enlazada "
                        + "se conserva para el historial.");

        ButtonType cancelar = new ButtonType("Cancelar cita",
                ButtonBar.ButtonData.OK_DONE);
        ButtonType volver = new ButtonType("Volver",
                ButtonBar.ButtonData.CANCEL_CLOSE);
        confirmacion.getButtonTypes().setAll(cancelar, volver);

        Optional<ButtonType> resultado = confirmacion.showAndWait();
        if (resultado.isEmpty() || resultado.get() != cancelar) {
            return;
        }

        cambiarEstadoCita(ESTADO_CANCELADO, "La cita");
    }

    private void cambiarEstadoCita(String nombreEstado, String descripcion) {
        if (citaSeleccionada == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Cita no seleccionada",
                    "Selecciona una cita primero.");
            return;
        }

        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        EstadoAgenda estado = buscarEstado(nombreEstado);
        if (estado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Estado no disponible",
                    "No se encontró el estado '" + nombreEstado
                            + "' en el catálogo.");
            return;
        }

        try {
            long idCita = citaSeleccionada.getIdAgenda();
            boolean actualizada = agendaDAO.cambiarEstadoCita(
                    idCita, estado.getIdEstado(), sesion.getIdEmpresa());

            if (!actualizada) {
                mostrarAlerta(Alert.AlertType.WARNING, "Sin cambios",
                        "No se encontró la cita en la empresa actual.");
                return;
            }

            cargarSemana();
            seleccionarCitaPorId(idCita);

            mostrarAlerta(Alert.AlertType.INFORMATION, "Cita actualizada",
                    descripcion + " se actualizó correctamente.");
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al actualizar",
                    "No se pudo cambiar el estado de la cita.");
            e.printStackTrace();
        }
    }

    // ---------------------------------------------------------------------
    // Validación de solapamientos
    // ---------------------------------------------------------------------

    private String validarSolape(long idEmpresa, Long idExcluir,
                                 long idVehiculo, OffsetDateTime inicio,
                                 int duracionMinutos) {
        try {
            List<Agenda> delDia = agendaDAO.listarCitasPorRango(
                    idEmpresa, inicio.toLocalDate(), inicio.toLocalDate());
            OffsetDateTime fin = inicio.plusMinutes(duracionMinutos);

            for (Agenda cita : delDia) {
                if (idExcluir != null && cita.getIdAgenda() == idExcluir) {
                    continue;
                }
                if (cita.getIdVehiculo() != idVehiculo
                        || cita.getHoraAgenda() == null) {
                    continue;
                }

                Integer duracionExistente = cita.getDuracionMinutos();
                OffsetDateTime finExistente = cita.getHoraFin() != null
                        ? cita.getHoraFin()
                        : cita.getHoraAgenda().plusMinutes(
                                duracionExistente == null
                                        ? 60
                                        : duracionExistente);

                if (inicio.isBefore(finExistente)
                        && cita.getHoraAgenda().isBefore(fin)) {
                    return "El vehículo ya tiene una cita en ese horario.";
                }
            }
            return null;
        } catch (RuntimeException e) {
            return "No se pudo validar el horario de la cita.";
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

        var hoja = AgendaController.class.getResource(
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

    // ---------------------------------------------------------------------
    // Formulario de nueva cita
    // ---------------------------------------------------------------------

    private final class FormularioCita {

        private final long idEmpresa;
        private final List<OrdenTrabajo> ordenes;

        private final ComboBox<Automovil> vehiculo = new ComboBox<>();
        private final ComboBox<OrdenTrabajo> orden = new ComboBox<>();
        private final DatePicker fecha = new DatePicker(LocalDate.now());
        private final TextField hora = new TextField("08:00");
        private final ComboBox<EstadoAgenda> estado = new ComboBox<>();
        private final ComboBox<Motivo> motivo = new ComboBox<>();

        private FormularioCita(long idEmpresa, List<Automovil> vehiculos,
                               List<OrdenTrabajo> ordenes,
                               List<EstadoAgenda> estados,
                               List<Motivo> motivos) {
            this.idEmpresa = idEmpresa;
            this.ordenes = List.copyOf(ordenes);

            vehiculo.setItems(FXCollections.observableArrayList(vehiculos));
            vehiculo.setConverter(converterVehiculo());
            vehiculo.setPromptText("Selecciona un vehículo");

            orden.setItems(FXCollections.observableArrayList());
            orden.setConverter(converterOrden());
            orden.setPromptText("Primero selecciona un vehículo");
            orden.setDisable(true);

            vehiculo.valueProperty().addListener(
                    (observable, anterior, seleccionado) ->
                            actualizarOrdenes(seleccionado));

            hora.setPromptText("HH:mm");
            fecha.setPromptText("Fecha de la cita");

            estado.setItems(FXCollections.observableArrayList(estados));
            estado.setConverter(converterEstado());

            EstadoAgenda inicial = null;
            for (EstadoAgenda item : estados) {
                if (normalizarEstado(item.getNombreEstado())
                        .equals(ESTADO_AGENDADO)) {
                    inicial = item;
                    break;
                }
            }
            if (inicial == null && !estados.isEmpty()) {
                inicial = estados.get(0);
            }
            if (inicial != null) {
                estado.setValue(inicial);
            }

            motivo.setItems(FXCollections.observableArrayList(motivos));
            motivo.setConverter(converterMotivo());
            motivo.setPromptText("Selecciona un motivo");
        }

        private VBox contenido(String titulo, String subtitulo) {
            GridPane general = crearGridFormulario();
            general.addRow(0, etiquetaFormulario("Vehículo:"), vehiculo);
            general.addRow(1, etiquetaFormulario("Orden:"), orden);

            GridPane programacion = crearGridFormulario();
            programacion.addRow(0, etiquetaFormulario("Fecha:"), fecha);
            programacion.addRow(1, etiquetaFormulario("Hora:"), hora);
            programacion.addRow(2, etiquetaFormulario("Estado:"), estado);
            programacion.addRow(3, etiquetaFormulario("Motivo:"), motivo);

            for (var control : List.of(vehiculo, orden, fecha, hora, estado,
                    motivo)) {
                control.getStyleClass().add("form-field");
                control.setMaxWidth(Double.MAX_VALUE);
                GridPane.setHgrow(control, Priority.ALWAYS);
            }

            VBox seccionGeneral = crearSeccionFormulario(
                    "Vehículo y orden", general);
            VBox seccionProgramacion = crearSeccionFormulario(
                    "Programación de la cita", programacion);

            return crearPopupFormulario(titulo, subtitulo,
                    600.0, 400.0, seccionGeneral, seccionProgramacion);
        }

        private void actualizarOrdenes(Automovil vehiculoSeleccionado) {
            orden.setValue(null);

            if (vehiculoSeleccionado == null) {
                orden.getItems().clear();
                orden.setDisable(true);
                orden.setPromptText("Primero selecciona un vehículo");
                return;
            }

            List<OrdenTrabajo> disponibles = ordenes.stream()
                    .filter(item -> item.getIdVehiculo()
                            == vehiculoSeleccionado.getIdVehiculo())
                    .filter(item -> item.getIdAgenda() == null)
                    .filter(item -> esOrdenActiva(item.getEstado()))
                    .toList();

            orden.getItems().setAll(disponibles);
            orden.setDisable(disponibles.isEmpty());
            orden.setPromptText(disponibles.isEmpty()
                    ? "No hay órdenes activas para este vehículo"
                    : "Selecciona una orden");
        }

        private String validar() {
            if (vehiculo.getValue() == null) {
                return "Selecciona un vehículo.";
            }
            if (orden.getValue() == null) {
                if (orden.getItems().isEmpty()) {
                    return "No hay órdenes activas disponibles para este vehículo.";
                }
                return "Selecciona una orden.";
            }
            if (fecha.getValue() == null) {
                return "Selecciona la fecha de la cita.";
            }

            LocalTime horaValor;
            try {
                horaValor = parsearHora(hora.getText());
            } catch (IllegalArgumentException e) {
                return e.getMessage();
            }

            if (estado.getValue() == null) {
                return "Selecciona un estado.";
            }
            if (motivo.getValue() == null) {
                return "Selecciona un motivo.";
            }

            OffsetDateTime inicio = construirInicio(fecha.getValue(), horaValor);
            Integer duracion = duracionMinutos();
            return validarSolape(idEmpresa, null,
                    vehiculo.getValue().getIdVehiculo(), inicio,
                    duracion == null ? 60 : duracion);
        }

        private Agenda construir() {
            LocalTime horaValor = parsearHora(hora.getText());
            OffsetDateTime inicio = construirInicio(fecha.getValue(), horaValor);
            Integer duracion = duracionMinutos();

            Agenda cita = new Agenda();
            cita.setFechaAgenda(fecha.getValue());
            cita.setHoraAgenda(inicio);
            cita.setIdVehiculo(vehiculo.getValue().getIdVehiculo());
            cita.setEstado(estado.getValue());
            cita.setMotivo(motivo.getValue());
            cita.setIdOrdenTrabajo(orden.getValue().getIdOrdenTrabajo());

            if (duracion != null) {
                cita.setHoraFin(inicio.plusMinutes(duracion));
            }

            return cita;
        }

        private Integer duracionMinutos() {
            OrdenTrabajo ordenSeleccionada = orden.getValue();
            if (ordenSeleccionada == null
                    || ordenSeleccionada.getIdServicio() == null) {
                return null;
            }

            try {
                Servicio servicio = serviciosDAO.buscarServicioPorId(
                        ordenSeleccionada.getIdServicio(), idEmpresa);
                return servicio == null
                        ? null
                        : servicio.getDuracionEstimadaMin();
            } catch (RuntimeException e) {
                return null;
            }
        }
    }

    // ---------------------------------------------------------------------
    // Conversores
    // ---------------------------------------------------------------------

    private static StringConverter<Automovil> converterVehiculo() {
        return new StringConverter<>() {
            @Override
            public String toString(Automovil vehiculo) {
                return textoAutomovil(vehiculo);
            }

            @Override
            public Automovil fromString(String texto) {
                return null;
            }
        };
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

    private static StringConverter<EstadoAgenda> converterEstado() {
        return new StringConverter<>() {
            @Override
            public String toString(EstadoAgenda estado) {
                return formatearEstado(estado);
            }

            @Override
            public EstadoAgenda fromString(String texto) {
                return null;
            }
        };
    }

    private static StringConverter<Motivo> converterMotivo() {
        return new StringConverter<>() {
            @Override
            public String toString(Motivo motivo) {
                return formatearMotivo(motivo);
            }

            @Override
            public Motivo fromString(String texto) {
                return null;
            }
        };
    }

    // ---------------------------------------------------------------------
    // Utilidades de formato
    // ---------------------------------------------------------------------

    private static String textoAutomovil(Automovil vehiculo) {
        if (vehiculo == null) {
            return "";
        }

        StringBuilder texto = new StringBuilder();
        if (vehiculo.getPatente() != null && !vehiculo.getPatente().isBlank()) {
            texto.append(vehiculo.getPatente().trim());
        }
        if (vehiculo.getNombreMarca() != null
                && !vehiculo.getNombreMarca().isBlank()) {
            if (!texto.isEmpty()) {
                texto.append(" · ");
            }
            texto.append(vehiculo.getNombreMarca().trim());
        }
        if (vehiculo.getNombreModelo() != null
                && !vehiculo.getNombreModelo().isBlank()) {
            if (!texto.isEmpty()) {
                texto.append(" ");
            }
            texto.append(vehiculo.getNombreModelo().trim());
        }
        if (vehiculo.getNombreCliente() != null
                && !vehiculo.getNombreCliente().isBlank()) {
            if (!texto.isEmpty()) {
                texto.append(" · ");
            }
            texto.append(vehiculo.getNombreCliente().trim());
        }

        return texto.isEmpty()
                ? "Vehículo " + vehiculo.getIdVehiculo()
                : texto.toString();
    }

    private static String textoOrden(OrdenTrabajo orden) {
        if (orden == null) {
            return "";
        }

        return "#" + orden.getIdOrdenTrabajo()
                + " · " + valorOTexto(orden.getPatenteVehiculo(), "—")
                + " · " + valorOTexto(orden.getNombreServicio(), "Sin servicio")
                + " · " + valorOTexto(orden.getNombreEmpleado(), "Sin técnico");
    }

    private static String textoVehiculo(Agenda cita) {
        if (cita == null) {
            return "—";
        }

        StringBuilder texto = new StringBuilder();
        if (cita.getPatenteVehiculo() != null
                && !cita.getPatenteVehiculo().isBlank()) {
            texto.append(cita.getPatenteVehiculo().trim());
        }
        if (cita.getNombreMarca() != null
                && !cita.getNombreMarca().isBlank()) {
            if (!texto.isEmpty()) {
                texto.append(" · ");
            }
            texto.append(cita.getNombreMarca().trim());
        }
        if (cita.getNombreModelo() != null
                && !cita.getNombreModelo().isBlank()) {
            if (!texto.isEmpty()) {
                texto.append(" ");
            }
            texto.append(cita.getNombreModelo().trim());
        }

        return texto.isEmpty() ? "—" : texto.toString();
    }

    private static String textoContacto(Agenda cita) {
        if (cita == null) {
            return "—";
        }

        StringBuilder texto = new StringBuilder();
        if (cita.getTelefonoCliente() != null) {
            texto.append(cita.getTelefonoCliente());
        }
        if (cita.getCorreoCliente() != null
                && !cita.getCorreoCliente().isBlank()) {
            if (!texto.isEmpty()) {
                texto.append(" · ");
            }
            texto.append(cita.getCorreoCliente().trim());
        }

        return texto.isEmpty() ? "—" : texto.toString();
    }

    private static String textoNotas(Agenda cita) {
        if (cita == null || cita.getMotivo() == null) {
            return "—";
        }

        Motivo motivo = cita.getMotivo();
        return valorOTexto(motivo.getDescripcion(),
                valorOTexto(motivo.getNombreMotivo(), "—"));
    }

    private static String formatearEstado(EstadoAgenda estado) {
        return estado == null ? "—" : formatearEstado(estado.getNombreEstado());
    }

    private static String formatearEstado(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "—";
        }

        return switch (normalizarEstado(nombre)) {
            case "agendado" -> "Agendado";
            case "confirmado" -> "Confirmado";
            case "en_proceso" -> "En proceso";
            case "atendido" -> "Atendido";
            case "cancelado" -> "Cancelado";
            default -> capitalizar(nombre.replace('_', ' '));
        };
    }

    private static String formatearMotivo(Motivo motivo) {
        if (motivo == null || motivo.getNombreMotivo() == null
                || motivo.getNombreMotivo().isBlank()) {
            return "—";
        }

        String nombre = motivo.getNombreMotivo();
        return switch (normalizarEstado(nombre)) {
            case "mantencion" -> "Mantención";
            case "reparacion" -> "Reparación";
            case "diagnostico" -> "Diagnóstico";
            case "garantia" -> "Garantía";
            case "presupuesto" -> "Presupuesto";
            case "revision" -> "Revisión";
            default -> capitalizar(nombre.replace('_', ' '));
        };
    }

    private static String claseEstadoCita(EstadoAgenda estado) {
        if (estado == null) {
            return null;
        }

        return switch (normalizarEstado(estado.getNombreEstado())) {
            case "en_proceso" -> "week-appointment-en-proceso";
            case "atendido" -> "week-appointment-atendido";
            case "cancelado" -> "week-appointment-cancelado";
            default -> null;
        };
    }

    private static String formatearDuracion(Integer minutos) {
        if (minutos == null) {
            return "—";
        }
        if (minutos < 60) {
            return minutos + " min";
        }

        int horas = minutos / 60;
        int resto = minutos % 60;
        return resto == 0 ? horas + " h" : horas + " h " + resto + " min";
    }

    private static String formatearHora(OffsetDateTime fecha) {
        return fecha == null ? "—" : FORMATO_HORA.format(fecha);
    }

    private static String formatearFechaHora(OffsetDateTime fecha) {
        return fecha == null ? "—" : FORMATO_FECHA_HORA.format(fecha);
    }

    private static String nombreMes(YearMonth mes) {
        String nombre = mes.getMonth().getDisplayName(TextStyle.FULL, LOCALE_ES);
        return capitalizar(nombre) + " " + mes.getYear();
    }

    private static String nombreDia(LocalDate fecha) {
        String nombre = fecha.getDayOfWeek()
                .getDisplayName(TextStyle.FULL, LOCALE_ES);
        return capitalizar(nombre);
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

    private static String normalizarEstado(String nombre) {
        if (nombre == null) {
            return "";
        }
        return nombre.trim()
                .toLowerCase(Locale.ROOT)
                .replace(' ', '_')
                .replace('-', '_');
    }

    private EstadoAgenda buscarEstado(String nombre) {
        String buscado = normalizarEstado(nombre);
        for (EstadoAgenda estado : estados) {
            if (normalizarEstado(estado.getNombreEstado()).equals(buscado)) {
                return estado;
            }
        }
        return null;
    }

    private static boolean esOrdenActiva(String estado) {
        return EstadoOrden.PENDIENTE.equalsIgnoreCase(estado)
                || EstadoOrden.EN_PROCESO.equalsIgnoreCase(estado)
                || EstadoOrden.LISTO.equalsIgnoreCase(estado);
    }

    private static OffsetDateTime construirInicio(LocalDate fecha, LocalTime hora) {
        return LocalDateTime.of(fecha, hora)
                .atZone(ZoneId.systemDefault())
                .toOffsetDateTime();
    }

    private static LocalTime parsearHora(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("La hora es obligatoria.");
        }

        try {
            return LocalTime.parse(texto.trim(), FORMATO_HORA);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("La hora debe tener formato HH:mm.");
        }
    }

    private static GridPane crearGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(10.0);
        grid.setVgap(8.0);

        ColumnConstraints etiquetas = new ColumnConstraints();
        ColumnConstraints controles = new ColumnConstraints();
        controles.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(etiquetas, controles);

        return grid;
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
