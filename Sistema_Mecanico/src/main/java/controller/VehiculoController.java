package controller;

import dao.ClienteJdbcDAO;
import dao.MarcaJdbcDAO;
import dao.ModeloJdbcDAO;
import dao.TipoMarcaJdbcDAO;
import dao.VehiculoJdbcDAO;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.mainmodels.Automovil;
import model.mainmodels.Cliente;
import model.mainmodels.EstadoTaller;
import model.mainmodels.Marca;
import model.mainmodels.Modelo;
import model.mainmodels.TipoMarca;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class VehiculoController {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final VehiculoJdbcDAO vehiculoDAO = new VehiculoJdbcDAO();
    private final ClienteJdbcDAO clienteDAO = new ClienteJdbcDAO();
    private final TipoMarcaJdbcDAO tipoMarcaDAO = new TipoMarcaJdbcDAO();
    private final MarcaJdbcDAO marcaDAO = new MarcaJdbcDAO();
    private final ModeloJdbcDAO modeloDAO = new ModeloJdbcDAO();

    private final ObservableList<Automovil> vehiculos = FXCollections.observableArrayList();
    private FilteredList<Automovil> vehiculosFiltrados;

    private final ObservableList<Marca> marcas = FXCollections.observableArrayList();
    private final ObservableList<Modelo> modelos = FXCollections.observableArrayList();
    private final ObservableList<Cliente> clientesCombo = FXCollections.observableArrayList();
    private FilteredList<Cliente> clientesFiltradosCombo;

    private TipoMarca tipoAutomovil;
    private TipoMarca tipoMoto;
    private TipoMarca tipoAmbos;
    private boolean actualizandoComboCliente;

    @FXML
    private TextField tfBuscarVehiculo;

    @FXML
    private Button btnRegistrarVehiculo;

    @FXML
    private Button btnHistorialTecnico;

    @FXML
    private Label lblTotalVehiculos;

    @FXML
    private Label lblEnTaller;

    @FXML
    private Label lblListosEntrega;

    @FXML
    private Label lblEnEspera;

    @FXML
    private Label lblTotalRegistros;

    @FXML
    private TableView<Automovil> tvVehiculos;

    @FXML
    private TableColumn<Automovil, String> colPatente;

    @FXML
    private TableColumn<Automovil, String> colMarca;

    @FXML
    private TableColumn<Automovil, String> colModelo;

    @FXML
    private TableColumn<Automovil, String> colAnio;

    @FXML
    private TableColumn<Automovil, String> colPropietario;

    @FXML
    private TableColumn<Automovil, Integer> colKilometraje;

    @FXML
    private TableColumn<Automovil, String> colEstado;

    @FXML
    private TableColumn<Automovil, String> colAcciones;

    @FXML
    private Label lblFichaPatente;

    @FXML
    private Label lblFichaUltimoServicio;

    @FXML
    private Button btnVerOrdenTrabajo;

    @FXML
    private Button btnRegistrarDiagnostico;

    @FXML
    private Button btnEditarDatos;

    // Controles del pop-up de registro de vehículo (definidos en vehiculo-view.fxml)
    @FXML
    private VBox popupRegistroVehiculo;

    @FXML
    private VBox panelClienteExistente;

    @FXML
    private VBox panelClienteNuevo;

    @FXML
    private RadioButton rbClienteExistente;

    @FXML
    private RadioButton rbClienteNuevo;

    @FXML
    private Button btnCancelarRegistroVehiculo;

    @FXML
    private Button btnGuardarVehiculo;

    @FXML
    private ComboBox<Marca> cbMarca;

    @FXML
    private ComboBox<Modelo> cbModelo;

    @FXML
    private TextField tfPatente;

    @FXML
    private ComboBox<Integer> cbAnioFabricacion;

    @FXML
    private TextField tfKilometraje;

    @FXML
    private ToggleGroup tgTipoVehiculo;

    @FXML
    private RadioButton rbAutomovil;

    @FXML
    private RadioButton rbMoto;

    @FXML
    private ToggleGroup tgTransmision;

    @FXML
    private RadioButton rbManual;

    @FXML
    private RadioButton rbAutomatico;

    @FXML
    private ToggleGroup tgCombustible;

    @FXML
    private RadioButton rbCombustion;

    @FXML
    private RadioButton rbElectrico;

    @FXML
    private ComboBox<Cliente> cbClienteExistente;

    @FXML
    private TextField tfClienteNombre;

    @FXML
    private TextField tfClienteRut;

    @FXML
    private TextField tfClienteTelefono;

    @FXML
    private TextField tfClienteCorreo;

    @FXML
    private TextField tfClienteDireccion;

    @FXML
    private Label lblAvisoCliente;

    private Dialog<Void> dialogoRegistroVehiculo;

    @FXML
    public void initialize() {
        configurarColumnas();
        configurarTabla();
        configurarAcciones();
        configurarPopupRegistroVehiculo();
        cargarVehiculos();
    }

    /**
     * Selecciona en la tabla el vehículo indicado. Lo usa la vista de Clientes
     * al presionar «Ver vehículos». La lista se consulta desde la base; aquí
     * solo se busca el vehículo ya cargado y se limpian los filtros de la vista.
     */
    public void seleccionarVehiculo(long idVehiculo) {
        if (idVehiculo <= 0) {
            return;
        }

        Automovil seleccionado = buscarVehiculo(idVehiculo);
        if (seleccionado == null) {
            cargarVehiculos();
            seleccionado = buscarVehiculo(idVehiculo);
        }

        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Vehículo no encontrado",
                    "No se encontró el vehículo en la lista de la empresa.");
            return;
        }

        if (tfBuscarVehiculo != null) {
            tfBuscarVehiculo.clear();
        }
        if (vehiculosFiltrados != null) {
            vehiculosFiltrados.setPredicate(vehiculo -> true);
        }

        tvVehiculos.getSelectionModel().select(seleccionado);
        tvVehiculos.scrollTo(seleccionado);
    }

    private Automovil buscarVehiculo(long idVehiculo) {
        for (Automovil vehiculo : vehiculos) {
            if (vehiculo.getIdVehiculo() == idVehiculo) {
                return vehiculo;
            }
        }
        return null;
    }

    private void configurarColumnas() {
        colPatente.setCellValueFactory(new PropertyValueFactory<>("patente"));
        colMarca.setCellValueFactory(new PropertyValueFactory<>("nombreMarca"));
        colModelo.setCellValueFactory(new PropertyValueFactory<>("nombreModelo"));
        colPropietario.setCellValueFactory(new PropertyValueFactory<>("nombreCliente"));
        colKilometraje.setCellValueFactory(new PropertyValueFactory<>("kilometraje"));

        colAnio.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                dato.getValue().getAnioFabricacion() == null
                        ? "—"
                        : String.valueOf(dato.getValue().getAnioFabricacion().getYear())));

        colEstado.setCellValueFactory(new PropertyValueFactory<>("estadoTaller"));
        colAcciones.setCellValueFactory(dato -> new ReadOnlyStringWrapper("—"));
    }

    private void configurarTabla() {
        vehiculosFiltrados = new FilteredList<>(vehiculos, vehiculo -> true);
        tvVehiculos.setItems(vehiculosFiltrados);

        tvVehiculos.getSelectionModel().selectedItemProperty().addListener(
                (observable, anterior, seleccionado) -> mostrarFicha(seleccionado));

        tfBuscarVehiculo.textProperty().addListener(
                (observable, anterior, texto) -> filtrar(texto));

        deshabilitarAccionesFicha();
    }

    private void configurarAcciones() {
        btnRegistrarVehiculo.setOnAction(event -> abrirFormularioRegistroVehiculo());
        btnHistorialTecnico.setOnAction(event -> accionPendiente("Historial Técnico"));

        btnVerOrdenTrabajo.setOnAction(event -> accionPendiente("Ver Orden de Trabajo"));
        btnRegistrarDiagnostico.setOnAction(event -> accionPendiente("Registrar Diagnóstico"));
        btnEditarDatos.setOnAction(event -> accionPendiente("Editar Datos"));
    }

    private void configurarPopupRegistroVehiculo() {
        cbMarca.setItems(marcas);
        cbModelo.setItems(modelos);
        cbModelo.setDisable(true);

        configurarComboClientes();

        // El año es un ComboBox editable: sin converter, al escribir el valor
        // llega como String y provoca ClassCastException al tratarlo como Integer.
        cbAnioFabricacion.setConverter(new StringConverter<Integer>() {
            @Override
            public String toString(Integer anio) {
                return anio == null ? "" : anio.toString();
            }

            @Override
            public Integer fromString(String texto) {
                return parsearEntero(texto);
            }
        });

        btnCancelarRegistroVehiculo.setOnAction(evento -> cerrarFormularioRegistroVehiculo());
        btnGuardarVehiculo.setOnAction(evento -> {
            // Revalida con el texto actual antes de intentar guardar.
            actualizarEstadoBotonGuardar();
            guardarVehiculo();
        });

        rbClienteExistente.selectedProperty().addListener(
                (observable, anterior, seleccionado) -> actualizarSeleccionCliente());
        rbClienteNuevo.selectedProperty().addListener(
                (observable, anterior, seleccionado) -> actualizarSeleccionCliente());

        rbAutomovil.selectedProperty().addListener((observable, anterior, seleccionado) -> {
            if (Boolean.TRUE.equals(seleccionado)) {
                cargarMarcasPorTipo();
            }
        });
        rbMoto.selectedProperty().addListener((observable, anterior, seleccionado) -> {
            if (Boolean.TRUE.equals(seleccionado)) {
                cargarMarcasPorTipo();
            }
        });

        cbMarca.valueProperty().addListener(
                (observable, anterior, seleccionada) -> cargarModelosPorMarca());
        cbModelo.valueProperty().addListener(
                (observable, anterior, seleccionado) -> actualizarEstadoBotonGuardar());

        tfPatente.textProperty().addListener(
                (observable, anterior, texto) -> actualizarEstadoBotonGuardar());
        tfKilometraje.textProperty().addListener(
                (observable, anterior, texto) -> actualizarEstadoBotonGuardar());
        tfKilometraje.focusedProperty().addListener(
                (observable, anterior, enfocado) -> {
                    if (!enfocado) {
                        actualizarEstadoBotonGuardar();
                    }
                });

        cbAnioFabricacion.valueProperty().addListener(
                (observable, anterior, valor) -> actualizarEstadoBotonGuardar());
        if (cbAnioFabricacion.getEditor() != null) {
            cbAnioFabricacion.getEditor().textProperty().addListener(
                    (observable, anterior, texto) -> actualizarEstadoBotonGuardar());
        }

        tfClienteNombre.textProperty().addListener(
                (observable, anterior, texto) -> actualizarEstadoBotonGuardar());
        tfClienteRut.textProperty().addListener(
                (observable, anterior, texto) -> actualizarEstadoBotonGuardar());
        tfClienteTelefono.textProperty().addListener(
                (observable, anterior, texto) -> actualizarEstadoBotonGuardar());
        tfClienteCorreo.textProperty().addListener(
                (observable, anterior, texto) -> actualizarEstadoBotonGuardar());
        tfClienteDireccion.textProperty().addListener(
                (observable, anterior, texto) -> actualizarEstadoBotonGuardar());

        actualizarSeleccionCliente();
        actualizarEstadoBotonGuardar();
    }

    private void configurarComboClientes() {
        clientesFiltradosCombo = new FilteredList<>(clientesCombo, cliente -> true);
        cbClienteExistente.setItems(clientesFiltradosCombo);
        cbClienteExistente.setConverter(new StringConverter<Cliente>() {
            @Override
            public String toString(Cliente cliente) {
                return textoCliente(cliente);
            }

            @Override
            public Cliente fromString(String texto) {
                if (texto == null) {
                    return null;
                }

                String valor = texto.trim();
                if (valor.isEmpty()) {
                    return null;
                }

                Cliente actual = cbClienteExistente.getValue();
                if (actual != null && (valor.equals(textoCliente(actual))
                        || valor.equalsIgnoreCase(actual.getNombre()))) {
                    return actual;
                }

                for (Cliente cliente : clientesCombo) {
                    if (valor.equals(textoCliente(cliente))
                            || valor.equalsIgnoreCase(cliente.getNombre())) {
                        return cliente;
                    }
                }

                return null;
            }
        });

        cbClienteExistente.getEditor().textProperty().addListener((observable, anterior, texto) -> {
            if (actualizandoComboCliente) {
                return;
            }

            Cliente seleccionado = cbClienteExistente.getValue();
            String valor = texto == null ? "" : texto.trim();

            if (seleccionado != null && valor.equals(textoCliente(seleccionado))) {
                return;
            }

            // No se limpia el valor seleccionado aquí: el texto del editor puede
            // cambiar antes de que el ComboBox actualice su valor. La selección
            // se confirma al perder el foco mediante fromString(...).
            String busqueda = valor.toLowerCase();
            clientesFiltradosCombo.setPredicate(cliente -> busqueda.isEmpty()
                    || contiene(cliente.getNombre(), busqueda)
                    || contiene(cliente.getRut(), busqueda));

            actualizarEstadoBotonGuardar();
        });

        cbClienteExistente.valueProperty().addListener((observable, anterior, seleccionado) -> {
            if (seleccionado != null && !actualizandoComboCliente) {
                actualizandoComboCliente = true;
                cbClienteExistente.getEditor().setText(textoCliente(seleccionado));
                actualizandoComboCliente = false;
            }
            actualizarEstadoBotonGuardar();
        });

        // Al escribir y presionar Enter se selecciona el primer cliente filtrado.
        // Así el usuario no queda con texto escrito pero sin cliente seleccionado.
        cbClienteExistente.getEditor().setOnAction(evento -> {
            Cliente seleccionado = cbClienteExistente.getValue();
            String texto = cbClienteExistente.getEditor().getText();

            if (seleccionado != null && texto != null
                    && textoCliente(seleccionado).equals(texto.trim())) {
                return;
            }
            if (clientesFiltradosCombo.isEmpty()) {
                return;
            }

            Cliente primero = clientesFiltradosCombo.get(0);
            cbClienteExistente.setValue(primero);
            actualizandoComboCliente = true;
            cbClienteExistente.getEditor().setText(textoCliente(primero));
            actualizandoComboCliente = false;
            actualizarEstadoBotonGuardar();
        });
    }

    private void abrirFormularioRegistroVehiculo() {
        if (dialogoRegistroVehiculo == null) {
            dialogoRegistroVehiculo = new Dialog<>();
            dialogoRegistroVehiculo.setTitle("Registrar Vehículo");
            dialogoRegistroVehiculo.setHeaderText(null);
            dialogoRegistroVehiculo.initModality(Modality.WINDOW_MODAL);
            if (btnRegistrarVehiculo.getScene() != null
                    && btnRegistrarVehiculo.getScene().getWindow() != null) {
                dialogoRegistroVehiculo.initOwner(btnRegistrarVehiculo.getScene().getWindow());
            }

            DialogPane panelDialogo = dialogoRegistroVehiculo.getDialogPane();
            panelDialogo.getStyleClass().add("form-dialog");
            java.net.URL hojaEstilos = getClass().getResource(
                    "/styles/comun/vistas-formularios.css");
            if (hojaEstilos != null) {
                panelDialogo.getStylesheets().add(hojaEstilos.toExternalForm());
            }
            panelDialogo.setContent(popupRegistroVehiculo);
            panelDialogo.getButtonTypes().clear();
            panelDialogo.setPrefSize(820, 560);
        }

        boolean tiposOk;
        try {
            tiposOk = cargarTipos();
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar catálogos",
                    "No se pudieron cargar los tipos de marca.");
            e.printStackTrace();
            return;
        }

        cargarAnios();
        limpiarFormulario();
        cargarClientesExistentes();

        rbClienteExistente.setSelected(true);
        actualizarSeleccionCliente();
        actualizarEstadoBotonGuardar();

        if (!tiposOk) {
            mostrarAlerta(Alert.AlertType.WARNING, "Catálogo incompleto",
                    "No están definidos los tipos AUTOMOVIL, MOTO y AMBOS. No se podrá guardar.");
        }

        dialogoRegistroVehiculo.showAndWait();
    }

    private boolean cargarTipos() {
        tipoAutomovil = tipoMarcaDAO.buscarPorCodigo(TipoMarca.CODIGO_AUTOMOVIL);
        tipoMoto = tipoMarcaDAO.buscarPorCodigo(TipoMarca.CODIGO_MOTO);
        tipoAmbos = tipoMarcaDAO.buscarPorCodigo(TipoMarca.CODIGO_AMBOS);
        return tipoAutomovil != null && tipoMoto != null && tipoAmbos != null;
    }

    private void cargarAnios() {
        ObservableList<Integer> anios = FXCollections.observableArrayList();
        int anioActual = LocalDate.now().getYear();
        for (int anio = anioActual; anio >= 1900; anio--) {
            anios.add(anio);
        }
        cbAnioFabricacion.setItems(anios);
    }

    private void cargarClientesExistentes() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            return;
        }

        try {
            clientesCombo.setAll(clienteDAO.listarClientesActivos(sesion.getIdEmpresa()));
            clientesFiltradosCombo.setPredicate(cliente -> true);

            actualizandoComboCliente = true;
            cbClienteExistente.setValue(null);
            cbClienteExistente.getEditor().clear();
            actualizandoComboCliente = false;

            actualizarEstadoBotonGuardar();
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar clientes",
                    "No se pudieron cargar los clientes de la empresa.");
            e.printStackTrace();
        }
    }

    private void limpiarFormulario() {
        tfPatente.clear();
        tfKilometraje.clear();

        cbAnioFabricacion.setValue(null);
        if (cbAnioFabricacion.getEditor() != null) {
            cbAnioFabricacion.getEditor().clear();
        }

        rbAutomovil.setSelected(true);
        rbManual.setSelected(true);
        rbCombustion.setSelected(true);
        rbClienteExistente.setSelected(true);

        // Limpia valores, selección e ítems para que al reabrir el popup no
        // queden datos visuales de una apertura anterior.
        cbMarca.setValue(null);
        cbModelo.setValue(null);
        cbMarca.getSelectionModel().clearSelection();
        cbModelo.getSelectionModel().clearSelection();
        marcas.clear();
        modelos.clear();
        cbModelo.setDisable(true);

        actualizandoComboCliente = true;
        cbClienteExistente.setValue(null);
        cbClienteExistente.getEditor().clear();
        actualizandoComboCliente = false;

        if (clientesFiltradosCombo != null) {
            clientesFiltradosCombo.setPredicate(cliente -> true);
        }

        tfClienteNombre.clear();
        tfClienteRut.clear();
        tfClienteTelefono.clear();
        tfClienteCorreo.clear();
        tfClienteDireccion.clear();

        actualizarSeleccionCliente();

        if (tipoAutomovil != null && tipoMoto != null && tipoAmbos != null) {
            cargarMarcasPorTipo();
            cbMarca.setValue(null);
            cbModelo.setValue(null);
            cbModelo.setDisable(true);
        } else {
            cbMarca.setDisable(true);
            actualizarEstadoBotonGuardar();
        }
    }

    private void cargarMarcasPorTipo() {
        if (tipoAutomovil == null || tipoMoto == null || tipoAmbos == null) {
            marcas.clear();
            cbMarca.setDisable(true);
            modelos.clear();
            cbModelo.setDisable(true);
            actualizarEstadoBotonGuardar();
            return;
        }

        long idTipoSeleccionado = rbMoto.isSelected()
                ? tipoMoto.getIdTipoMarca()
                : tipoAutomovil.getIdTipoMarca();

        try {
            marcas.setAll(marcaDAO.listarPorTipo(
                    idTipoSeleccionado, tipoAmbos.getIdTipoMarca()));
        } catch (RuntimeException e) {
            marcas.clear();
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar marcas",
                    "No se pudieron cargar las marcas.");
            e.printStackTrace();
        }

        cbMarca.setDisable(marcas.isEmpty());
        cbMarca.getSelectionModel().clearSelection();

        modelos.clear();
        cbModelo.getSelectionModel().clearSelection();
        cbModelo.setDisable(true);

        actualizarEstadoBotonGuardar();
    }

    private void cargarModelosPorMarca() {
        Marca marca = cbMarca.getValue();

        if (marca == null) {
            modelos.clear();
            cbModelo.setDisable(true);
            actualizarEstadoBotonGuardar();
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

        cbModelo.setDisable(modelos.isEmpty());
        cbModelo.getSelectionModel().clearSelection();

        actualizarEstadoBotonGuardar();
    }

    private void actualizarSeleccionCliente() {
        boolean clienteNuevo = rbClienteNuevo.isSelected();

        panelClienteNuevo.setVisible(clienteNuevo);
        panelClienteNuevo.setManaged(clienteNuevo);
        panelClienteExistente.setVisible(!clienteNuevo);
        panelClienteExistente.setManaged(!clienteNuevo);

        actualizarEstadoBotonGuardar();
    }

    private void actualizarEstadoBotonGuardar() {
        String error = validarFormulario();

        // El botón no se bloquea: al pulsarlo se vuelve a validar con el texto
        // actual. Así un mensaje viejo no impide recuperar el formulario.
        btnGuardarVehiculo.setDisable(false);

        if (lblAvisoCliente != null) {
            lblAvisoCliente.setText(error == null ? "Listo para guardar." : error);
        }
    }

    private String validarFormulario() {
        if (tipoAutomovil == null || tipoMoto == null || tipoAmbos == null) {
            return "El catálogo de tipos de marca está incompleto.";
        }
        if (cbMarca.getValue() == null) {
            return "Selecciona una marca.";
        }
        if (cbModelo.getValue() == null) {
            return "Selecciona un modelo.";
        }
        if (estaVacio(tfPatente.getText())) {
            return "La patente es obligatoria.";
        }
        if (tfPatente.getText().trim().length() > 15) {
            return "La patente no puede superar los 15 caracteres.";
        }

        Integer anio = obtenerAnio();
        int anioActual = LocalDate.now().getYear();
        if (anio == null || anio < 1900 || anio > anioActual) {
            return "El año de fabricación debe estar entre 1900 y " + anioActual + ".";
        }

        Integer kilometraje = parsearEntero(tfKilometraje.getText());
        if (kilometraje == null || kilometraje < 0) {
            return "El kilometraje debe ser un número entero mayor o igual a 0 (ej. 45000 o 45.000).";
        }

        if (rbClienteExistente.isSelected()) {
            if (!clienteSeleccionadoValido()) {
                return "Selecciona un cliente de la lista.";
            }
        } else if (rbClienteNuevo.isSelected()) {
            if (estaVacio(tfClienteNombre.getText())
                    || estaVacio(tfClienteRut.getText())
                    || estaVacio(tfClienteTelefono.getText())
                    || estaVacio(tfClienteCorreo.getText())) {
                return "Completa nombre, RUT, teléfono y correo del cliente.";
            }

            Integer telefono = parsearEntero(tfClienteTelefono.getText());
            if (telefono == null || telefono <= 0) {
                return "El teléfono del cliente debe ser numérico.";
            }
        } else {
            return "Selecciona cliente existente o registra uno nuevo.";
        }

        return null;
    }

    private boolean clienteSeleccionadoValido() {
        Cliente seleccionado = cbClienteExistente.getValue();
        if (seleccionado == null) {
            return false;
        }

        String texto = cbClienteExistente.getEditor().getText();
        if (texto == null || texto.isBlank()) {
            return false;
        }

        String valor = texto.trim();
        return valor.equals(textoCliente(seleccionado))
                || valor.equalsIgnoreCase(seleccionado.getNombre());
    }

    private void guardarVehiculo() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        String error = validarFormulario();
        if (error != null) {
            actualizarEstadoBotonGuardar();
            mostrarAlerta(Alert.AlertType.WARNING, "Datos incompletos", error);
            return;
        }

        try {
            Automovil automovil = construirAutomovil();

            if (rbClienteExistente.isSelected()) {
                Cliente seleccionado = cbClienteExistente.getValue();
                Cliente clienteActivo = clienteDAO.buscarClienteActivo(
                        seleccionado.getIdCliente(), sesion.getIdEmpresa());

                if (clienteActivo == null) {
                    throw new IllegalArgumentException(
                            "El cliente seleccionado no está activo o no pertenece a tu empresa.");
                }

                validarMarcaModelo(automovil);
                vehiculoDAO.registrarAutomovil(automovil, clienteActivo.getIdCliente());

            } else if (rbClienteNuevo.isSelected()) {
                Cliente cliente = construirClienteNuevo();
                validarMarcaModelo(automovil);
                clienteDAO.registrarClienteConAutomovil(cliente, automovil, sesion);
            }

            // Cierra el formulario y refresca la lista inmediatamente al guardar,
            // sin un diálogo de confirmación posterior que obligue a pulsar Aceptar.
            cerrarFormularioRegistroVehiculo();
            limpiarFormulario();
            cargarVehiculos();
            cargarClientesExistentes();

        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al registrar",
                    "No se pudo registrar el vehículo.");
            e.printStackTrace();
        }
    }

    private void validarMarcaModelo(Automovil automovil) {
        long idTipoSeleccionado = rbMoto.isSelected()
                ? tipoMoto.getIdTipoMarca()
                : tipoAutomovil.getIdTipoMarca();

        vehiculoDAO.validarMarcaModelo(
                automovil.getIdMarca(),
                automovil.getIdModelo(),
                automovil.isEsAutomovil(),
                idTipoSeleccionado,
                tipoAmbos.getIdTipoMarca());
    }

    private Automovil construirAutomovil() {
        Marca marca = cbMarca.getValue();
        Modelo modelo = cbModelo.getValue();

        Automovil automovil = new Automovil();
        automovil.setIdMarca(marca.getIdMarca());
        automovil.setIdModelo(modelo.getIdModelo());
        automovil.setPatente(tfPatente.getText());
        automovil.setPatente(automovil.patenteNormalizada());
        automovil.setKilometraje(parsearEntero(tfKilometraje.getText()));
        automovil.setAnioFabricacion(LocalDate.of(obtenerAnio(), 1, 1));
        automovil.setEsAutomovil(rbAutomovil.isSelected());
        automovil.setEsManual(rbManual.isSelected());
        automovil.setEsACombustion(rbCombustion.isSelected());
        automovil.setEstadoTaller(EstadoTaller.EN_ESPERA);
        automovil.setActivo(true);
        return automovil;
    }

    private Cliente construirClienteNuevo() {
        return new Cliente(
                tfClienteNombre.getText().trim(),
                parsearEntero(tfClienteTelefono.getText()),
                tfClienteCorreo.getText().trim(),
                tfClienteDireccion.getText().trim(),
                tfClienteRut.getText().trim());
    }

    private Integer obtenerAnio() {
        // En un ComboBox editable, al escribir el valor puede llegar como
        // String aunque el combo esté declarado como ComboBox<Integer>.
        Object valor = cbAnioFabricacion.getValue();
        if (valor instanceof Integer) {
            return (Integer) valor;
        }
        if (valor instanceof String) {
            Integer parseado = parsearEntero((String) valor);
            if (parseado != null) {
                return parseado;
            }
        }
        return cbAnioFabricacion.getEditor() == null
                ? null
                : parsearEntero(cbAnioFabricacion.getEditor().getText());
    }

    private Integer parsearEntero(String texto) {
        if (texto == null) {
            return null;
        }

        String valor = texto.strip()
                .replaceAll("[\\s\\p{Cf}]", "");

        if (valor.isEmpty()) {
            return null;
        }

        if (!valor.matches("\\d+")) {
            // Acepta separadores de miles: 45.000, 45,000, 1.234.567.
            if (!valor.matches("\\d{1,3}([.,]\\d{3})+")) {
                return null;
            }
            valor = valor.replace(".", "").replace(",", "");
        }

        try {
            return Integer.valueOf(valor);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean estaVacio(String valor) {
        return valor == null || valor.trim().isEmpty();
    }

    private String textoCliente(Cliente cliente) {
        if (cliente == null) {
            return "";
        }
        String rut = cliente.getRut();
        return rut == null || rut.isBlank()
                ? cliente.getNombre()
                : cliente.getNombre() + " - " + rut;
    }

    private void cerrarFormularioRegistroVehiculo() {
        if (dialogoRegistroVehiculo == null) {
            return;
        }

        if (dialogoRegistroVehiculo.getDialogPane().getScene() != null
                && dialogoRegistroVehiculo.getDialogPane().getScene().getWindow() instanceof Stage) {
            ((Stage) dialogoRegistroVehiculo.getDialogPane().getScene().getWindow()).close();
        } else {
            dialogoRegistroVehiculo.close();
        }
    }

    private void cargarVehiculos() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();

        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            actualizarEstadisticas();
            return;
        }

        try {
            vehiculos.setAll(vehiculoDAO.listarPorEmpresa(sesion.getIdEmpresa()));
            actualizarEstadisticas();
            mostrarFicha(null);
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar vehículos",
                    "No se pudieron cargar los vehículos de la empresa.");
            e.printStackTrace();
            actualizarEstadisticas();
        }
    }

    private void filtrar(String texto) {
        String busqueda = texto == null ? "" : texto.trim().toLowerCase();

        vehiculosFiltrados.setPredicate(vehiculo -> {
            if (busqueda.isEmpty()) {
                return true;
            }

            return contiene(vehiculo.getPatente(), busqueda)
                    || contiene(vehiculo.getNombreMarca(), busqueda)
                    || contiene(vehiculo.getNombreModelo(), busqueda)
                    || contiene(vehiculo.getNombreCliente(), busqueda);
        });

        actualizarTotalRegistros();
    }

    private boolean contiene(String valor, String busqueda) {
        return valor != null && valor.toLowerCase().contains(busqueda);
    }

    private void actualizarEstadisticas() {
        lblTotalVehiculos.setText(String.valueOf(vehiculos.size()));

        long enTaller = vehiculos.stream()
                .filter(vehiculo -> EstadoTaller.EN_TALLER.equalsIgnoreCase(vehiculo.getEstadoTaller()))
                .count();
        long listos = vehiculos.stream()
                .filter(vehiculo -> EstadoTaller.LISTO.equalsIgnoreCase(vehiculo.getEstadoTaller()))
                .count();
        long enEspera = vehiculos.stream()
                .filter(vehiculo -> EstadoTaller.EN_ESPERA.equalsIgnoreCase(vehiculo.getEstadoTaller()))
                .count();

        lblEnTaller.setText(String.valueOf(enTaller));
        lblListosEntrega.setText(String.valueOf(listos));
        lblEnEspera.setText(String.valueOf(enEspera));
        actualizarTotalRegistros();
    }

    private void actualizarTotalRegistros() {
        if (lblTotalRegistros != null && vehiculosFiltrados != null) {
            lblTotalRegistros.setText(
                    "Total registros: " + vehiculosFiltrados.size());
        }
    }

    private void mostrarFicha(Automovil automovil) {
        if (automovil == null) {
            lblFichaPatente.setText("—");
            lblFichaUltimoServicio.setText("—");
            deshabilitarAccionesFicha();
            return;
        }

        lblFichaPatente.setText(automovil.getPatente());
        lblFichaUltimoServicio.setText(ultimoServicio(automovil.getIdVehiculo()));
        habilitarAccionesFicha();
    }

    private String ultimoServicio(long idVehiculo) {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null || idVehiculo <= 0) {
            return "—";
        }

        try {
            LocalDate fecha = vehiculoDAO.ultimoServicio(idVehiculo, sesion.getIdEmpresa());
            return fecha == null ? "—" : FORMATO_FECHA.format(fecha);
        } catch (RuntimeException e) {
            return "—";
        }
    }

    private void habilitarAccionesFicha() {
        btnVerOrdenTrabajo.setDisable(false);
        btnRegistrarDiagnostico.setDisable(false);
        btnEditarDatos.setDisable(false);
    }

    private void deshabilitarAccionesFicha() {
        btnVerOrdenTrabajo.setDisable(true);
        btnRegistrarDiagnostico.setDisable(true);
        btnEditarDatos.setDisable(true);
    }

    private void accionPendiente(String accion) {
        Automovil automovil = tvVehiculos.getSelectionModel().getSelectedItem();
        String detalle = automovil == null
                ? ""
                : "\nAutomóvil: " + automovil.getPatente() + " - "
                    + automovil.getNombreMarca() + " " + automovil.getNombreModelo();

        mostrarAlerta(Alert.AlertType.INFORMATION, "Acción pendiente",
                accion + " se implementará en el siguiente sprint." + detalle);
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        DialogPane panel = alerta.getDialogPane();
        panel.getStyleClass().add("form-dialog");
        java.net.URL hojaEstilos = getClass().getResource(
                "/styles/comun/vistas-formularios.css");
        if (hojaEstilos != null) {
            panel.getStylesheets().add(hojaEstilos.toExternalForm());
        }
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
