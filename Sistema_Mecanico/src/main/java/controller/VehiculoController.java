package controller;

import dao.VehiculoJdbcDAO;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.mainmodels.Automovil;

public class VehiculoController {

    private final VehiculoJdbcDAO vehiculoDAO = new VehiculoJdbcDAO();
    private final ObservableList<Automovil> vehiculos = FXCollections.observableArrayList();
    private FilteredList<Automovil> vehiculosFiltrados;

    @FXML
    private TextField tfBuscarVehiculo;

    @FXML
    private Button btnRegistrarVehiculo;

    @FXML
    private Button btnHistorialTecnico;

    @FXML
    private Button btnImprimirFicha;

    @FXML
    private Label lblTotalVehiculos;

    @FXML
    private Label lblEnTaller;

    @FXML
    private Label lblListosEntrega;

    @FXML
    private Label lblEnEspera;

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
    private TableColumn<Automovil, String> colColor;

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
    private Label lblFichaVin;

    @FXML
    private Label lblFichaMotor;

    @FXML
    private Label lblFichaChasis;

    @FXML
    private Label lblFichaSeguro;

    @FXML
    private Label lblFichaFechaCompra;

    @FXML
    private Label lblFichaUltimoServicio;

    @FXML
    private Button btnVerOrdenTrabajo;

    @FXML
    private Button btnRegistrarDiagnostico;

    @FXML
    private Button btnEditarDatos;

    @FXML
    public void initialize() {
        configurarColumnas();
        configurarTabla();
        configurarAcciones();
        cargarVehiculos();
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

        colColor.setCellValueFactory(new PropertyValueFactory<>("color"));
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
        btnRegistrarVehiculo.setOnAction(event -> accionPendiente("Registrar Vehículo"));
        btnHistorialTecnico.setOnAction(event -> accionPendiente("Historial Técnico"));
        btnImprimirFicha.setOnAction(event -> accionPendiente("Imprimir Ficha"));

        btnVerOrdenTrabajo.setOnAction(event -> accionPendiente("Ver Orden de Trabajo"));
        btnRegistrarDiagnostico.setOnAction(event -> accionPendiente("Registrar Diagnóstico"));
        btnEditarDatos.setOnAction(event -> accionPendiente("Editar Datos"));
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
    }

    private boolean contiene(String valor, String busqueda) {
        return valor != null && valor.toLowerCase().contains(busqueda);
    }

    private void actualizarEstadisticas() {
        lblTotalVehiculos.setText(String.valueOf(vehiculos.size()));

        long enTaller = vehiculos.stream()
                .filter(vehiculo -> "en_taller".equalsIgnoreCase(vehiculo.getEstadoTaller()))
                .count();
        long listos = vehiculos.stream()
                .filter(vehiculo -> "listo".equalsIgnoreCase(vehiculo.getEstadoTaller()))
                .count();
        long enEspera = vehiculos.stream()
                .filter(vehiculo -> "en_espera".equalsIgnoreCase(vehiculo.getEstadoTaller()))
                .count();

        lblEnTaller.setText(String.valueOf(enTaller));
        lblListosEntrega.setText(String.valueOf(listos));
        lblEnEspera.setText(String.valueOf(enEspera));
    }

    private void mostrarFicha(Automovil automovil) {
        if (automovil == null) {
            lblFichaPatente.setText("—");
            lblFichaVin.setText("—");
            lblFichaMotor.setText("—");
            lblFichaChasis.setText("—");
            lblFichaSeguro.setText("—");
            lblFichaFechaCompra.setText("—");
            lblFichaUltimoServicio.setText("—");
            deshabilitarAccionesFicha();
            return;
        }

        lblFichaPatente.setText(automovil.getPatente());
        lblFichaVin.setText("—");
        lblFichaMotor.setText("—");
        lblFichaChasis.setText("—");
        lblFichaSeguro.setText("—");
        lblFichaFechaCompra.setText(automovil.getAnioFabricacion() == null
                ? "—" : String.valueOf(automovil.getAnioFabricacion().getYear()));
        lblFichaUltimoServicio.setText("—");
        habilitarAccionesFicha();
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
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
