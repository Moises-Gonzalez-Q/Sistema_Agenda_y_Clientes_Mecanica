package controller;

import dao.ClienteJdbcDAO;
import model.mainmodels.Cliente;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import model.login.GestorSesion;
import model.mainmodels.Automovil;
import model.login.SesionUsuario;

import java.util.List;
import java.util.Optional;

public class ClienteController {

    private final ClienteJdbcDAO clienteDAO = new ClienteJdbcDAO();
    private final ObservableList<Cliente> clientes = FXCollections.observableArrayList();
    private FilteredList<Cliente> clientesFiltrados;

    @FXML
    private TextField tfBuscar;

    @FXML
    private Button btnNuevoCliente;

    @FXML
    private Button btnExportar;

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

    private void configurarColumnas() {
        colId.setCellValueFactory(new PropertyValueFactory<>("idCliente"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colRut.setCellValueFactory(new PropertyValueFactory<>("rut"));
        colTelefono.setCellValueFactory(new PropertyValueFactory<>("numeroTelefono"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("correo"));
        colVehiculos.setCellValueFactory(dato ->
                new ReadOnlyIntegerWrapper(dato.getValue().getAutomoviles().size()).asObject());

        // La última visita no tiene columna; el estado sí viene de cliente.activo.
        colUltimaVisita.setCellValueFactory(dato -> new ReadOnlyStringWrapper("—"));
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
        btnExportar.setOnAction(event -> accionPendiente("Exportar Excel"));

        btnEditarCliente.setOnAction(event -> accionPendiente("Editar Cliente"));
        btnEliminarCliente.setOnAction(event -> accionPendiente("Eliminar Cliente"));
        btnVerVehiculos.setOnAction(event -> mostrarVehiculosCliente());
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
        lblDetalleFechaRegistro.setText("—");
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

    private void abrirFormularioNuevoCliente() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();

        if (sesion == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Nuevo Cliente");
        dialogo.setHeaderText("Registrar un nuevo cliente");
        dialogo.initOwner(tvClientes.getScene().getWindow());

        ButtonType crear = new ButtonType("Crear", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(crear, cancelar);

        TextField nombre = new TextField();
        nombre.setPromptText("Nombre completo");
        TextField rut = new TextField();
        rut.setPromptText("12.345.678-9");
        TextField telefono = new TextField();
        telefono.setPromptText("912345678");
        TextField correo = new TextField();
        correo.setPromptText("cliente@correo.cl");
        TextField direccion = new TextField();
        direccion.setPromptText("Calle, número, comuna");

        GridPane formulario = new GridPane();
        formulario.setHgap(10);
        formulario.setVgap(8);
        formulario.addRow(0, new Label("Nombre:"), nombre);
        formulario.addRow(1, new Label("RUT:"), rut);
        formulario.addRow(2, new Label("Teléfono:"), telefono);
        formulario.addRow(3, new Label("Correo:"), correo);
        formulario.addRow(4, new Label("Dirección:"), direccion);

        dialogo.getDialogPane().setContent(formulario);

        Optional<ButtonType> resultado = dialogo.showAndWait();

        if (resultado.isEmpty() || resultado.get() != crear) {
            return;
        }

        try {
            String correoValor = correo.getText().trim();
            if (correoValor.isEmpty()) {
                throw new IllegalArgumentException("El correo del cliente es obligatorio.");
            }

            Integer telefonoValor = parsearTelefono(telefono.getText());
            Cliente nuevo = new Cliente(
                    nombre.getText().trim(),
                    telefonoValor,
                    correoValor,
                    direccion.getText().trim(),
                    rut.getText().trim()
            );

            long idCliente = clienteDAO.registrarCliente(nuevo, sesion);
            mostrarAlerta(Alert.AlertType.INFORMATION, "Cliente creado",
                    "El cliente se registró correctamente con ID " + idCliente + ".");
            cargarClientes();

        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos inválidos", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al registrar",
                    "No se pudo registrar el cliente.");
            e.printStackTrace();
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

    private void mostrarVehiculosCliente() {
        Cliente cliente = tvClientes.getSelectionModel().getSelectedItem();

        if (cliente == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Cliente no seleccionado",
                    "Selecciona un cliente para ver sus vehículos.");
            return;
        }

        List<Automovil> automoviles = cliente.getAutomoviles();

        if (automoviles == null || automoviles.isEmpty()) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Sin vehículos",
                    "El cliente " + cliente.getNombre() + " no tiene vehículos registrados.");
            return;
        }

        TableView<Automovil> tabla = new TableView<>();
        tabla.getItems().setAll(automoviles);
        tabla.setPrefSize(640, 320);

        TableColumn<Automovil, String> colPatente = new TableColumn<>("Patente");
        colPatente.setCellValueFactory(new PropertyValueFactory<>("patente"));

        TableColumn<Automovil, String> colMarca = new TableColumn<>("Marca");
        colMarca.setCellValueFactory(new PropertyValueFactory<>("nombreMarca"));

        TableColumn<Automovil, String> colModelo = new TableColumn<>("Modelo");
        colModelo.setCellValueFactory(new PropertyValueFactory<>("nombreModelo"));

        TableColumn<Automovil, String> colAnio = new TableColumn<>("Año");
        colAnio.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                dato.getValue().getAnioFabricacion() == null
                        ? "—" : dato.getValue().getAnioFabricacion().toString()));

        TableColumn<Automovil, Integer> colKilometraje = new TableColumn<>("Kilometraje");
        colKilometraje.setCellValueFactory(new PropertyValueFactory<>("kilometraje"));

        TableColumn<Automovil, String> colTipo = new TableColumn<>("Tipo");
        colTipo.setCellValueFactory(dato -> new ReadOnlyStringWrapper(
                dato.getValue().isEsAutomovil() ? "Automóvil" : "Otro"));

        tabla.getColumns().add(colPatente);
        tabla.getColumns().add(colMarca);
        tabla.getColumns().add(colModelo);
        tabla.getColumns().add(colAnio);
        tabla.getColumns().add(colKilometraje);
        tabla.getColumns().add(colTipo);

        VBox contenido = new VBox(8, new Label("Cliente: " + cliente.getNombre()), tabla);

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Vehículos del Cliente");
        dialogo.setHeaderText("Vehículos asociados a " + cliente.getNombre());
        dialogo.initOwner(tvClientes.getScene().getWindow());
        dialogo.getDialogPane().setContent(contenido);
        dialogo.getDialogPane().getButtonTypes().add(
                new ButtonType("Cerrar", ButtonBar.ButtonData.CANCEL_CLOSE));
        dialogo.showAndWait();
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
}
