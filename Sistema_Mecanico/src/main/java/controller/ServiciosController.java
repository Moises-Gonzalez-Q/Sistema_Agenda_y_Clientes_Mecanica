package controller;

import dao.EmpleadoJdbcDAO;
import dao.ServiciosJdbcDAO;
import dao.VehiculoJdbcDAO;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.mainmodels.Automovil;
import model.mainmodels.Empleado;
import model.mainmodels.EstadoOrden;
import model.mainmodels.OrdenTrabajo;
import model.mainmodels.PrioridadOrden;
import model.mainmodels.Servicio;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Controller de la vista de Servicios.
 *
 * <p>La vista trabaja contra la base de datos a través de {@link ServiciosJdbcDAO}.
 * El código de un servicio es su {@code id_servicio}, que la base genera de forma
 * automática; por eso el formulario no lo pide. El alta y la edición se hacen en
 * diálogos y, después de cada escritura, las colecciones se recargan desde la
 * base (regla de refresco).</p>
 *
 * <p>La columna «Categoría» muestra la categoría del servicio. La tabla
 * {@code servicio} no tiene una columna de categoría propia; se usa
 * {@code tipo_mantenimiento} con códigos cortos (mantenimiento,
 * mecanica_general, electricidad, etc.) y este controller los traduce a las
 * etiquetas visibles. Los botones de categoría filtran por la categoría
 * seleccionada.</p>
 *
 * <p>Se usan códigos cortos porque {@code tipo_mantenimiento} es
 * {@code VARCHAR(20)} y la etiqueta «Diagnóstico Computacional» supera ese
 * largo. Si más adelante se quiere guardar la etiqueta completa en la base,
 * hace falta ampliar la columna con una migración.</p>
 *
 * <p>La vista también permite dar de alta una orden de trabajo desde un diálogo.
 * La orden se guarda en la base y, al recargar, se selecciona en la tabla de
 * órdenes activas.</p>
 */
public class ServiciosController {

    private record CategoriaServicio(String codigo, String etiqueta) {
    }

    private static final String TITULO_PENDIENTE = "Acción pendiente";
    private static final String MENSAJE_PENDIENTE =
            "Esta acción se implementará en el siguiente paso.";
    private static final Locale LOCALE_ES = Locale.forLanguageTag("es-CL");
    private static final DateTimeFormatter FORMATO_FECHA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final List<CategoriaServicio> CATEGORIAS = List.of(
            new CategoriaServicio("mantenimiento", "Mantenimiento"),
            new CategoriaServicio("mecanica_general", "Mecánica General"),
            new CategoriaServicio("electricidad", "Electricidad"),
            new CategoriaServicio("frenos_suspension", "Frenos y Suspensión"),
            new CategoriaServicio("chapa_pintura", "Chapa y Pintura"),
            new CategoriaServicio("diagnostico", "Diagnóstico Computacional")
    );
    private static final List<String> ETIQUETAS_CATEGORIA =
            CATEGORIAS.stream().map(CategoriaServicio::etiqueta).toList();
    private static final List<String> ESTADOS_ORDEN =
            List.of("Pendiente", "En proceso", "Listo");
    private static final List<String> PRIORIDADES_ORDEN =
            List.of("Alta", "Media", "Baja");

    private final ServiciosJdbcDAO serviciosDAO = new ServiciosJdbcDAO();
    private final VehiculoJdbcDAO vehiculoDAO = new VehiculoJdbcDAO();
    private final EmpleadoJdbcDAO empleadoDAO = new EmpleadoJdbcDAO();
    private final ObservableList<Servicio> servicios = FXCollections.observableArrayList();
    private final ObservableList<OrdenTrabajo> ordenes = FXCollections.observableArrayList();
    private final Map<String, Button> botonesCategoria = new LinkedHashMap<>();

    private FilteredList<Servicio> serviciosFiltrados;
    private String categoriaActiva;

    @FXML
    private TextField tfBuscar;

    @FXML
    private Button btnNuevoServicio;

    @FXML
    private Button btnNuevaOrden;

    @FXML
    private Button btnCategorias;

    @FXML
    private Button btnCatMantenimiento;

    @FXML
    private Button btnCatMecanica;

    @FXML
    private Button btnCatElectricidad;

    @FXML
    private Button btnCatFrenos;

    @FXML
    private Button btnCatChapa;

    @FXML
    private Button btnCatDiagnostico;

    @FXML
    private TableView<Servicio> tvServicios;

    @FXML
    private TableColumn<Servicio, String> colCodigo;

    @FXML
    private TableColumn<Servicio, String> colNombreServicio;

    @FXML
    private TableColumn<Servicio, String> colCategoria;

    @FXML
    private TableColumn<Servicio, String> colTiempo;

    @FXML
    private TableColumn<Servicio, String> colPrecio;

    @FXML
    private TableColumn<Servicio, String> colRepuestos;

    @FXML
    private TableColumn<Servicio, String> colEstado;

    @FXML
    private TableColumn<Servicio, Void> colAccionesServicio;

    @FXML
    private TableView<OrdenTrabajo> tvOrdenes;

    @FXML
    private TableColumn<OrdenTrabajo, String> colOrden;

    @FXML
    private TableColumn<OrdenTrabajo, String> colVehiculoOrden;

    @FXML
    private TableColumn<OrdenTrabajo, String> colServicioOrden;

    @FXML
    private TableColumn<OrdenTrabajo, String> colTecnico;

    @FXML
    private TableColumn<OrdenTrabajo, Integer> colProgreso;

    @FXML
    private TableColumn<OrdenTrabajo, String> colCosto;

    @FXML
    private TableColumn<OrdenTrabajo, String> colPrioridad;

    @FXML
    private TextField tfCodigoServicio;

    @FXML
    private TextField tfNombreServicio;

    @FXML
    private ComboBox<String> cbCategoriaServicio;

    @FXML
    private TextField tfPrecioServicio;

    @FXML
    private Button btnGuardarServicio;

    @FXML
    private void initialize() {
        configurarColumnas();
        configurarTabla();
        configurarFormulario();
        configurarAcciones();

        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        cargarServicios();
        cargarOrdenes();
    }

    // ---------------------------------------------------------------------
    // Configuración de tablas y formulario
    // ---------------------------------------------------------------------

