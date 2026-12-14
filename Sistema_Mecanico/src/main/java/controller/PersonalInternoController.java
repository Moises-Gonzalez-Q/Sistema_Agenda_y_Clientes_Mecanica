package controller;

import dao.EmpleadoJdbcDAO;
import dao.ServiciosJdbcDAO;
import dao.TurnoJdbcDAO;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.mainmodels.Empleado;
import model.mainmodels.OrdenTrabajo;
import model.mainmodels.Turno;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Controller de la vista de Personal Interno.
 *
 * <p>Carga los empleados de la empresa con su turno y su orden actual, permite
 * registrarlos, editarlos, asignarles turnos y consultar su historial de
 * órdenes. No ejecuta SQL ni abre conexiones: toda la persistencia pasa por
 * {@link EmpleadoJdbcDAO}, {@link TurnoJdbcDAO} y {@link ServiciosJdbcDAO}.</p>
 */
public class PersonalInternoController {

    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale LOCALE_ES = Locale.forLanguageTag("es-CL");
    private static final List<String> CARGOS_VISIBLES =
            List.of("Técnico", "Administrativo", "Supervisor");
    private static final List<String> ESTADOS_VISIBLES =
            List.of("Disponible", "Ocupado", "Vacaciones", "Libre");
    private static final List<String> ESPECIALIDADES = List.of(
            "Mantenimiento",
            "Mecánica General",
            "Electricidad",
            "Frenos y Suspensión",
            "Chapa y Pintura",
            "Diagnóstico Computacional"
    );

    private final EmpleadoJdbcDAO empleadoDAO = new EmpleadoJdbcDAO();
    private final TurnoJdbcDAO turnoDAO = new TurnoJdbcDAO();
    private final ServiciosJdbcDAO serviciosDAO = new ServiciosJdbcDAO();

    private final ObservableList<Empleado> empleados = FXCollections.observableArrayList();
    private FilteredList<Empleado> empleadosFiltrados;

    @FXML
    private TextField tfBuscarPersonal;

    @FXML
    private TextField tfFiltrarPersonal;

    @FXML
    private Button btnRegistrarPersonal;

    @FXML
    private Button btnAsignarTurnos;

    @FXML
    private TableView<Empleado> tvPersonal;

    @FXML
    private TableColumn<Empleado, String> colIdEmpleado;

    @FXML
    private TableColumn<Empleado, String> colNombre;

    @FXML
    private TableColumn<Empleado, String> colRol;

    @FXML
    private TableColumn<Empleado, String> colEspecialidad;

    @FXML
    private TableColumn<Empleado, String> colTurno;

    @FXML
    private TableColumn<Empleado, String> colTelefono;

    @FXML
    private TableColumn<Empleado, String> colEstado;

    @FXML
    private TableColumn<Empleado, String> colOrdenActual;

    @FXML
    private Label lblTotalPersonal;

    @FXML
    private Label lblTecnicosActivos;

    @FXML
    private Label lblAdministrativos;

    @FXML
    private Label lblSupervisores;

    @FXML
    private Label lblDetalleNombre;

    @FXML
    private Label lblDetalleRol;

    @FXML
    private Label lblDetalleEspecialidad;

    @FXML
    private Label lblDetalleOrdenes;

    @FXML
    private Label lblDetalleOrdenesRendimiento;

    @FXML
    private Button btnEditarPerfil;

    @FXML
    private Button btnHistorialTrabajos;

    @FXML
    private void initialize() {
        configurarColumnas();
        configurarTabla();
        configurarAcciones();
        cargarEmpleados();
    }

    // ---------------------------------------------------------------------
    // Configuración de tabla y acciones
    // ---------------------------------------------------------------------

