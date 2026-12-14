package controller;

import dao.ClienteJdbcDAO;
import dao.MarcaJdbcDAO;
import dao.ModeloJdbcDAO;
import dao.TipoMarcaJdbcDAO;
import dao.VehiculoJdbcDAO;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.mainmodels.Automovil;
import model.mainmodels.Cliente;
import model.mainmodels.EstadoTaller;
import model.mainmodels.Marca;
import model.mainmodels.Modelo;
import model.mainmodels.TipoMarca;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.LongConsumer;

public class ClienteController {

    private static final java.time.format.DateTimeFormatter FORMATO_FECHA =
            java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ClienteJdbcDAO clienteDAO = new ClienteJdbcDAO();
    private final VehiculoJdbcDAO vehiculoDAO = new VehiculoJdbcDAO();
    private final TipoMarcaJdbcDAO tipoMarcaDAO = new TipoMarcaJdbcDAO();
    private final MarcaJdbcDAO marcaDAO = new MarcaJdbcDAO();
    private final ModeloJdbcDAO modeloDAO = new ModeloJdbcDAO();

    private final ObservableList<Cliente> clientes = FXCollections.observableArrayList();
    private FilteredList<Cliente> clientesFiltrados;

    /**
     * Acción que usa la vista para abrir la vista de Vehículos con un vehículo
     * concreto. La inyecta MainStageController; no transporta datos de negocio.
     */
    private LongConsumer alVerVehiculos;

    @FXML
    private TextField tfBuscar;

    @FXML
    private Button btnNuevoCliente;

    @FXML
    private TableView<Cliente> tvClientes;

    @FXML
    private TableColumn<Cliente, Long> colId;

    @FXML
    private TableColumn<Cliente, String> colNombre;

    @FXML
    private TableColumn<Cliente, String> colRut;

    @FXML
    private TableColumn<Cliente, Integer> colTelefono;

    @FXML
    private TableColumn<Cliente, String> colEmail;

    @FXML
    private TableColumn<Cliente, Integer> colVehiculos;

    @FXML
    private TableColumn<Cliente, String> colUltimaVisita;

    @FXML
    private TableColumn<Cliente, String> colEstado;

    @FXML
    private Label lblTotalRegistros;

    @FXML
    private Label lblDetalleNombre;

    @FXML
    private Label lblDetalleRut;

    @FXML
    private Label lblDetalleTelefono;

    @FXML
    private Label lblDetalleDireccion;

    @FXML
    private Label lblDetalleFechaRegistro;

    @FXML
    private Label lblDetalleHistorial;

    @FXML
    private Button btnEditarCliente;

    @FXML
    private Button btnEliminarCliente;

    @FXML
    private Button btnVerVehiculos;

    @FXML
    private Button btnHistorial;

    @FXML
    public void initialize() {
        configurarColumnas();
        configurarTabla();
        configurarAcciones();
        cargarClientes();
    }

    public void setAlVerVehiculos(LongConsumer alVerVehiculos) {
        this.alVerVehiculos = alVerVehiculos;
    }