    private void configurarColumnas() {
        colCodigo.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                String.valueOf(dato.getValue().getIdServicio())));
        colNombreServicio.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                valorOTexto(dato.getValue().getNombre(), "—")));
        colCategoria.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearTipo(dato.getValue().getTipoMantenimiento())));
        colTiempo.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearDuracion(dato.getValue().getDuracionEstimadaMin())));
        colPrecio.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearPrecio(dato.getValue().getPrecioManoObra())));
        colRepuestos.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                dato.getValue().isIncluyeRepuestos() ? "Sí" : "No"));
        colEstado.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                dato.getValue().isActivo() ? "Activo" : "Descontinuado"));

        colEstado.setCellFactory(columna -> crearCeldaEstadoServicio());
        colAccionesServicio.setCellFactory(columna -> crearCeldaAccionesServicio());

        colOrden.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                String.valueOf(dato.getValue().getIdOrdenTrabajo())));
        colVehiculoOrden.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                textoVehiculo(dato.getValue())));
        colServicioOrden.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                valorOTexto(dato.getValue().getNombreServicio(), "—")));
        colTecnico.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                valorOTexto(dato.getValue().getNombreEmpleado(), "—")));
        colProgreso.setCellValueFactory(dato -> new ReadOnlyObjectWrapper<>(
                dato.getValue().getPorcentajeAvance()));
        colCosto.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                formatearPrecio(dato.getValue().getCostoEstimado())));
        colPrioridad.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                dato.getValue().getPrioridad()));

        colProgreso.setCellFactory(columna -> crearCeldaProgreso());
        colPrioridad.setCellFactory(columna -> crearCeldaPrioridad());
    }

    private void configurarTabla() {
        serviciosFiltrados = new FilteredList<>(servicios, servicio -> true);
        tvServicios.setItems(serviciosFiltrados);
        tvServicios.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tvServicios.setPlaceholder(crearPlaceholder(
                "Sin servicios registrados",
                "Usa «+ Crear Nuevo Servicio» para agregar el primero."));

        tvOrdenes.setItems(ordenes);
        tvOrdenes.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tvOrdenes.setPlaceholder(crearPlaceholder(
                "Sin órdenes activas",
                "Las órdenes asignadas aparecerán aquí."));

        tfBuscar.textProperty().addListener(
                (observable, anterior, texto) -> aplicarFiltro());
    }

    private void configurarFormulario() {
        // El código es el id_servicio que genera la base; no se captura.
        tfCodigoServicio.setDisable(true);
        tfCodigoServicio.setPromptText("Se genera automáticamente");
        tfPrecioServicio.setPromptText("Ej. 270,00");
        cbCategoriaServicio.setItems(
                FXCollections.observableArrayList(ETIQUETAS_CATEGORIA));
        cbCategoriaServicio.getSelectionModel().clearSelection();
        limpiarFormularioRapido();
    }

    private void configurarAcciones() {
        btnNuevoServicio.setOnAction(evento -> abrirDialogoNuevoServicio());
        btnGuardarServicio.setOnAction(evento -> guardarServicioRapido());
        btnNuevaOrden.setOnAction(evento -> abrirDialogoNuevaOrden());
        btnCategorias.setOnAction(evento ->
                mostrarPendiente("Administrar las categorías de servicios."));

        configurarFiltrosCategoria();
    }

    private void configurarFiltrosCategoria() {
        botonesCategoria.put("Mantenimiento", btnCatMantenimiento);
        botonesCategoria.put("Mecánica General", btnCatMecanica);
        botonesCategoria.put("Electricidad", btnCatElectricidad);
        botonesCategoria.put("Frenos y Suspensión", btnCatFrenos);
        botonesCategoria.put("Chapa y Pintura", btnCatChapa);
        botonesCategoria.put("Diagnóstico Computacional", btnCatDiagnostico);

        botonesCategoria.forEach((categoria, boton) ->
                boton.setOnAction(evento -> alternarCategoria(categoria)));

        actualizarEstiloCategorias();
        aplicarFiltro();
    }

    private void alternarCategoria(String categoria) {
        categoriaActiva = categoria.equals(categoriaActiva) ? null : categoria;
        actualizarEstiloCategorias();
        aplicarFiltro();
    }

    private void actualizarEstiloCategorias() {
        botonesCategoria.forEach((categoria, boton) -> {
            boton.getStyleClass().remove("categoria-button-active");
            if (categoria.equals(categoriaActiva)) {
                boton.getStyleClass().add("categoria-button-active");
            }
        });
    }

    private void aplicarFiltro() {
        if (serviciosFiltrados == null) {
            return;
        }

        String texto = tfBuscar.getText() == null
                ? ""
                : tfBuscar.getText().trim().toLowerCase(Locale.ROOT);

        serviciosFiltrados.setPredicate(servicio -> {
            if (categoriaActiva != null
                    && !coincideCategoria(servicio, categoriaActiva)) {
                return false;
            }
            if (texto.isEmpty()) {
                return true;
            }

            return contiene(String.valueOf(servicio.getIdServicio()), texto)
                    || contiene(servicio.getNombre(), texto)
                    || contiene(servicio.getDescripcion(), texto)
                    || contiene(formatearTipo(servicio.getTipoMantenimiento()), texto)
                    || contiene(formatearPrecio(servicio.getPrecioManoObra()), texto)
                    || contiene(servicio.isActivo() ? "Activo" : "Descontinuado", texto);
        });
    }

    private boolean coincideCategoria(Servicio servicio, String categoria) {
        String tipo = servicio.getTipoMantenimiento();
        if (tipo == null || tipo.isBlank()) {
            return false;
        }

        String codigo = codigoCategoria(categoria);
        if (codigo != null && tipo.equalsIgnoreCase(codigo)) {
            return true;
        }

        // Compatibilidad con datos antiguos que guarden la etiqueta completa.
        return tipo.equalsIgnoreCase(categoria);
    }

    // ---------------------------------------------------------------------
    // Carga desde la base de datos
    // ---------------------------------------------------------------------

    private void cargarServicios() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            servicios.clear();
            return;
        }

        try {
            servicios.setAll(serviciosDAO.listarServicios(sesion.getIdEmpresa()));
            aplicarFiltro();
        } catch (RuntimeException e) {
            servicios.clear();
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar servicios",
                    "No se pudieron cargar los servicios de la empresa.");
            e.printStackTrace();
        }
    }

    private boolean cargarOrdenes() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            ordenes.clear();
            return false;
        }

        try {
            ordenes.setAll(serviciosDAO.listarOrdenes(sesion.getIdEmpresa())
                    .stream()
                    .filter(ServiciosController::esOrdenActiva)
                    .toList());
            return true;
        } catch (RuntimeException e) {
            ordenes.clear();
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar órdenes",
                    "No se pudieron cargar las órdenes de trabajo de la empresa.");
            e.printStackTrace();
            return false;
        }
    }

    private static boolean esOrdenActiva(OrdenTrabajo orden) {
        String estado = orden.getEstado();
        return EstadoOrden.PENDIENTE.equalsIgnoreCase(estado)
                || EstadoOrden.EN_PROCESO.equalsIgnoreCase(estado)
                || EstadoOrden.LISTO.equalsIgnoreCase(estado);
    }

    // ---------------------------------------------------------------------
    // Alta de orden de trabajo
    // ---------------------------------------------------------------------

    private void abrirDialogoNuevaOrden() {
        long idEmpresa = obtenerIdEmpresa();
        if (idEmpresa <= 0) {
            return;
        }

        List<Automovil> vehiculos;
        List<Empleado> empleados;
        List<Servicio> serviciosActivos;
        try {
            vehiculos = vehiculoDAO.listarPorEmpresa(idEmpresa);
            empleados = empleadoDAO.listarEmpleadosActivos(idEmpresa);
            serviciosActivos = serviciosDAO.listarServiciosActivos(idEmpresa);
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar catálogos",
                    "No se pudieron cargar los vehículos, empleados o servicios.");
            e.printStackTrace();
            return;
        }

        if (vehiculos.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin vehículos",
                    "No hay vehículos activos en la empresa. Registra un vehículo "
                            + "antes de crear una orden de trabajo.");
            return;
        }
        if (empleados.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin empleados",
                    "No hay empleados activos en la empresa. Para crear una orden "
                            + "de trabajo necesitas al menos un técnico o empleado activo.");
            return;
        }
        if (serviciosActivos.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin servicios",
                    "No hay servicios activos en la empresa. Registra un servicio "
                            + "antes de crear una orden de trabajo.");
            return;
        }

        FormularioOrden formulario =
                new FormularioOrden(vehiculos, empleados, serviciosActivos);

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Nueva Orden de Trabajo");
        asignarPropietario(dialogo);

        ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(guardar, cancelar);
        dialogo.getDialogPane().setContent(formulario.contenido());
        dialogo.getDialogPane().setPrefWidth(680);
        aplicarEstiloDialogo(dialogo, guardar, cancelar);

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
            OrdenTrabajo orden = formulario.construir();
            long idOrden = serviciosDAO.registrarOrdenTrabajo(orden, idEmpresa);

            if (cargarOrdenes()) {
                seleccionarOrden(idOrden);
            }

            mostrarAlerta(Alert.AlertType.INFORMATION, "Orden creada",
                    "La orden de trabajo se registró correctamente con ID "
                            + idOrden + ".");
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al registrar",
                    "No se pudo registrar la orden de trabajo.");
            e.printStackTrace();
        }
    }

    private void seleccionarOrden(long idOrden) {
        for (OrdenTrabajo orden : ordenes) {
            if (orden.getIdOrdenTrabajo() == idOrden) {
                tvOrdenes.getSelectionModel().select(orden);
                tvOrdenes.scrollTo(orden);
                return;
            }
        }
    }

    // ---------------------------------------------------------------------
    // Alta rápida desde el formulario lateral
    // ---------------------------------------------------------------------

    private void guardarServicioRapido() {
        long idEmpresa = obtenerIdEmpresa();
        if (idEmpresa <= 0) {
            return;
        }

        String nombre = tfNombreServicio.getText() == null
                ? ""
                : tfNombreServicio.getText().trim();
        if (nombre.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos incompletos",
                    "El nombre del servicio es obligatorio.");
            return;
        }

        try {
            BigDecimal precio = parsearPrecio(tfPrecioServicio.getText());

            Servicio servicio = new Servicio();
            servicio.setNombre(nombre);
            servicio.setPrecioManoObra(precio);
            servicio.setTipoMantenimiento(
                    mapearTipoDesdeEtiqueta(cbCategoriaServicio.getValue()));
            servicio.setIncluyeRepuestos(false);
            servicio.setActivo(true);

            long idServicio = serviciosDAO.registrarServicio(servicio, idEmpresa);
            cargarServicios();
            limpiarFormularioRapido();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Servicio creado",
                    "El servicio se registró correctamente con ID " + idServicio + ".");

        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al registrar",
                    "No se pudo registrar el servicio.");
            e.printStackTrace();
        }
    }

    private void limpiarFormularioRapido() {
        tfCodigoServicio.clear();
        tfNombreServicio.clear();
        tfPrecioServicio.clear();
        cbCategoriaServicio.getSelectionModel().clearSelection();
    }

    // ---------------------------------------------------------------------
    // Alta completa en diálogo
    // ---------------------------------------------------------------------

    private void abrirDialogoNuevoServicio() {
        long idEmpresa = obtenerIdEmpresa();
        if (idEmpresa <= 0) {
            return;
        }

        FormularioServicio formulario = new FormularioServicio();
        formulario.limpiar();

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Nuevo Servicio");
        asignarPropietario(dialogo);

        ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(guardar, cancelar);
        dialogo.getDialogPane().setContent(formulario.contenido(false, null));
        dialogo.getDialogPane().setPrefWidth(640);
        aplicarEstiloDialogo(dialogo, guardar, cancelar);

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
            Servicio servicio = formulario.construir(0, idEmpresa);
            long idServicio = serviciosDAO.registrarServicio(servicio, idEmpresa);
            cargarServicios();
            limpiarFormularioRapido();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Servicio creado",
                    "El servicio se registró correctamente con ID " + idServicio + ".");
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al registrar",
                    "No se pudo registrar el servicio.");
            e.printStackTrace();
        }
    }

    // ---------------------------------------------------------------------
    // Edición, detalle y baja lógica
    // ---------------------------------------------------------------------

    private void abrirDialogoEditarServicio(Servicio servicio) {
        if (servicio == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Servicio no seleccionado",
                    "Selecciona un servicio para editarlo.");
            return;
        }

        long idEmpresa = obtenerIdEmpresa();
        if (idEmpresa <= 0) {
            return;
        }

        FormularioServicio formulario = new FormularioServicio();
        formulario.cargar(servicio);

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Editar Servicio");
        asignarPropietario(dialogo);

        ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(guardar, cancelar);
        dialogo.getDialogPane().setContent(formulario.contenido(true,
                "Actualiza el servicio ID " + servicio.getIdServicio() + "."));
        dialogo.getDialogPane().setPrefWidth(640);
        aplicarEstiloDialogo(dialogo, guardar, cancelar);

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
            Servicio actualizado = formulario.construir(servicio.getIdServicio(), idEmpresa);
            boolean guardado = serviciosDAO.actualizarServicio(actualizado, idEmpresa);

            if (!guardado) {
                mostrarAlerta(Alert.AlertType.WARNING, "Sin cambios",
                        "No se encontró el servicio en la empresa actual.");
                return;
            }

            cargarServicios();
            cargarOrdenes();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Servicio actualizado",
                    "Los datos del servicio se actualizaron correctamente.");
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al actualizar",
                    "No se pudo actualizar el servicio.");
            e.printStackTrace();
        }
    }

    private void abrirDialogoDetalleServicio(Servicio servicio) {
        if (servicio == null) {
            return;
        }

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Detalle del Servicio");
        dialogo.setHeaderText(servicio.getNombre());
        asignarPropietario(dialogo);
        dialogo.getDialogPane().getButtonTypes().add(
                new ButtonType("Cerrar", ButtonBar.ButtonData.CANCEL_CLOSE));

        GridPane contenido = new GridPane();
        contenido.setHgap(12);
        contenido.setVgap(8);
        contenido.setPrefWidth(500);

        int fila = 0;
        agregarFilaDetalle(contenido, fila++,
                "ID:", String.valueOf(servicio.getIdServicio()));
        agregarFilaDetalle(contenido, fila++,
                "Nombre:", valorOTexto(servicio.getNombre(), "—"));
        agregarFilaDetalle(contenido, fila++,
                "Descripción:", valorOTexto(servicio.getDescripcion(), "—"));
        agregarFilaDetalle(contenido, fila++,
                "Categoría:",
                formatearTipo(servicio.getTipoMantenimiento()));
        agregarFilaDetalle(contenido, fila++,
                "Duración estimada:",
                formatearDuracion(servicio.getDuracionEstimadaMin()));
        agregarFilaDetalle(contenido, fila++,
                "Precio mano de obra:",
                formatearPrecio(servicio.getPrecioManoObra()));
        agregarFilaDetalle(contenido, fila++,
                "Repuestos incluidos:",
                servicio.isIncluyeRepuestos() ? "Sí" : "No");
        agregarFilaDetalle(contenido, fila++,
                "Estado:",
                servicio.isActivo() ? "Activo" : "Descontinuado");
        agregarFilaDetalle(contenido, fila,
                "Creado en:",
                formatearFechaHora(servicio.getCreadoEn()));

        dialogo.getDialogPane().setContent(contenido);
        dialogo.showAndWait();
    }

    private void agregarFilaDetalle(GridPane contenido, int fila, String etiqueta,
                                    String valor) {
        Label etiquetaNodo = new Label(etiqueta);
        Label valorNodo = new Label(valor);
        valorNodo.setWrapText(true);
        valorNodo.setMaxWidth(380);

        contenido.addRow(fila, etiquetaNodo, valorNodo);
    }

    private void eliminarServicio(Servicio servicio) {
        if (servicio == null) {
            return;
        }

        if (!servicio.isActivo()) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Servicio descontinuado",
                    "El servicio seleccionado ya está descontinuado.");
            return;
        }

        long idEmpresa = obtenerIdEmpresa();
        if (idEmpresa <= 0) {
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Eliminar Servicio");
        confirmacion.setHeaderText("¿Eliminar el servicio «" + servicio.getNombre() + "»?");
        confirmacion.setContentText(
                "El servicio se marcará como descontinuado (activo = false). "
                        + "No se borrará físicamente para conservar el historial de "
                        + "las órdenes que lo referencian.");

        ButtonType eliminar = new ButtonType("Eliminar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        confirmacion.getButtonTypes().setAll(eliminar, cancelar);

        Optional<ButtonType> resultado = confirmacion.showAndWait();
        if (resultado.isEmpty() || resultado.get() != eliminar) {
            return;
        }

        try {
            boolean eliminado = serviciosDAO.eliminarServicio(
                    servicio.getIdServicio(), idEmpresa);

            if (!eliminado) {
                mostrarAlerta(Alert.AlertType.WARNING, "Sin cambios",
                        "El servicio no se encontró o ya estaba descontinuado.");
                return;
            }

            cargarServicios();
            cargarOrdenes();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Servicio descontinuado",
                    "El servicio «" + servicio.getNombre()
                            + "» quedó marcado como descontinuado.");
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al eliminar",
                    "No se pudo descontinuar el servicio.");
            e.printStackTrace();
        }
    }

    // ---------------------------------------------------------------------
    // Celdas de la tabla de servicios
    // ---------------------------------------------------------------------

    private TableCell<Servicio, String> crearCeldaEstadoServicio() {
        return new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String estado, boolean vacia) {
                super.updateItem(estado, vacia);
                if (vacia || estado == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                badge.setText(estado);
                badge.getStyleClass().setAll("badge",
                        "Activo".equals(estado) ? "badge-activo" : "badge-descontinuado");
                setGraphic(badge);
                setText(null);
            }
        };
    }

    private TableCell<Servicio, Void> crearCeldaAccionesServicio() {
        return new TableCell<>() {
            private final Button editar = crearBotonAccion("Editar", "accion-link");
            private final Button detalle = crearBotonAccion("Detalle", "accion-link");
            private final Button eliminar = crearBotonAccion(
                    "Eliminar", "accion-link", "accion-peligro");
            private final HBox caja = new HBox(4.0, editar, detalle, eliminar);

            {
                caja.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(Void item, boolean vacia) {
                super.updateItem(item, vacia);
                if (vacia || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                Servicio servicio = getTableRow().getItem();
                editar.setOnAction(evento -> abrirDialogoEditarServicio(servicio));
                detalle.setOnAction(evento -> abrirDialogoDetalleServicio(servicio));
                eliminar.setOnAction(evento -> eliminarServicio(servicio));
                eliminar.setDisable(!servicio.isActivo());

                setGraphic(caja);
                setText(null);
            }
        };
    }

    // ---------------------------------------------------------------------
    // Celdas de la tabla de órdenes
    // ---------------------------------------------------------------------

    private TableCell<OrdenTrabajo, Integer> crearCeldaProgreso() {
        return new TableCell<>() {
            private final ProgressBar barra = new ProgressBar(0);
            private final Label etiqueta = new Label();
            private final HBox caja = new HBox(5.0, barra, etiqueta);

            {
                barra.getStyleClass().add("progreso-bar");
                etiqueta.getStyleClass().add("progreso-label");
                caja.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(Integer avance, boolean vacia) {
                super.updateItem(avance, vacia);
                if (vacia || avance == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                barra.setProgress(avance / 100.0);
                etiqueta.setText(avance + "%");
                setGraphic(caja);
                setText(null);
            }
        };
    }

    private TableCell<OrdenTrabajo, String> crearCeldaPrioridad() {
        return new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String prioridad, boolean vacia) {
                super.updateItem(prioridad, vacia);
                if (vacia || prioridad == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                badge.setText(formatearPrioridad(prioridad));
                badge.getStyleClass().setAll("badge", estiloPrioridad(prioridad));
                setGraphic(badge);
                setText(null);
            }
        };
    }

    // ---------------------------------------------------------------------
    // Utilidades de formato
    // ---------------------------------------------------------------------

    private static String formatearTipo(String tipo) {
        if (tipo == null || tipo.isBlank()) {
            return "—";
        }

        for (CategoriaServicio categoria : CATEGORIAS) {
            if (categoria.codigo.equalsIgnoreCase(tipo)
                    || categoria.etiqueta.equalsIgnoreCase(tipo)) {
                return categoria.etiqueta;
            }
        }

        return tipo.trim();
    }

    private static String etiquetaTipo(String tipo) {
        if (tipo == null || tipo.isBlank()) {
            return null;
        }

        for (CategoriaServicio categoria : CATEGORIAS) {
            if (categoria.codigo.equalsIgnoreCase(tipo)
                    || categoria.etiqueta.equalsIgnoreCase(tipo)) {
                return categoria.etiqueta;
            }
        }

        return tipo.trim();
    }

    private static String mapearTipoDesdeEtiqueta(String etiqueta) {
        if (etiqueta == null || etiqueta.isBlank()) {
            return null;
        }

        for (CategoriaServicio categoria : CATEGORIAS) {
            if (categoria.etiqueta.equalsIgnoreCase(etiqueta)) {
                return categoria.codigo;
            }
        }

        // Compatibilidad con un valor antiguo o desconocido.
        return etiqueta.trim();
    }

    private static String codigoCategoria(String etiqueta) {
        if (etiqueta == null || etiqueta.isBlank()) {
            return null;
        }

        for (CategoriaServicio categoria : CATEGORIAS) {
            if (categoria.etiqueta.equalsIgnoreCase(etiqueta)
                    || categoria.codigo.equalsIgnoreCase(etiqueta)) {
                return categoria.codigo;
            }
        }

        return null;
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

    private static String formatearPrecio(BigDecimal valor) {
        if (valor == null) {
            return "—";
        }

        NumberFormat formato = NumberFormat.getNumberInstance(LOCALE_ES);
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        return "$" + formato.format(valor);
    }

    private static String formatearFechaHora(OffsetDateTime fecha) {
        return fecha == null ? "—" : FORMATO_FECHA_HORA.format(fecha);
    }

    private static String formatearPrioridad(String prioridad) {
        if (prioridad == null || prioridad.isBlank()) {
            return "—";
        }

        return switch (prioridad.trim().toLowerCase(Locale.ROOT)) {
            case PrioridadOrden.ALTA -> "Alta";
            case PrioridadOrden.MEDIA -> "Media";
            case PrioridadOrden.BAJA -> "Baja";
            default -> prioridad.trim();
        };
    }

    private static String estiloPrioridad(String prioridad) {
        return switch (prioridad == null
                ? ""
                : prioridad.trim().toLowerCase(Locale.ROOT)) {
            case PrioridadOrden.ALTA -> "badge-alta";
            case PrioridadOrden.MEDIA -> "badge-media";
            default -> "badge-baja";
        };
    }

    private static String textoVehiculo(OrdenTrabajo orden) {
        StringBuilder texto = new StringBuilder();

        if (orden.getPatenteVehiculo() != null
                && !orden.getPatenteVehiculo().isBlank()) {
            texto.append(orden.getPatenteVehiculo().trim());
        }
        if (orden.getNombreMarca() != null && !orden.getNombreMarca().isBlank()) {
            if (!texto.isEmpty()) {
                texto.append(" · ");
            }
            texto.append(orden.getNombreMarca().trim());
        }
        if (orden.getNombreModelo() != null && !orden.getNombreModelo().isBlank()) {
            if (!texto.isEmpty()) {
                texto.append(" ");
            }
            texto.append(orden.getNombreModelo().trim());
        }

        return texto.isEmpty() ? "—" : texto.toString();
    }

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
                texto.append(" — ");
            }
            texto.append(vehiculo.getNombreCliente().trim());
        }

        return texto.isEmpty()
                ? "Vehículo " + vehiculo.getIdVehiculo()
                : texto.toString();
    }

    private static String textoEmpleado(Empleado empleado) {
        if (empleado == null) {
            return "";
        }

        String nombre = valorOTexto(
                empleado.getNombreMecanico(),
                "Empleado " + empleado.getIdEmpleado());
        String cargo = valorOTexto(empleado.getCargo(), null);
        return cargo == null ? nombre : nombre + " · " + cargo;
    }

    private static String textoServicio(Servicio servicio) {
        if (servicio == null) {
            return "";
        }

        String nombre = valorOTexto(
                servicio.getNombre(),
                "Servicio " + servicio.getIdServicio());
        String tipo = formatearTipo(servicio.getTipoMantenimiento());
        return "—".equals(tipo) ? nombre : nombre + " · " + tipo;
    }

    private static String valorOTexto(String valor, String defecto) {
        return valor == null || valor.isBlank() ? defecto : valor;
    }

    private static boolean contiene(String valor, String busqueda) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(busqueda);
    }

    private static VBox crearPlaceholder(String titulo, String texto) {
        Label etiquetaTitulo = new Label(titulo);
        etiquetaTitulo.getStyleClass().add("placeholder-titulo");

        Label etiquetaTexto = new Label(texto);
        etiquetaTexto.getStyleClass().add("placeholder-texto");
        etiquetaTexto.setWrapText(true);

        VBox caja = new VBox(4.0, etiquetaTitulo, etiquetaTexto);
        caja.setAlignment(Pos.CENTER);
        return caja;
    }

    private static Button crearBotonAccion(String texto, String... estilos) {
        Button boton = new Button(texto);
        boton.getStyleClass().addAll(estilos);
        boton.setFocusTraversable(false);
        return boton;
    }

    // ---------------------------------------------------------------------
    // Utilidades de validación y diálogo
    // ---------------------------------------------------------------------

    private static BigDecimal parsearPrecio(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException(
                    "El precio de mano de obra es obligatorio.");
        }

        String limpio = texto.trim().replace("$", "").replace(" ", "");
        if (limpio.contains(",") && limpio.contains(".")) {
            // Formato chileno 1.800,50 o formato inglés 1,800.50.
            if (limpio.lastIndexOf(',') > limpio.lastIndexOf('.')) {
                limpio = limpio.replace(".", "").replace(",", ".");
            } else {
                limpio = limpio.replace(",", "");
            }
        } else if (limpio.contains(",")) {
            limpio = limpio.replace(",", ".");
        } else if (limpio.matches("-?\\d{1,3}(\\.\\d{3})+")) {
            // Un punto que separa miles: 1.800 se interpreta como 1800.
            limpio = limpio.replace(".", "");
        }

        try {
            return new BigDecimal(limpio);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "El precio debe ser un número válido (ej. 270.00).");
        }
    }

    private static Integer parsearDuracion(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }

        try {
            int valor = Integer.parseInt(texto.trim());
            if (valor < 0) {
                throw new IllegalArgumentException(
                        "La duración no puede ser negativa.");
            }
            return valor;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "La duración debe ser un número entero de minutos.");
        }
    }

    private static int parsearKilometraje(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException(
                    "El kilometraje de entrada es obligatorio.");
        }

        try {
            int valor = Integer.parseInt(texto.trim());
            if (valor < 0) {
                throw new IllegalArgumentException(
                        "El kilometraje de entrada no puede ser negativo.");
            }
            return valor;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "El kilometraje de entrada debe ser un número entero.");
        }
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

    private void asignarPropietario(Dialog<?> dialogo) {
        if (tvServicios.getScene() != null) {
            dialogo.initOwner(tvServicios.getScene().getWindow());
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

    private static VBox crearSeccionFormulario(String titulo, GridPane grid) {
        Label lblTitulo = new Label(titulo);
        lblTitulo.getStyleClass().add("card-title");

        VBox seccion = new VBox(10.0, lblTitulo, grid);
        seccion.getStyleClass().add("form-section");
        return seccion;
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

    private static Label etiquetaFormulario(String texto) {
        Label etiqueta = new Label(texto);
        etiqueta.getStyleClass().add("form-label");
        return etiqueta;
    }

    private static void aplicarEstiloDialogo(Dialog<?> dialogo,
            ButtonType guardar, ButtonType cancelar) {
        dialogo.setHeaderText(null);

        DialogPane panel = dialogo.getDialogPane();
        panel.getStyleClass().add("form-dialog");

        var hoja = ServiciosController.class.getResource(
                "/styles/comun/vistas-formularios.css");
        if (hoja != null) {
            panel.getStylesheets().add(hoja.toExternalForm());
        }

        Button botonGuardar = (Button) panel.lookupButton(guardar);
        if (botonGuardar != null) {
            botonGuardar.getStyleClass().add("button-primary");
        }

        Button botonCancelar = (Button) panel.lookupButton(cancelar);
        if (botonCancelar != null) {
            botonCancelar.getStyleClass().add("button-secondary");
        }
    }

    private void mostrarPendiente(String detalle) {
        mostrarAlerta(Alert.AlertType.INFORMATION, TITULO_PENDIENTE,
                detalle + "\n\n" + MENSAJE_PENDIENTE);
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    // ---------------------------------------------------------------------
    // Formulario de alta de orden de trabajo
    // ---------------------------------------------------------------------

    private static final class FormularioOrden {

        private final List<Empleado> empleados;
        private final ComboBox<Automovil> vehiculo = new ComboBox<>();
        private final ComboBox<Empleado> empleado = new ComboBox<>();
        private final ComboBox<Servicio> servicio = new ComboBox<>();
        private final DatePicker fechaIngreso = new DatePicker(LocalDate.now());
        private final DatePicker fechaEntrega = new DatePicker();
        private final TextArea diagnostico = new TextArea();
        private final TextField kilometraje = new TextField();
        private final ComboBox<String> estado = new ComboBox<>();
        private final ComboBox<String> prioridad = new ComboBox<>();
        private final TextField costo = new TextField();

        private FormularioOrden(List<Automovil> vehiculos, List<Empleado> empleados,
                                List<Servicio> servicios) {
            this.empleados = List.copyOf(empleados);

            vehiculo.setItems(FXCollections.observableArrayList(vehiculos));
            vehiculo.setConverter(new StringConverter<>() {
                @Override
                public String toString(Automovil valor) {
                    return textoAutomovil(valor);
                }

                @Override
                public Automovil fromString(String texto) {
                    return null;
                }
            });
            vehiculo.setPromptText("Selecciona un vehículo");

            servicio.setItems(FXCollections.observableArrayList(servicios));
            servicio.setConverter(new StringConverter<>() {
                @Override
                public String toString(Servicio valor) {
                    return textoServicio(valor);
                }

                @Override
                public Servicio fromString(String texto) {
                    return null;
                }
            });
            servicio.setPromptText("Selecciona un servicio");
            servicio.setDisable(true);

            empleado.setItems(FXCollections.observableArrayList());
            empleado.setConverter(new StringConverter<>() {
                @Override
                public String toString(Empleado valor) {
                    return textoEmpleado(valor);
                }

                @Override
                public Empleado fromString(String texto) {
                    return null;
                }
            });
            empleado.setPromptText("Primero selecciona un servicio");
            empleado.setDisable(true);

            vehiculo.valueProperty().addListener((observable, anterior, seleccionado) -> {
                servicio.setDisable(seleccionado == null);
                if (seleccionado == null) {
                    servicio.setValue(null);
                }
            });

            servicio.valueProperty().addListener((observable, anterior, seleccionado) -> {
                actualizarTecnicos(seleccionado);
                actualizarCosto(seleccionado);
            });

            fechaIngreso.setValue(LocalDate.now());
            fechaEntrega.setPromptText("Opcional");

            diagnostico.setPromptText("Diagnóstico inicial del vehículo");
            diagnostico.setPrefRowCount(3);
            diagnostico.setPrefHeight(70);
            diagnostico.setWrapText(true);

            kilometraje.setPromptText("Kilometraje de entrada");

            estado.setItems(FXCollections.observableArrayList(ESTADOS_ORDEN));
            estado.getSelectionModel().selectFirst();

            prioridad.setItems(FXCollections.observableArrayList(PRIORIDADES_ORDEN));
            prioridad.setPromptText("Sin prioridad");

            costo.setEditable(false);
            costo.setFocusTraversable(false);
            costo.setPromptText("Se calcula del servicio");
        }

        /**
         * Filtra los técnicos activos por la especialidad del servicio. Solo
         * considera empleados con cargo técnico; administrativos y supervisores
         * nunca entran al combo.
         */
        private void actualizarTecnicos(Servicio servicioSeleccionado) {
            empleado.setValue(null);

            if (servicioSeleccionado == null) {
                empleado.getItems().clear();
                empleado.setDisable(true);
                empleado.setPromptText("Primero selecciona un servicio");
                return;
            }

            String especialidad = formatearTipo(
                    servicioSeleccionado.getTipoMantenimiento());

            List<Empleado> tecnicos = empleados.stream()
                    .filter(tecnico -> Empleado.CARGO_TECNICO.equalsIgnoreCase(
                            tecnico.getCargo()))
                    .filter(tecnico -> tecnico.getEspecialidad() != null
                            && tecnico.getEspecialidad().trim()
                                    .equalsIgnoreCase(especialidad))
                    .toList();

            empleado.getItems().setAll(tecnicos);
            empleado.setDisable(tecnicos.isEmpty());
            empleado.setPromptText(tecnicos.isEmpty()
                    ? "No hay técnicos para esta especialidad"
                    : "Selecciona un técnico");
        }

        private void actualizarCosto(Servicio servicioSeleccionado) {
            if (servicioSeleccionado == null
                    || servicioSeleccionado.getPrecioManoObra() == null) {
                costo.setText("");
                return;
            }
            costo.setText(formatearPrecio(
                    servicioSeleccionado.getPrecioManoObra()));
        }

        private VBox contenido() {
            GridPane general = crearGridFormulario();

            int fila = 0;
            general.addRow(fila++, etiquetaFormulario("Vehículo:"), vehiculo);
            general.addRow(fila++, etiquetaFormulario("Servicio:"), servicio);
            general.addRow(fila++, etiquetaFormulario("Técnico:"), empleado);
            general.addRow(fila++, etiquetaFormulario("Fecha de ingreso:"), fechaIngreso);
            general.addRow(fila, etiquetaFormulario("Fecha de entrega:"), fechaEntrega);

            GridPane seguimiento = crearGridFormulario();

            fila = 0;
            seguimiento.addRow(fila++, etiquetaFormulario("Diagnóstico:"), diagnostico);
            seguimiento.addRow(fila++, etiquetaFormulario("Kilometraje:"), kilometraje);
            seguimiento.addRow(fila++, etiquetaFormulario("Estado:"), estado);
            seguimiento.addRow(fila++, etiquetaFormulario("Prioridad:"), prioridad);
            seguimiento.addRow(fila, etiquetaFormulario("Costo estimado:"), costo);

            for (var control : List.of(vehiculo, servicio, empleado, fechaIngreso,
                    fechaEntrega, diagnostico, kilometraje, estado, prioridad,
                    costo)) {
                control.getStyleClass().add("form-field");
                control.setMaxWidth(Double.MAX_VALUE);
                GridPane.setHgrow(control, Priority.ALWAYS);
            }

            VBox seccionGeneral = crearSeccionFormulario(
                    "Vehículo y servicio", general);
            VBox seccionSeguimiento = crearSeccionFormulario(
                    "Diagnóstico y seguimiento", seguimiento);

            return crearPopupFormulario("Nueva Orden de Trabajo",
                    "Registra la orden, asigna el técnico y define el diagnóstico.",
                    640.0, 440.0, seccionGeneral, seccionSeguimiento);
        }

        private String validar() {
            if (vehiculo.getValue() == null) {
                return "Selecciona un vehículo.";
            }
            if (servicio.getValue() == null) {
                return "Selecciona un servicio.";
            }
            if (empleado.getValue() == null) {
                if (empleado.getItems().isEmpty()) {
                    return "No hay técnicos disponibles para la especialidad de ese servicio.";
                }
                return "Selecciona un técnico.";
            }
            if (fechaIngreso.getValue() == null) {
                return "La fecha de ingreso es obligatoria.";
            }
            if (fechaEntrega.getValue() != null
                    && fechaEntrega.getValue().isBefore(fechaIngreso.getValue())) {
                return "La fecha de entrega no puede ser anterior a la de ingreso.";
            }
            if (diagnostico.getText() == null || diagnostico.getText().isBlank()) {
                return "El diagnóstico es obligatorio.";
            }

            try {
                parsearKilometraje(kilometraje.getText());
            } catch (IllegalArgumentException e) {
                return e.getMessage();
            }

            if (estado.getValue() == null) {
                return "Selecciona un estado para la orden.";
            }

            return null;
        }

        private OrdenTrabajo construir() {
            Servicio servicioSeleccionado = servicio.getValue();

            OrdenTrabajo orden = new OrdenTrabajo();
            orden.setFechaIngreso(fechaIngreso.getValue());
            orden.setFechaEntrega(fechaEntrega.getValue());
            orden.setDiagnostico(diagnostico.getText().trim());
            orden.setKilometrajeEntrada(parsearKilometraje(kilometraje.getText()));
            orden.setIdVehiculo(vehiculo.getValue().getIdVehiculo());
            orden.setIdEmpleado(empleado.getValue().getIdEmpleado());
            orden.setIdServicio(servicioSeleccionado.getIdServicio());
            orden.setEstado(mapearEstado(estado.getValue()));
            orden.setPrioridad(mapearPrioridad(prioridad.getValue()));
            orden.setCostoEstimado(servicioSeleccionado.getPrecioManoObra());
            return orden;
        }

        private static String mapearEstado(String etiqueta) {
            if (etiqueta == null || etiqueta.isBlank()) {
                return EstadoOrden.PENDIENTE;
            }

            return switch (etiqueta.trim().toLowerCase(Locale.ROOT)) {
                case "en proceso" -> EstadoOrden.EN_PROCESO;
                case "listo" -> EstadoOrden.LISTO;
                default -> EstadoOrden.PENDIENTE;
            };
        }

        private static String mapearPrioridad(String etiqueta) {
            if (etiqueta == null || etiqueta.isBlank()) {
                return null;
            }

            return switch (etiqueta.trim().toLowerCase(Locale.ROOT)) {
                case "alta" -> PrioridadOrden.ALTA;
                case "media" -> PrioridadOrden.MEDIA;
                case "baja" -> PrioridadOrden.BAJA;
                default -> null;
            };
        }
    }

    // ---------------------------------------------------------------------
    // Formulario reutilizable de alta y edición
    // ---------------------------------------------------------------------

    private static final class FormularioServicio {

        private final TextField nombre = new TextField();
        private final TextArea descripcion = new TextArea();
        private final ComboBox<String> tipo = new ComboBox<>();
        private final TextField duracion = new TextField();
        private final TextField precio = new TextField();
        private final CheckBox repuestos = new CheckBox("Incluye repuestos");
        private final CheckBox activo = new CheckBox("Activo");

        private FormularioServicio() {
            nombre.setPromptText("Nombre del servicio");
            descripcion.setPromptText("Descripción (opcional)");
            descripcion.setPrefRowCount(3);
            descripcion.setPrefHeight(70);
            descripcion.setWrapText(true);

            tipo.setItems(FXCollections.observableArrayList(ETIQUETAS_CATEGORIA));
            tipo.setPromptText("Selecciona el tipo");

            duracion.setPromptText("Minutos (opcional)");
            precio.setPromptText("Ej. 270,00");
            activo.setSelected(true);
        }

        private VBox contenido(boolean edicion, String subtitulo) {
            GridPane grid = crearGridFormulario();

            int fila = 0;
            grid.addRow(fila++, etiquetaFormulario("Nombre:"), nombre);
            grid.addRow(fila++, etiquetaFormulario("Descripción:"), descripcion);
            grid.addRow(fila++, etiquetaFormulario("Tipo de servicio:"), tipo);
            grid.addRow(fila++, etiquetaFormulario("Duración (min):"), duracion);
            grid.addRow(fila++, etiquetaFormulario("Precio mano de obra:"), precio);
            grid.addRow(fila++, etiquetaFormulario("Repuestos:"), repuestos);
            if (edicion) {
                grid.addRow(fila, etiquetaFormulario("Estado:"), activo);
            }

            for (var control : List.of(nombre, descripcion, tipo, duracion, precio)) {
                control.getStyleClass().add("form-field");
                control.setMaxWidth(Double.MAX_VALUE);
                GridPane.setHgrow(control, Priority.ALWAYS);
            }

            VBox seccion = crearSeccionFormulario("Datos del servicio", grid);

            String textoTitulo = edicion ? "Editar Servicio" : "Nuevo Servicio";
            String textoSubtitulo = subtitulo == null
                    ? "Registra el servicio, su duración y tarifa."
                    : subtitulo;

            return crearPopupFormulario(textoTitulo, textoSubtitulo,
                    600.0, 400.0, seccion);
        }

        private void cargar(Servicio servicio) {
            nombre.setText(servicio.getNombre() == null ? "" : servicio.getNombre());
            descripcion.setText(
                    servicio.getDescripcion() == null ? "" : servicio.getDescripcion());

            String etiqueta = etiquetaTipo(servicio.getTipoMantenimiento());
            if (etiqueta != null && !tipo.getItems().contains(etiqueta)) {
                tipo.getItems().add(etiqueta);
            }
            tipo.setValue(etiqueta);

            duracion.setText(servicio.getDuracionEstimadaMin() == null
                    ? ""
                    : String.valueOf(servicio.getDuracionEstimadaMin()));
            precio.setText(servicio.getPrecioManoObra() == null
                    ? ""
                    : formatearPrecio(servicio.getPrecioManoObra()).replace("$", ""));
            repuestos.setSelected(servicio.isIncluyeRepuestos());
            activo.setSelected(servicio.isActivo());
        }

        private void limpiar() {
            nombre.clear();
            descripcion.clear();
            tipo.setValue(null);
            duracion.clear();
            precio.clear();
            repuestos.setSelected(false);
            activo.setSelected(true);
        }

        private String validar() {
            String nombreValor = nombre.getText() == null
                    ? ""
                    : nombre.getText().trim();
            if (nombreValor.isEmpty()) {
                return "El nombre del servicio es obligatorio.";
            }
            if (nombreValor.length() > 100) {
                return "El nombre del servicio no puede superar los 100 caracteres.";
            }

            BigDecimal precioValor;
            try {
                precioValor = parsearPrecio(precio.getText());
            } catch (IllegalArgumentException e) {
                return e.getMessage();
            }
            if (precioValor.signum() < 0) {
                return "El precio de mano de obra no puede ser negativo.";
            }

            try {
                parsearDuracion(duracion.getText());
            } catch (IllegalArgumentException e) {
                return e.getMessage();
            }

            return null;
        }

        private Servicio construir(long idServicio, long idEmpresa) {
            Servicio servicio = new Servicio();
            servicio.setIdServicio(idServicio);
            servicio.setIdEmpresa(idEmpresa);
            servicio.setNombre(nombre.getText().trim());
            servicio.setDescripcion(textoOpcional(descripcion.getText()));
            servicio.setTipoMantenimiento(mapearTipoDesdeEtiqueta(tipo.getValue()));
            servicio.setDuracionEstimadaMin(parsearDuracion(duracion.getText()));
            servicio.setPrecioManoObra(parsearPrecio(precio.getText()));
            servicio.setIncluyeRepuestos(repuestos.isSelected());
            servicio.setActivo(activo.isSelected());
            return servicio;
        }

        private static String textoOpcional(String valor) {
            if (valor == null) {
                return null;
            }
            String limpio = valor.trim();
            return limpio.isEmpty() ? null : limpio;
        }
    }
}