    private void configurarColumnas() {
        colIdEmpleado.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                String.valueOf(dato.getValue().getIdEmpleado())));
        colNombre.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                valorOTexto(dato.getValue().getNombreMecanico(), "—")));
        colRol.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearCargo(dato.getValue().getCargo())));
        colEspecialidad.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                valorOTexto(dato.getValue().getEspecialidad(), "—")));
        colTurno.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearTurno(dato.getValue())));
        colTelefono.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                valorOTexto(dato.getValue().getTelefono(), "—")));
        colEstado.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearEstadoVisible(dato.getValue())));
        colOrdenActual.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                dato.getValue().getIdOrdenActual() == null
                        ? "—"
                        : "#" + dato.getValue().getIdOrdenActual()));
    }

    private void configurarTabla() {
        empleadosFiltrados = new FilteredList<>(empleados, empleado -> true);
        tvPersonal.setItems(empleadosFiltrados);
        tvPersonal.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        tvPersonal.getSelectionModel().selectedItemProperty().addListener(
                (observable, anterior, seleccionado) -> mostrarDetalle(seleccionado));

        tfBuscarPersonal.textProperty().addListener(
                (observable, anterior, texto) -> aplicarFiltro());
        tfFiltrarPersonal.textProperty().addListener(
                (observable, anterior, texto) -> aplicarFiltro());

        deshabilitarAccionesDetalle();
    }

    private void configurarAcciones() {
        btnRegistrarPersonal.setOnAction(evento -> abrirDialogoRegistrar());
        btnAsignarTurnos.setOnAction(evento -> abrirDialogoAsignarTurno());
        btnEditarPerfil.setOnAction(evento -> abrirDialogoEditar());
        btnHistorialTrabajos.setOnAction(evento -> abrirDialogoHistorial());
    }

    private void aplicarFiltro() {
        if (empleadosFiltrados == null) {
            return;
        }

        String busqueda = texto(tfBuscarPersonal);
        String filtro = texto(tfFiltrarPersonal);

        empleadosFiltrados.setPredicate(empleado ->
                coincide(empleado, busqueda) && coincide(empleado, filtro));
    }

    private boolean coincide(Empleado empleado, String consulta) {
        if (consulta.isEmpty()) {
            return true;
        }

        return contiene(empleado.getNombreMecanico(), consulta)
                || contiene(empleado.getCargo(), consulta)
                || contiene(formatearCargo(empleado.getCargo()), consulta)
                || contiene(empleado.getEspecialidad(), consulta)
                || contiene(empleado.getTelefono(), consulta)
                || contiene(empleado.getCorreo(), consulta)
                || contiene(formatearTurno(empleado), consulta)
                || contiene(formatearEstadoVisible(empleado), consulta)
                || (empleado.getIdOrdenActual() != null
                    && String.valueOf(empleado.getIdOrdenActual()).contains(consulta));
    }

    private static String texto(TextField campo) {
        return campo == null || campo.getText() == null
                ? ""
                : campo.getText().trim().toLowerCase(Locale.ROOT);
    }

    // ---------------------------------------------------------------------
    // Carga y estadísticas
    // ---------------------------------------------------------------------

    private void cargarEmpleados() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();

        if (sesion == null) {
            empleados.clear();
            aplicarFiltro();
            actualizarEstadisticas();
            mostrarDetalle(null);
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        try {
            empleados.setAll(empleadoDAO.listarEmpleadosConOrdenActual(
                    sesion.getIdEmpresa()));
            aplicarFiltro();
            actualizarEstadisticas();
            mostrarDetalle(null);
        } catch (RuntimeException e) {
            empleados.clear();
            aplicarFiltro();
            actualizarEstadisticas();
            mostrarDetalle(null);
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar personal",
                    "No se pudieron cargar los empleados de la empresa.");
            e.printStackTrace();
        }
    }

    private void actualizarEstadisticas() {
        long tecnicos = empleados.stream()
                .filter(empleado -> empleado.isActivo()
                        && Empleado.CARGO_TECNICO.equals(empleado.getCargo()))
                .count();
        long administrativos = empleados.stream()
                .filter(empleado -> Empleado.CARGO_ADMINISTRATIVO.equals(
                        empleado.getCargo()))
                .count();
        long supervisores = empleados.stream()
                .filter(empleado -> Empleado.CARGO_SUPERVISOR.equals(
                        empleado.getCargo()))
                .count();

        lblTotalPersonal.setText(String.valueOf(empleados.size()));
        lblTecnicosActivos.setText(String.valueOf(tecnicos));
        lblAdministrativos.setText(String.valueOf(administrativos));
        lblSupervisores.setText(String.valueOf(supervisores));
    }

    private void seleccionarEmpleado(long idEmpleado) {
        if (idEmpleado <= 0) {
            return;
        }

        if (tfBuscarPersonal != null) {
            tfBuscarPersonal.clear();
        }
        if (tfFiltrarPersonal != null) {
            tfFiltrarPersonal.clear();
        }
        if (empleadosFiltrados != null) {
            empleadosFiltrados.setPredicate(empleado -> true);
        }

        for (Empleado empleado : empleados) {
            if (empleado.getIdEmpleado() == idEmpleado) {
                tvPersonal.getSelectionModel().select(empleado);
                tvPersonal.scrollTo(empleado);
                return;
            }
        }
    }

    // ---------------------------------------------------------------------
    // Ficha del empleado
    // ---------------------------------------------------------------------

    private void mostrarDetalle(Empleado empleado) {
        if (empleado == null) {
            lblDetalleNombre.setText("Selecciona un empleado");
            lblDetalleRol.setText("—");
            lblDetalleEspecialidad.setText("Especialidad: —");
            lblDetalleOrdenes.setText("Órdenes asignadas: —");
            lblDetalleOrdenesRendimiento.setText("—");
            deshabilitarAccionesDetalle();
            return;
        }

        lblDetalleNombre.setText(valorOTexto(empleado.getNombreMecanico(), "—"));
        lblDetalleRol.setText(formatearCargo(empleado.getCargo())
                + " · " + formatearEstadoVisible(empleado));
        lblDetalleEspecialidad.setText("Especialidad: "
                + valorOTexto(empleado.getEspecialidad(), "—"));
        lblDetalleOrdenes.setText("Órdenes asignadas: "
                + empleado.getOrdenesAsignadas());
        lblDetalleOrdenesRendimiento.setText(
                String.valueOf(empleado.getOrdenesAsignadas()));
        habilitarAccionesDetalle();
    }

    private void habilitarAccionesDetalle() {
        btnEditarPerfil.setDisable(false);
        btnHistorialTrabajos.setDisable(false);
    }

    private void deshabilitarAccionesDetalle() {
        btnEditarPerfil.setDisable(true);
        btnHistorialTrabajos.setDisable(true);
    }

    // ---------------------------------------------------------------------
    // Registrar y editar personal
    // ---------------------------------------------------------------------

    private void abrirDialogoRegistrar() {
        long idEmpresa = obtenerIdEmpresa();
        if (idEmpresa <= 0) {
            return;
        }

        List<Turno> turnos;
        try {
            turnos = turnoDAO.listarTurnos();
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar turnos",
                    "No se pudieron cargar los turnos de la empresa.");
            e.printStackTrace();
            return;
        }

        FormularioEmpleado formulario = new FormularioEmpleado(turnos);
        formulario.limpiar();

        Dialog<ButtonType> dialogo = crearDialogoEstilizado(
                "Registrar Personal",
                formulario.contenido("Registrar Personal",
                        "Completa los datos del nuevo empleado."));
        ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(guardar, cancelar);
        dialogo.getDialogPane().setPrefWidth(640);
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
            Empleado empleado = formulario.construir(0, idEmpresa);
            long idEmpleado = empleadoDAO.registrarEmpleado(empleado, idEmpresa);
            cargarEmpleados();
            seleccionarEmpleado(idEmpleado);

            mostrarAlerta(Alert.AlertType.INFORMATION, "Personal registrado",
                    "El empleado se registró correctamente con ID "
                            + idEmpleado + ".");
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al registrar",
                    "No se pudo registrar el empleado.");
            e.printStackTrace();
        }
    }

    private void abrirDialogoEditar() {
        Empleado seleccionado = tvPersonal.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Empleado no seleccionado",
                    "Selecciona un empleado para editar su perfil.");
            return;
        }

        long idEmpresa = obtenerIdEmpresa();
        if (idEmpresa <= 0) {
            return;
        }

        List<Turno> turnos;
        try {
            turnos = turnoDAO.listarTurnos();
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar turnos",
                    "No se pudieron cargar los turnos de la empresa.");
            e.printStackTrace();
            return;
        }

        FormularioEmpleado formulario = new FormularioEmpleado(turnos);
        formulario.cargar(seleccionado);

        Dialog<ButtonType> dialogo = crearDialogoEstilizado(
                "Editar Perfil",
                formulario.contenido("Editar Perfil",
                        "Actualiza el perfil de "
                                + seleccionado.getNombreMecanico() + "."));
        ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(guardar, cancelar);
        dialogo.getDialogPane().setPrefWidth(640);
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
            Empleado actualizado = formulario.construir(
                    seleccionado.getIdEmpleado(), idEmpresa);
            boolean guardado = empleadoDAO.actualizarEmpleado(actualizado, idEmpresa);

            if (!guardado) {
                mostrarAlerta(Alert.AlertType.WARNING, "Sin cambios",
                        "No se encontró el empleado en la empresa actual.");
                return;
            }

            cargarEmpleados();
            seleccionarEmpleado(seleccionado.getIdEmpleado());

            mostrarAlerta(Alert.AlertType.INFORMATION, "Perfil actualizado",
                    "Los datos del empleado se actualizaron correctamente.");
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al actualizar",
                    "No se pudo actualizar el empleado.");
            e.printStackTrace();
        }
    }

    // ---------------------------------------------------------------------
    // Asignar turno
    // ---------------------------------------------------------------------

    private void abrirDialogoAsignarTurno() {
        long idEmpresa = obtenerIdEmpresa();
        if (idEmpresa <= 0) {
            return;
        }
        if (empleados.isEmpty()) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Sin personal",
                    "Registra al menos un empleado antes de asignar turnos.");
            return;
        }

        List<Turno> turnos;
        try {
            turnos = turnoDAO.listarTurnos();
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar turnos",
                    "No se pudieron cargar los turnos.");
            e.printStackTrace();
            return;
        }

        ComboBox<Empleado> comboEmpleado = new ComboBox<>(
                FXCollections.observableArrayList(empleados));
        comboEmpleado.setConverter(converterEmpleado());
        comboEmpleado.setMaxWidth(Double.MAX_VALUE);

        Empleado preseleccionado = tvPersonal.getSelectionModel().getSelectedItem();
        if (preseleccionado != null) {
            comboEmpleado.setValue(preseleccionado);
        } else {
            comboEmpleado.getSelectionModel().selectFirst();
        }

        ComboBox<Turno> comboTurno = new ComboBox<>(
                FXCollections.observableArrayList(turnos));
        comboTurno.setConverter(converterTurno());
        comboTurno.setPromptText("Selecciona un turno");
        comboTurno.setMaxWidth(Double.MAX_VALUE);

        if (preseleccionado != null && preseleccionado.getIdTurno() != null) {
            for (Turno turno : comboTurno.getItems()) {
                if (turno.getIdTurno() == preseleccionado.getIdTurno()) {
                    comboTurno.setValue(turno);
                    break;
                }
            }
        }
        if (comboTurno.getValue() == null && !comboTurno.getItems().isEmpty()) {
            comboTurno.getSelectionModel().selectFirst();
        }

        Button nuevoTurno = new Button("Nuevo turno");
        nuevoTurno.setOnAction(evento -> {
            Optional<Turno> creado = abrirDialogoNuevoTurno();
            if (creado.isEmpty()) {
                return;
            }

            try {
                List<Turno> actualizados = turnoDAO.listarTurnos();
                comboTurno.getItems().setAll(actualizados);

                for (Turno turno : comboTurno.getItems()) {
                    if (turno.getIdTurno() == creado.get().getIdTurno()) {
                        comboTurno.setValue(turno);
                        return;
                    }
                }
                comboTurno.setValue(creado.get());
            } catch (RuntimeException e) {
                mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar turnos",
                        "No se pudieron recargar los turnos.");
                e.printStackTrace();
            }
        });

        comboEmpleado.getStyleClass().add("form-field");
        comboTurno.getStyleClass().add("form-field");
        nuevoTurno.getStyleClass().add("button-secondary-xs");

        GridPane formulario = crearGrid();
        formulario.addRow(0, etiquetaFormulario("Empleado:"), comboEmpleado);
        formulario.addRow(1, etiquetaFormulario("Turno:"), comboTurno);
        GridPane.setHgrow(comboEmpleado, Priority.ALWAYS);
        GridPane.setHgrow(comboTurno, Priority.ALWAYS);

        VBox seccion = crearSeccionFormulario("Asignación de turno", formulario);
        HBox acciones = new HBox(nuevoTurno);
        acciones.setAlignment(Pos.CENTER_RIGHT);
        seccion.getChildren().add(acciones);

        VBox contenido = crearPopupFormulario("Asignar Turno",
                "Selecciona el empleado y el turno que se le asignará.",
                520.0, 260.0, seccion);

        Dialog<ButtonType> dialogo = crearDialogoEstilizado(
                "Asignar Turno", contenido);
        ButtonType asignar = new ButtonType("Asignar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(asignar, cancelar);
        dialogo.getDialogPane().setPrefWidth(560);
        aplicarEstiloBotones(dialogo, asignar, cancelar);

        Button botonAsignar = (Button) dialogo.getDialogPane().lookupButton(asignar);
        botonAsignar.addEventFilter(ActionEvent.ACTION, evento -> {
            if (comboEmpleado.getValue() == null) {
                evento.consume();
                mostrarAlerta(Alert.AlertType.WARNING, "Datos incompletos",
                        "Selecciona un empleado.");
            } else if (comboTurno.getValue() == null) {
                evento.consume();
                mostrarAlerta(Alert.AlertType.WARNING, "Datos incompletos",
                        "Selecciona un turno o crea uno nuevo.");
            }
        });

        Optional<ButtonType> resultado = dialogo.showAndWait();
        if (resultado.isEmpty() || resultado.get() != asignar) {
            return;
        }

        try {
            Empleado empleado = comboEmpleado.getValue();
            Turno turno = comboTurno.getValue();

            empleado.setIdTurno(turno.getIdTurno());
            boolean guardado = empleadoDAO.actualizarEmpleado(empleado, idEmpresa);

            if (!guardado) {
                mostrarAlerta(Alert.AlertType.WARNING, "Sin cambios",
                        "No se encontró el empleado en la empresa actual.");
                return;
            }

            cargarEmpleados();
            seleccionarEmpleado(empleado.getIdEmpleado());

            mostrarAlerta(Alert.AlertType.INFORMATION, "Turno asignado",
                    "El turno " + turno.getNombreTurno()
                            + " se asignó correctamente.");
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al asignar",
                    "No se pudo asignar el turno.");
            e.printStackTrace();
        }
    }

    private Optional<Turno> abrirDialogoNuevoTurno() {
        TextField nombre = new TextField();
        nombre.setPromptText("Ej. Mañana");
        TextField inicio = new TextField();
        inicio.setPromptText("08:00");
        TextField fin = new TextField();
        fin.setPromptText("16:00");

        GridPane formulario = crearGrid();
        formulario.addRow(0, etiquetaFormulario("Nombre:"), nombre);
        formulario.addRow(1, etiquetaFormulario("Hora inicio:"), inicio);
        formulario.addRow(2, etiquetaFormulario("Hora fin:"), fin);

        for (var control : List.of(nombre, inicio, fin)) {
            control.getStyleClass().add("form-field");
            control.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(control, Priority.ALWAYS);
        }

        VBox seccion = crearSeccionFormulario("Datos del turno", formulario);
        VBox contenido = crearPopupFormulario("Nuevo Turno",
                "Define el nombre y el horario del turno.",
                400.0, 220.0, seccion);

        Dialog<ButtonType> dialogo = crearDialogoEstilizado(
                "Nuevo Turno", contenido);
        ButtonType crear = new ButtonType("Crear", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(crear, cancelar);
        dialogo.getDialogPane().setPrefWidth(460);
        aplicarEstiloBotones(dialogo, crear, cancelar);

        Button botonCrear = (Button) dialogo.getDialogPane().lookupButton(crear);
        botonCrear.addEventFilter(ActionEvent.ACTION, evento -> {
            String error = validarTurno(
                    nombre.getText(), inicio.getText(), fin.getText());
            if (error != null) {
                evento.consume();
                mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", error);
            }
        });

        Optional<ButtonType> resultado = dialogo.showAndWait();
        if (resultado.isEmpty() || resultado.get() != crear) {
            return Optional.empty();
        }

        try {
            Turno turno = new Turno();
            turno.setNombreTurno(nombre.getText().trim());
            turno.setHoraInicio(parsearHora(inicio.getText()));
            turno.setHoraFin(parsearHora(fin.getText()));

            long idTurno = turnoDAO.registrarTurno(turno);
            mostrarAlerta(Alert.AlertType.INFORMATION, "Turno creado",
                    "El turno se registró con ID " + idTurno + ".");
            return Optional.of(turno);
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
            return Optional.empty();
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al registrar",
                    "No se pudo registrar el turno.");
            e.printStackTrace();
            return Optional.empty();
        }
    }

    private static String validarTurno(String nombre, String inicio, String fin) {
        try {
            Turno turno = new Turno();
            turno.setNombreTurno(nombre == null ? null : nombre.trim());
            turno.setHoraInicio(parsearHora(inicio));
            turno.setHoraFin(parsearHora(fin));
            turno.validar();
            return null;
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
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

    // ---------------------------------------------------------------------
    // Historial de trabajos
    // ---------------------------------------------------------------------

    private void abrirDialogoHistorial() {
        Empleado seleccionado = tvPersonal.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Empleado no seleccionado",
                    "Selecciona un empleado para ver su historial.");
            return;
        }

        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        List<OrdenTrabajo> ordenes;
        try {
            ordenes = serviciosDAO.listarOrdenes(sesion.getIdEmpresa())
                    .stream()
                    .filter(orden -> orden.getIdEmpleado()
                            == seleccionado.getIdEmpleado())
                    .toList();
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar historial",
                    "No se pudieron cargar las órdenes del empleado.");
            e.printStackTrace();
            return;
        }

        if (ordenes.isEmpty()) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Sin historial",
                    "El empleado " + seleccionado.getNombreMecanico()
                            + " no tiene órdenes de trabajo registradas.");
            return;
        }

        TableView<OrdenTrabajo> tabla = new TableView<>();
        tabla.setItems(FXCollections.observableArrayList(ordenes));
        tabla.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<OrdenTrabajo, String> colOrden = new TableColumn<>("Orden #");
        colOrden.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                String.valueOf(dato.getValue().getIdOrdenTrabajo())));

        TableColumn<OrdenTrabajo, String> colIngreso = new TableColumn<>("Ingreso");
        colIngreso.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearFecha(dato.getValue().getFechaIngreso())));

        TableColumn<OrdenTrabajo, String> colEntrega = new TableColumn<>("Entrega");
        colEntrega.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearFecha(dato.getValue().getFechaEntrega())));

        TableColumn<OrdenTrabajo, String> colVehiculo = new TableColumn<>("Vehículo");
        colVehiculo.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                textoVehiculo(dato.getValue())));

        TableColumn<OrdenTrabajo, String> colServicio = new TableColumn<>("Servicio");
        colServicio.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                valorOTexto(dato.getValue().getNombreServicio(), "—")));

        TableColumn<OrdenTrabajo, String> colEstado = new TableColumn<>("Estado");
        colEstado.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearEstadoOrden(dato.getValue().getEstado())));

        TableColumn<OrdenTrabajo, String> colPrioridad = new TableColumn<>("Prioridad");
        colPrioridad.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearPrioridad(dato.getValue().getPrioridad())));

        TableColumn<OrdenTrabajo, String> colAvance = new TableColumn<>("Avance");
        colAvance.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearAvance(dato.getValue().getPorcentajeAvance())));

        TableColumn<OrdenTrabajo, String> colCosto = new TableColumn<>("Costo");
        colCosto.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearPrecio(dato.getValue().getCostoEstimado())));

        tabla.getColumns().addAll(List.of(colOrden, colIngreso, colEntrega,
                colVehiculo, colServicio, colEstado, colPrioridad, colAvance,
                colCosto));
        tabla.setPrefHeight(340.0);
        tabla.setMaxWidth(Double.MAX_VALUE);
        tabla.getStyleClass().add("view-table");

        VBox seccion = crearSeccionFormulario("Órdenes registradas", tabla);
        VBox contenido = crearPopupFormulario("Historial de Trabajos",
                "Órdenes de " + seleccionado.getNombreMecanico() + ".",
                820.0, 400.0, seccion);

        Dialog<ButtonType> dialogo = crearDialogoEstilizado(
                "Historial de Trabajos", contenido);

        ButtonType cerrar = new ButtonType("Cerrar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().add(cerrar);
        dialogo.getDialogPane().setPrefWidth(880);

        Button botonCerrar = (Button) dialogo.getDialogPane().lookupButton(cerrar);
        if (botonCerrar != null) {
            botonCerrar.getStyleClass().add("button-primary");
        }

        dialogo.showAndWait();
    }

    // ---------------------------------------------------------------------
    // Formulario de empleado
    // ---------------------------------------------------------------------

    private static final class FormularioEmpleado {

        private final TextField nombre = new TextField();
        private final ComboBox<String> cargo = new ComboBox<>();
        private final ComboBox<String> especialidad = new ComboBox<>();
        private final ComboBox<Turno> turno = new ComboBox<>();
        private final TextField telefono = new TextField();
        private final TextField correo = new TextField();
        private final ComboBox<String> estado = new ComboBox<>();
        private final CheckBox activo = new CheckBox("Activo");

        /** Fecha original en edición; null en alta para asignar la fecha actual al guardar. */
        private LocalDate fechaIngresoOriginal;

        private FormularioEmpleado(List<Turno> turnos) {
            nombre.setPromptText("Nombre completo");
            telefono.setPromptText("Teléfono");
            correo.setPromptText("Correo");

            cargo.setItems(FXCollections.observableArrayList(CARGOS_VISIBLES));
            cargo.setPromptText("Selecciona el cargo");
            especialidad.setItems(
                    FXCollections.observableArrayList(ESPECIALIDADES));
            especialidad.setPromptText("Selecciona una especialidad");
            estado.setItems(FXCollections.observableArrayList(ESTADOS_VISIBLES));
            estado.setPromptText("Selecciona el estado");

            turno.setItems(FXCollections.observableArrayList(turnos));
            turno.setPromptText("Sin turno");
            turno.setConverter(new StringConverter<>() {
                @Override
                public String toString(Turno valor) {
                    return formatearTurno(valor);
                }

                @Override
                public Turno fromString(String texto) {
                    return null;
                }
            });

            activo.setSelected(true);
        }

        private VBox contenido(String titulo, String subtitulo) {
            GridPane grid = crearGrid();

            int fila = 0;
            grid.addRow(fila++, etiquetaFormulario("Nombre:"), nombre);
            grid.addRow(fila++, etiquetaFormulario("Cargo:"), cargo);
            grid.addRow(fila++, etiquetaFormulario("Especialidad:"), especialidad);
            grid.addRow(fila++, etiquetaFormulario("Turno:"), turno);
            grid.addRow(fila++, etiquetaFormulario("Teléfono:"), telefono);
            grid.addRow(fila++, etiquetaFormulario("Correo:"), correo);
            grid.addRow(fila++, etiquetaFormulario("Estado:"), estado);
            grid.addRow(fila, etiquetaFormulario("Activo:"), activo);

            for (var control : List.of(nombre, cargo, especialidad, turno,
                    telefono, correo, estado)) {
                control.getStyleClass().add("form-field");
                control.setMaxWidth(Double.MAX_VALUE);
                GridPane.setHgrow(control, Priority.ALWAYS);
            }

            VBox seccion = crearSeccionFormulario("Datos del empleado", grid);
            return crearPopupFormulario(titulo, subtitulo, 600.0, 400.0, seccion);
        }

        private void cargar(Empleado empleado) {
            nombre.setText(empleado.getNombreMecanico() == null
                    ? "" : empleado.getNombreMecanico());
            cargo.setValue(etiquetaCargo(empleado.getCargo()));

            String especialidadValor = empleado.getEspecialidad();
            if (especialidadValor != null
                    && !especialidad.getItems().contains(especialidadValor)) {
                especialidad.getItems().add(especialidadValor);
            }
            especialidad.setValue(especialidadValor);

            turno.setValue(buscarTurno(empleado.getIdTurno()));
            telefono.setText(empleado.getTelefono() == null
                    ? "" : empleado.getTelefono());
            correo.setText(empleado.getCorreo() == null
                    ? "" : empleado.getCorreo());
            estado.setValue(etiquetaEstado(empleado.getEstadoPersonal()));
            fechaIngresoOriginal = empleado.getFechaIngreso() == null
                    ? LocalDate.now()
                    : empleado.getFechaIngreso();
            activo.setSelected(empleado.isActivo());
        }

        private void limpiar() {
            nombre.clear();
            cargo.setValue("Técnico");
            especialidad.getSelectionModel().clearSelection();
            turno.setValue(null);
            telefono.clear();
            correo.clear();
            estado.setValue("Disponible");
            fechaIngresoOriginal = null;
            activo.setSelected(true);
        }

        private String validar() {
            try {
                construir(0, 0).validar();
                return null;
            } catch (IllegalArgumentException e) {
                return e.getMessage();
            }
        }

        private Empleado construir(long idEmpleado, long idEmpresa) {
            Empleado empleado = new Empleado();
            empleado.setIdEmpleado(idEmpleado);
            empleado.setIdEmpresa(idEmpresa);
            empleado.setNombreMecanico(nombre.getText() == null
                    ? ""
                    : nombre.getText().trim());
            empleado.setCargo(mapearCargo(cargo.getValue()));
            empleado.setEspecialidad(textoOpcional(especialidad.getValue()));
            empleado.setIdTurno(turno.getValue() == null
                    ? null
                    : turno.getValue().getIdTurno());
            empleado.setTelefono(textoOpcional(telefono.getText()));
            empleado.setCorreo(textoOpcional(correo.getText()));
            empleado.setEstadoPersonal(mapearEstado(estado.getValue()));
            empleado.setFechaIngreso(fechaIngresoOriginal == null
                    ? LocalDate.now()
                    : fechaIngresoOriginal);
            empleado.setActivo(activo.isSelected());
            return empleado;
        }

        private Turno buscarTurno(Long idTurno) {
            if (idTurno == null) {
                return null;
            }

            for (Turno turno : turno.getItems()) {
                if (turno.getIdTurno() == idTurno) {
                    return turno;
                }
            }
            return null;
        }
    }

    // ---------------------------------------------------------------------
    // Utilidades de formato
    // ---------------------------------------------------------------------

    private static String formatearCargo(String cargo) {
        if (cargo == null || cargo.isBlank()) {
            return "—";
        }

        return switch (cargo.trim().toLowerCase(Locale.ROOT)) {
            case Empleado.CARGO_TECNICO -> "Técnico";
            case Empleado.CARGO_ADMINISTRATIVO -> "Administrativo";
            case Empleado.CARGO_SUPERVISOR -> "Supervisor";
            default -> cargo.trim();
        };
    }

    private static String etiquetaCargo(String cargo) {
        if (cargo == null || cargo.isBlank()) {
            return null;
        }

        return switch (cargo.trim().toLowerCase(Locale.ROOT)) {
            case Empleado.CARGO_TECNICO -> "Técnico";
            case Empleado.CARGO_ADMINISTRATIVO -> "Administrativo";
            case Empleado.CARGO_SUPERVISOR -> "Supervisor";
            default -> cargo.trim();
        };
    }

    private static String mapearCargo(String etiqueta) {
        if (etiqueta == null || etiqueta.isBlank()) {
            return null;
        }

        return switch (etiqueta.trim()) {
            case "Técnico" -> Empleado.CARGO_TECNICO;
            case "Administrativo" -> Empleado.CARGO_ADMINISTRATIVO;
            case "Supervisor" -> Empleado.CARGO_SUPERVISOR;
            default -> etiqueta.trim();
        };
    }

    private static String formatearEstado(String estado) {
        if (estado == null || estado.isBlank()) {
            return "—";
        }

        return switch (estado.trim().toLowerCase(Locale.ROOT)) {
            case Empleado.ESTADO_DISPONIBLE -> "Disponible";
            case Empleado.ESTADO_OCUPADO -> "Ocupado";
            case Empleado.ESTADO_VACACIONES -> "Vacaciones";
            case Empleado.ESTADO_LIBRE -> "Libre";
            default -> estado.trim();
        };
    }

    private static String etiquetaEstado(String estado) {
        if (estado == null || estado.isBlank()) {
            return null;
        }

        return switch (estado.trim().toLowerCase(Locale.ROOT)) {
            case Empleado.ESTADO_DISPONIBLE -> "Disponible";
            case Empleado.ESTADO_OCUPADO -> "Ocupado";
            case Empleado.ESTADO_VACACIONES -> "Vacaciones";
            case Empleado.ESTADO_LIBRE -> "Libre";
            default -> estado.trim();
        };
    }

    private static String mapearEstado(String etiqueta) {
        if (etiqueta == null || etiqueta.isBlank()) {
            return null;
        }

        return switch (etiqueta.trim()) {
            case "Disponible" -> Empleado.ESTADO_DISPONIBLE;
            case "Ocupado" -> Empleado.ESTADO_OCUPADO;
            case "Vacaciones" -> Empleado.ESTADO_VACACIONES;
            case "Libre" -> Empleado.ESTADO_LIBRE;
            default -> etiqueta.trim();
        };
    }

    private static String formatearEstadoVisible(Empleado empleado) {
        if (empleado == null) {
            return "—";
        }
        return empleado.isActivo()
                ? formatearEstado(empleado.getEstadoPersonal())
                : "Inactivo";
    }

    private static String formatearTurno(Empleado empleado) {
        if (empleado == null) {
            return "—";
        }
        return formatearTurno(empleado.getNombreTurno(),
                empleado.getHoraInicio(), empleado.getHoraFin());
    }

    private static String formatearTurno(Turno turno) {
        if (turno == null) {
            return "";
        }
        return formatearTurno(turno.getNombreTurno(),
                turno.getHoraInicio(), turno.getHoraFin());
    }

    private static String formatearTurno(String nombre, LocalTime inicio,
                                         LocalTime fin) {
        if (nombre == null && inicio == null && fin == null) {
            return "—";
        }

        StringBuilder texto = new StringBuilder(
                nombre == null || nombre.isBlank() ? "Turno" : nombre.trim());
        if (inicio != null && fin != null) {
            texto.append(" (")
                    .append(FORMATO_HORA.format(inicio))
                    .append("–")
                    .append(FORMATO_HORA.format(fin))
                    .append(")");
        }
        return texto.toString();
    }

    private static String formatearEstadoOrden(String estado) {
        if (estado == null || estado.isBlank()) {
            return "—";
        }

        return switch (estado.trim().toLowerCase(Locale.ROOT)) {
            case "pendiente" -> "Pendiente";
            case "en_proceso" -> "En proceso";
            case "listo" -> "Listo";
            case "entregado" -> "Entregado";
            case "cancelado" -> "Cancelado";
            default -> estado.trim();
        };
    }

    private static String formatearPrioridad(String prioridad) {
        if (prioridad == null || prioridad.isBlank()) {
            return "—";
        }

        return switch (prioridad.trim().toLowerCase(Locale.ROOT)) {
            case "alta" -> "Alta";
            case "media" -> "Media";
            case "baja" -> "Baja";
            default -> prioridad.trim();
        };
    }

    private static String formatearFecha(LocalDate fecha) {
        return fecha == null ? "—" : FORMATO_FECHA.format(fecha);
    }

    private static String formatearPrecio(BigDecimal valor) {
        if (valor == null) {
            return "—";
        }

        NumberFormat formato = NumberFormat.getNumberInstance(LOCALE_ES);
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        return "$" + formato.format(valor);
    }

    private static String formatearAvance(Integer avance) {
        return avance == null ? "—" : avance + "%";
    }

    private static String textoVehiculo(OrdenTrabajo orden) {
        if (orden == null) {
            return "—";
        }

        StringBuilder texto = new StringBuilder();
        if (orden.getPatenteVehiculo() != null
                && !orden.getPatenteVehiculo().isBlank()) {
            texto.append(orden.getPatenteVehiculo().trim());
        }
        if (orden.getNombreMarca() != null
                && !orden.getNombreMarca().isBlank()) {
            if (!texto.isEmpty()) {
                texto.append(" · ");
            }
            texto.append(orden.getNombreMarca().trim());
        }
        if (orden.getNombreModelo() != null
                && !orden.getNombreModelo().isBlank()) {
            if (!texto.isEmpty()) {
                texto.append(" ");
            }
            texto.append(orden.getNombreModelo().trim());
        }

        return texto.isEmpty() ? "—" : texto.toString();
    }

    private static String valorOTexto(String valor, String defecto) {
        return valor == null || valor.isBlank() ? defecto : valor;
    }

    private static String textoOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private static boolean contiene(String valor, String busqueda) {
        return valor != null
                && valor.toLowerCase(Locale.ROOT).contains(busqueda);
    }

    // ---------------------------------------------------------------------
    // Utilidades de diálogo
    // ---------------------------------------------------------------------

    private static StringConverter<Empleado> converterEmpleado() {
        return new StringConverter<>() {
            @Override
            public String toString(Empleado empleado) {
                if (empleado == null) {
                    return "";
                }
                return valorOTexto(empleado.getNombreMecanico(),
                        "Empleado " + empleado.getIdEmpleado())
                        + " · " + formatearCargo(empleado.getCargo());
            }

            @Override
            public Empleado fromString(String texto) {
                return null;
            }
        };
    }

    private static StringConverter<Turno> converterTurno() {
        return new StringConverter<>() {
            @Override
            public String toString(Turno turno) {
                return formatearTurno(turno);
            }

            @Override
            public Turno fromString(String texto) {
                return null;
            }
        };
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

    private Dialog<ButtonType> crearDialogoEstilizado(String titulo, VBox contenido) {
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle(titulo);
        dialogo.setHeaderText(null);

        if (tvPersonal.getScene() != null) {
            dialogo.initOwner(tvPersonal.getScene().getWindow());
        }

        DialogPane panel = dialogo.getDialogPane();
        panel.getStyleClass().add("form-dialog");

        var hoja = PersonalInternoController.class.getResource(
                "/styles/comun/vistas-formularios.css");
        if (hoja != null) {
            panel.getStylesheets().add(hoja.toExternalForm());
        }

        panel.setContent(contenido);
        return dialogo;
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

    private static GridPane crearGrid() {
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

    private long obtenerIdEmpresa() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return -1;
        }
        return sesion.getIdEmpresa();
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