    private void configurarColumnas() {
        colId.setCellValueFactory(new PropertyValueFactory<>("idCliente"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colRut.setCellValueFactory(new PropertyValueFactory<>("rut"));
        colTelefono.setCellValueFactory(new PropertyValueFactory<>("numeroTelefono"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("correo"));
        colVehiculos.setCellValueFactory(dato ->
                new ReadOnlyIntegerWrapper(dato.getValue().getAutomoviles().size()).asObject());

        colUltimaVisita.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                dato.getValue().getUltimaVisita() == null
                        ? "—"
                        : FORMATO_FECHA.format(dato.getValue().getUltimaVisita())));
        colEstado.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                dato.getValue().isActivo() ? "Activo" : "Inactivo"));
    }

    private void configurarTabla() {
        clientesFiltrados = new FilteredList<>(clientes, cliente -> true);
        tvClientes.setItems(clientesFiltrados);

        tvClientes.getSelectionModel().selectedItemProperty().addListener(
                (observable, anterior, seleccionado) -> mostrarDetalle(seleccionado));

        tfBuscar.textProperty().addListener(
                (observable, anterior, texto) -> filtrar(texto));

        deshabilitarAccionesDetalle();
    }

    private void configurarAcciones() {
        btnNuevoCliente.setOnAction(event -> abrirFormularioNuevoCliente());

        btnEditarCliente.setOnAction(event -> accionPendiente("Editar Cliente"));
        btnEliminarCliente.setOnAction(event -> accionPendiente("Eliminar Cliente"));
        btnVerVehiculos.setOnAction(event -> verVehiculosCliente());
        btnHistorial.setOnAction(event -> accionPendiente("Historial"));
    }

    private void cargarClientes() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();

        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            actualizarTotal();
            return;
        }

        try {
            clientes.setAll(clienteDAO.listarClientes(sesion));
            actualizarTotal();
            mostrarDetalle(null);
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar clientes",
                    "No se pudieron cargar los clientes de la empresa.");
            e.printStackTrace();
            actualizarTotal();
        }
    }

    private void filtrar(String texto) {
        String busqueda = texto == null ? "" : texto.trim().toLowerCase();

        clientesFiltrados.setPredicate(cliente -> {
            if (busqueda.isEmpty()) {
                return true;
            }

            return contiene(cliente.getNombre(), busqueda)
                    || contiene(cliente.getRut(), busqueda)
                    || contiene(cliente.getCorreo(), busqueda)
                    || (cliente.getNumeroTelefono() != null
                        && String.valueOf(cliente.getNumeroTelefono()).contains(busqueda));
        });

        actualizarTotal();
    }

    private boolean contiene(String valor, String busqueda) {
        return valor != null && valor.toLowerCase().contains(busqueda);
    }

    private void actualizarTotal() {
        if (clientesFiltrados != null) {
            lblTotalRegistros.setText("Registros totales: " + clientesFiltrados.size());
        }
    }

    private void mostrarDetalle(Cliente cliente) {
        if (cliente == null) {
            lblDetalleNombre.setText("—");
            lblDetalleRut.setText("—");
            lblDetalleTelefono.setText("—");
            lblDetalleDireccion.setText("—");
            lblDetalleFechaRegistro.setText("—");
            lblDetalleHistorial.setText("Selecciona un cliente para ver su historial.");
            deshabilitarAccionesDetalle();
            return;
        }

        lblDetalleNombre.setText(cliente.getNombre());
        lblDetalleRut.setText(cliente.getRut());
        lblDetalleTelefono.setText(cliente.getNumeroTelefono() == null
                ? "—" : String.valueOf(cliente.getNumeroTelefono()));
        lblDetalleDireccion.setText(cliente.getDireccion() == null
                ? "—" : cliente.getDireccion());
        lblDetalleFechaRegistro.setText(cliente.getCreadoEn() == null
                ? "—"
                : FORMATO_FECHA.format(cliente.getCreadoEn().toLocalDate()));
        lblDetalleHistorial.setText("Sin historial registrado.");
        habilitarAccionesDetalle();
    }

    private void habilitarAccionesDetalle() {
        btnEditarCliente.setDisable(false);
        btnEliminarCliente.setDisable(false);
        btnVerVehiculos.setDisable(false);
        btnHistorial.setDisable(false);
    }

    private void deshabilitarAccionesDetalle() {
        btnEditarCliente.setDisable(true);
        btnEliminarCliente.setDisable(true);
        btnVerVehiculos.setDisable(true);
        btnHistorial.setDisable(true);
    }

    // ---------------------------------------------------------------------
    // Alta conjunta cliente + vehículo
    // ---------------------------------------------------------------------

    private void abrirFormularioNuevoCliente() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();

        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        FormularioClienteVehiculo formulario;
        try {
            formulario = new FormularioClienteVehiculo();
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Catálogo incompleto", e.getMessage());
            return;
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar catálogos",
                    "No se pudieron cargar las marcas y modelos de vehículos.");
            e.printStackTrace();
            return;
        }

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Registrar Cliente");
        dialogo.setHeaderText(null);
        dialogo.initOwner(tvClientes.getScene().getWindow());

        ButtonType crear = new ButtonType("Crear", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);

        var panelDialogo = dialogo.getDialogPane();
        panelDialogo.getStyleClass().add("form-dialog");
        var hojaEstilos = ClienteController.class.getResource(
                "/styles/comun/vistas-formularios.css");
        if (hojaEstilos != null) {
            panelDialogo.getStylesheets().add(hojaEstilos.toExternalForm());
        }
        panelDialogo.getButtonTypes().addAll(crear, cancelar);
        panelDialogo.setContent(formulario.contenido());
        panelDialogo.setPrefWidth(720);

        Button botonCrear = (Button) panelDialogo.lookupButton(crear);
        botonCrear.getStyleClass().add("button-primary");
        botonCrear.addEventFilter(ActionEvent.ACTION, evento -> {
            String error = formulario.validar();
            if (error != null) {
                evento.consume();
                mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", error);
            }
        });

        Button botonCancelar = (Button) panelDialogo.lookupButton(cancelar);
        botonCancelar.getStyleClass().add("button-secondary");

        Optional<ButtonType> resultado = dialogo.showAndWait();
        if (resultado.isEmpty() || resultado.get() != crear) {
            return;
        }

        try {
            Cliente cliente = formulario.construirCliente();
            Automovil automovil = formulario.construirAutomovil();
            formulario.validarMarcaModelo();

            ClienteJdbcDAO.RegistroClienteAutomovil registro =
                    clienteDAO.registrarClienteConAutomovil(cliente, automovil, sesion);

            cargarClientes();
            seleccionarCliente(registro.getIdCliente());

            mostrarAlerta(Alert.AlertType.INFORMATION, "Cliente y vehículo creados",
                    "El cliente se registró con ID " + registro.getIdCliente()
                            + " y el vehículo con ID " + registro.getIdAutomovil() + ".");
        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al registrar",
                    "No se pudo registrar el cliente y su vehículo.");
            e.printStackTrace();
        }
    }

    private void seleccionarCliente(long idCliente) {
        if (idCliente <= 0) {
            return;
        }

        if (tfBuscar != null) {
            tfBuscar.clear();
        }
        if (clientesFiltrados != null) {
            clientesFiltrados.setPredicate(cliente -> true);
        }

        for (Cliente cliente : clientes) {
            if (cliente.getIdCliente() == idCliente) {
                tvClientes.getSelectionModel().select(cliente);
                tvClientes.scrollTo(cliente);
                return;
            }
        }
    }

    private Integer parsearTelefono(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            throw new IllegalArgumentException("El teléfono del cliente es obligatorio.");
        }
        try {
            return Integer.valueOf(texto.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El teléfono debe contener solo números.");
        }
    }

    private static Integer parsearEntero(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(texto.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---------------------------------------------------------------------
    // Ver vehículos del cliente y redirección a la vista de Vehículos
    // ---------------------------------------------------------------------

    private void verVehiculosCliente() {
        Cliente cliente = tvClientes.getSelectionModel().getSelectedItem();

        if (cliente == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Cliente no seleccionado",
                    "Selecciona un cliente para ver sus vehículos.");
            return;
        }

        List<Automovil> automoviles;
        try {
            automoviles = vehiculoDAO.listarPorCliente(cliente.getIdCliente());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar vehículos",
                    "No se pudieron cargar los vehículos del cliente.");
            e.printStackTrace();
            return;
        }

        if (automoviles.isEmpty()) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Sin vehículos",
                    "El cliente " + cliente.getNombre() + " no tiene vehículos registrados.");
            return;
        }

        Automovil seleccionado = automoviles.size() == 1
                ? automoviles.get(0)
                : elegirVehiculo(automoviles);

        if (seleccionado == null) {
            return;
        }

        if (alVerVehiculos != null) {
            alVerVehiculos.accept(seleccionado.getIdVehiculo());
        } else {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Vista de vehículos",
                    "No se pudo abrir la vista de vehículos desde este contexto.");
        }
    }

    private Automovil elegirVehiculo(List<Automovil> automoviles) {
        ComboBox<Automovil> combo = new ComboBox<>(
                FXCollections.observableArrayList(automoviles));
        combo.getSelectionModel().selectFirst();
        combo.setMaxWidth(Double.MAX_VALUE);

        VBox contenido = new VBox(8.0,
                new Label("Selecciona el vehículo que quieres ver:"), combo);

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Seleccionar Vehículo");
        dialogo.setHeaderText("El cliente tiene varios vehículos");
        dialogo.initOwner(tvClientes.getScene().getWindow());
        dialogo.getDialogPane().setContent(contenido);

        ButtonType ver = new ButtonType("Ver", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(ver, cancelar);

        Optional<ButtonType> resultado = dialogo.showAndWait();
        if (resultado.isPresent() && resultado.get() == ver) {
            return combo.getValue();
        }
        return null;
    }

    private void accionPendiente(String accion) {
        Cliente seleccionado = tvClientes.getSelectionModel().getSelectedItem();
        String detalle = seleccionado == null ? "" : "\nCliente: " + seleccionado.getNombre();

        mostrarAlerta(Alert.AlertType.INFORMATION, "Acción pendiente",
                accion + " se implementará en el siguiente sprint." + detalle);
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }

    // ---------------------------------------------------------------------
    // Formulario conjunto de cliente + vehículo
    // ---------------------------------------------------------------------

    private final class FormularioClienteVehiculo {

        private final TextField nombre = new TextField();
        private final TextField rut = new TextField();
        private final TextField telefono = new TextField();
        private final TextField correo = new TextField();
        private final TextField direccion = new TextField();

        private final ToggleGroup tgTipoVehiculo = new ToggleGroup();
        private final RadioButton rbAutomovil = new RadioButton("Automóvil");
        private final RadioButton rbMoto = new RadioButton("Moto");
        private final ComboBox<Marca> cbMarca = new ComboBox<>();
        private final ComboBox<Modelo> cbModelo = new ComboBox<>();
        private final TextField tfPatente = new TextField();
        private final ComboBox<Integer> cbAnio = new ComboBox<>();
        private final TextField tfKilometraje = new TextField();
        private final ToggleGroup tgTransmision = new ToggleGroup();
        private final RadioButton rbManual = new RadioButton("Manual");
        private final RadioButton rbAutomatico = new RadioButton("Automático");
        private final ToggleGroup tgCombustible = new ToggleGroup();
        private final RadioButton rbCombustion = new RadioButton("Combustión");
        private final RadioButton rbElectrico = new RadioButton("Eléctrico");

        private final ObservableList<Marca> marcas = FXCollections.observableArrayList();
        private final ObservableList<Modelo> modelos = FXCollections.observableArrayList();

        private TipoMarca tipoAutomovil;
        private TipoMarca tipoMoto;
        private TipoMarca tipoAmbos;

        private FormularioClienteVehiculo() {
            tipoAutomovil = tipoMarcaDAO.buscarPorCodigo(TipoMarca.CODIGO_AUTOMOVIL);
            tipoMoto = tipoMarcaDAO.buscarPorCodigo(TipoMarca.CODIGO_MOTO);
            tipoAmbos = tipoMarcaDAO.buscarPorCodigo(TipoMarca.CODIGO_AMBOS);

            if (tipoAutomovil == null || tipoMoto == null || tipoAmbos == null) {
                throw new IllegalArgumentException(
                        "El catálogo de tipos de marca está incompleto "
                                + "(AUTOMOVIL, MOTO, AMBOS).");
            }

            configurarControles();
            cargarAnios();
            cargarMarcas();
        }

        private void configurarControles() {
            nombre.setPromptText("Nombre completo");
            rut.setPromptText("12.345.678-9");
            telefono.setPromptText("912345678");
            correo.setPromptText("cliente@correo.cl");
            direccion.setPromptText("Calle, número, comuna");

            rbAutomovil.setToggleGroup(tgTipoVehiculo);
            rbMoto.setToggleGroup(tgTipoVehiculo);
            rbAutomovil.setSelected(true);

            rbManual.setToggleGroup(tgTransmision);
            rbAutomatico.setToggleGroup(tgTransmision);
            rbManual.setSelected(true);

            rbCombustion.setToggleGroup(tgCombustible);
            rbElectrico.setToggleGroup(tgCombustible);
            rbCombustion.setSelected(true);

            for (RadioButton radio : List.of(rbAutomovil, rbMoto, rbManual,
                    rbAutomatico, rbCombustion, rbElectrico)) {
                radio.getStyleClass().add("form-radio");
            }

            cbMarca.setItems(marcas);
            cbMarca.setPromptText("Selecciona la marca");
            cbModelo.setItems(modelos);
            cbModelo.setPromptText("Selecciona el modelo");
            cbModelo.setDisable(true);

            cbAnio.setPromptText("Año");
            tfPatente.setPromptText("Ej. ABCD12");
            tfKilometraje.setPromptText("Ej. 45000");

            rbAutomovil.selectedProperty().addListener(
                    (observable, anterior, seleccionado) -> {
                        if (Boolean.TRUE.equals(seleccionado)) {
                            cargarMarcas();
                        }
                    });
            rbMoto.selectedProperty().addListener(
                    (observable, anterior, seleccionado) -> {
                        if (Boolean.TRUE.equals(seleccionado)) {
                            cargarMarcas();
                        }
                    });
            cbMarca.valueProperty().addListener(
                    (observable, anterior, seleccionada) -> cargarModelos());
        }

        private void cargarAnios() {
            ObservableList<Integer> anios = FXCollections.observableArrayList();
            int anioActual = LocalDate.now().getYear();
            for (int anio = anioActual; anio >= 1900; anio--) {
                anios.add(anio);
            }
            cbAnio.setItems(anios);
        }

        private void cargarMarcas() {
            if (tipoAutomovil == null || tipoMoto == null || tipoAmbos == null) {
                return;
            }

            long idTipo = rbMoto.isSelected()
                    ? tipoMoto.getIdTipoMarca()
                    : tipoAutomovil.getIdTipoMarca();

            try {
                marcas.setAll(marcaDAO.listarPorTipo(
                        idTipo, tipoAmbos.getIdTipoMarca()));
            } catch (RuntimeException e) {
                marcas.clear();
                mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar marcas",
                        "No se pudieron cargar las marcas de vehículos.");
                e.printStackTrace();
            }

            cbMarca.getSelectionModel().clearSelection();
            cbMarca.setDisable(marcas.isEmpty());

            modelos.clear();
            cbModelo.getSelectionModel().clearSelection();
            cbModelo.setDisable(true);
        }

        private void cargarModelos() {
            Marca marca = cbMarca.getValue();

            if (marca == null) {
                modelos.clear();
                cbModelo.getSelectionModel().clearSelection();
                cbModelo.setDisable(true);
                return;
            }

            try {
                modelos.setAll(modeloDAO.listarPorMarca(
                        marca.getIdMarca(), rbAutomovil.isSelected()));
            } catch (RuntimeException e) {
                modelos.clear();
                mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar modelos",
                        "No se pudieron cargar los modelos de la marca.");
                e.printStackTrace();
            }

            cbModelo.getSelectionModel().clearSelection();
            cbModelo.setDisable(modelos.isEmpty());
        }

        private VBox contenido() {
            VBox raiz = new VBox(12.0);
            raiz.getStyleClass().add("form-popup");
            raiz.setPrefWidth(680.0);

            Label titulo = new Label("Registrar Cliente");
            titulo.getStyleClass().add("page-title");
            Label subtitulo = new Label(
                    "Registra los datos del cliente y asocia su vehículo.");
            subtitulo.getStyleClass().add("text-muted-sm");
            VBox cabecera = new VBox(2.0, titulo, subtitulo);

            GridPane clienteGrid = crearGrid();
            clienteGrid.addRow(0, crearEtiqueta("Nombre:"), nombre);
            clienteGrid.addRow(1, crearEtiqueta("RUT:"), rut);
            clienteGrid.addRow(2, crearEtiqueta("Teléfono:"), telefono);
            clienteGrid.addRow(3, crearEtiqueta("Correo:"), correo);
            clienteGrid.addRow(4, crearEtiqueta("Dirección:"), direccion);

            VBox seccionCliente = new VBox(10.0,
                    crearTituloSeccion("Datos del cliente"), clienteGrid);
            seccionCliente.getStyleClass().add("form-section");

            GridPane vehiculoGrid = crearGrid();

            HBox tipoVehiculo = new HBox(12.0, rbAutomovil, rbMoto);
            HBox transmision = new HBox(12.0, rbManual, rbAutomatico);
            HBox combustible = new HBox(12.0, rbCombustion, rbElectrico);

            int fila = 0;
            vehiculoGrid.addRow(fila++, crearEtiqueta("Tipo:"), tipoVehiculo);
            vehiculoGrid.addRow(fila++, crearEtiqueta("Marca:"), cbMarca);
            vehiculoGrid.addRow(fila++, crearEtiqueta("Modelo:"), cbModelo);
            vehiculoGrid.addRow(fila++, crearEtiqueta("Patente:"), tfPatente);
            vehiculoGrid.addRow(fila++, crearEtiqueta("Año:"), cbAnio);
            vehiculoGrid.addRow(fila++, crearEtiqueta("Kilometraje:"), tfKilometraje);
            vehiculoGrid.addRow(fila++, crearEtiqueta("Transmisión:"), transmision);
            vehiculoGrid.addRow(fila, crearEtiqueta("Combustible:"), combustible);

            VBox seccionVehiculo = new VBox(10.0,
                    crearTituloSeccion("Datos del vehículo"), vehiculoGrid);
            seccionVehiculo.getStyleClass().add("form-section");

            for (var control : List.of(nombre, rut, telefono, correo, direccion,
                    cbMarca, cbModelo, tfPatente, cbAnio, tfKilometraje)) {
                control.getStyleClass().add("form-field");
                control.setMaxWidth(Double.MAX_VALUE);
                GridPane.setHgrow(control, Priority.ALWAYS);
            }

            VBox formulario = new VBox(12.0, seccionCliente, seccionVehiculo);

            ScrollPane scroll = new ScrollPane(formulario);
            scroll.setFitToWidth(true);
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            // Limita la altura visible para que la barra de botones del
            // diálogo no quede fuera de la pantalla.
            scroll.setPrefViewportHeight(440.0);
            scroll.setMaxHeight(Double.MAX_VALUE);
            scroll.getStyleClass().add("view-scroll");
            VBox.setVgrow(scroll, Priority.ALWAYS);

            raiz.getChildren().addAll(cabecera, scroll);
            return raiz;
        }

        private Label crearEtiqueta(String texto) {
            Label etiqueta = new Label(texto);
            etiqueta.getStyleClass().add("form-label");
            return etiqueta;
        }

        private Label crearTituloSeccion(String texto) {
            Label etiqueta = new Label(texto);
            etiqueta.getStyleClass().add("card-title");
            return etiqueta;
        }

        private GridPane crearGrid() {
            GridPane grid = new GridPane();
            grid.setHgap(12.0);
            grid.setVgap(10.0);

            ColumnConstraints etiquetas = new ColumnConstraints();
            ColumnConstraints controles = new ColumnConstraints();
            controles.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().addAll(etiquetas, controles);

            return grid;
        }

        private String validar() {
            String nombreValor = nombre.getText() == null
                    ? ""
                    : nombre.getText().trim();
            if (nombreValor.isEmpty()) {
                return "El nombre del cliente es obligatorio.";
            }
            if (nombreValor.length() > 100) {
                return "El nombre del cliente no puede superar los 100 caracteres.";
            }

            String rutValor = rut.getText() == null ? "" : rut.getText().trim();
            if (rutValor.isEmpty()) {
                return "El RUT del cliente es obligatorio.";
            }
            if (rutValor.length() > 15) {
                return "El RUT del cliente no puede superar los 15 caracteres.";
            }

            Integer telefonoValor;
            try {
                telefonoValor = parsearTelefono(telefono.getText());
            } catch (IllegalArgumentException e) {
                return e.getMessage();
            }
            if (telefonoValor <= 0) {
                return "El teléfono del cliente debe ser mayor que cero.";
            }

            String correoValor = correo.getText() == null
                    ? ""
                    : correo.getText().trim();
            if (correoValor.isEmpty()) {
                return "El correo del cliente es obligatorio.";
            }
            if (correoValor.length() > 150) {
                return "El correo del cliente no puede superar los 150 caracteres.";
            }

            String direccionValor = direccion.getText() == null
                    ? ""
                    : direccion.getText().trim();
            if (direccionValor.length() > 200) {
                return "La dirección del cliente no puede superar los 200 caracteres.";
            }

            if (cbMarca.getValue() == null) {
                return "Selecciona la marca del vehículo.";
            }
            if (cbModelo.getValue() == null) {
                return "Selecciona el modelo del vehículo.";
            }

            String patente = tfPatente.getText() == null
                    ? ""
                    : tfPatente.getText().trim();
            if (patente.isEmpty()) {
                return "La patente del vehículo es obligatoria.";
            }
            if (patente.length() > 15) {
                return "La patente del vehículo no puede superar los 15 caracteres.";
            }

            if (cbAnio.getValue() == null) {
                return "Selecciona el año de fabricación del vehículo.";
            }
            int anioActual = LocalDate.now().getYear();
            if (cbAnio.getValue() < 1900 || cbAnio.getValue() > anioActual) {
                return "El año de fabricación debe estar entre 1900 y "
                        + anioActual + ".";
            }

            Integer kilometraje = parsearEntero(tfKilometraje.getText());
            if (kilometraje == null || kilometraje < 0) {
                return "El kilometraje debe ser un número mayor o igual a 0.";
            }

            if (tgTipoVehiculo.getSelectedToggle() == null) {
                return "Selecciona el tipo de vehículo.";
            }
            if (tgTransmision.getSelectedToggle() == null) {
                return "Selecciona la transmisión del vehículo.";
            }
            if (tgCombustible.getSelectedToggle() == null) {
                return "Selecciona el combustible del vehículo.";
            }

            return null;
        }

        private Cliente construirCliente() {
            return new Cliente(
                    nombre.getText().trim(),
                    parsearTelefono(telefono.getText()),
                    correo.getText().trim(),
                    direccion.getText().trim(),
                    rut.getText().trim());
        }

        private Automovil construirAutomovil() {
            Automovil automovil = new Automovil();
            automovil.setIdMarca(cbMarca.getValue().getIdMarca());
            automovil.setIdModelo(cbModelo.getValue().getIdModelo());
            automovil.setPatente(tfPatente.getText());
            automovil.setPatente(automovil.patenteNormalizada());
            automovil.setKilometraje(parsearEntero(tfKilometraje.getText()));
            automovil.setAnioFabricacion(LocalDate.of(cbAnio.getValue(), 1, 1));
            automovil.setEsAutomovil(rbAutomovil.isSelected());
            automovil.setEsManual(rbManual.isSelected());
            automovil.setEsACombustion(rbCombustion.isSelected());
            automovil.setEstadoTaller(EstadoTaller.EN_ESPERA);
            automovil.setActivo(true);
            return automovil;
        }

        private void validarMarcaModelo() {
            long idTipo = rbMoto.isSelected()
                    ? tipoMoto.getIdTipoMarca()
                    : tipoAutomovil.getIdTipoMarca();

            vehiculoDAO.validarMarcaModelo(
                    cbMarca.getValue().getIdMarca(),
                    cbModelo.getValue().getIdModelo(),
                    rbAutomovil.isSelected(),
                    idTipo,
                    tipoAmbos.getIdTipoMarca());
        }
    }
}
