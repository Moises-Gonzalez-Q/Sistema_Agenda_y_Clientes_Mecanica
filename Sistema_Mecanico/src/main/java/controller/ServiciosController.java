package controller;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Controller de la vista de Servicios.
 *
 * <p>Esta entrega es una maqueta visual: los datos de demostración viven
 * aislados en {@link #cargarDatosDemo()} y las acciones que escribirán en la
 * base de datos muestran un aviso de "Acción pendiente". Al implementar el
 * módulo, esos datos se reemplazan por un ServicioJdbcDAO y se aplica la regla
 * de refresco desde la BD.</p>
 */
public class ServiciosController {

    private static final String TITULO_PENDIENTE = "Acción pendiente";
    private static final String MENSAJE_PENDIENTE =
            "Esta acción se habilitará cuando la vista se conecte con la base de datos.";

    private final ObservableList<ServicioDemo> servicios = FXCollections.observableArrayList();
    private final ObservableList<OrdenDemo> ordenes = FXCollections.observableArrayList();
    private final Map<String, Button> botonesCategoria = new LinkedHashMap<>();

    private FilteredList<ServicioDemo> serviciosFiltrados;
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
    private TableView<ServicioDemo> tvServicios;

    @FXML
    private TableColumn<ServicioDemo, String> colCodigo;

    @FXML
    private TableColumn<ServicioDemo, String> colNombreServicio;

    @FXML
    private TableColumn<ServicioDemo, String> colCategoria;

    @FXML
    private TableColumn<ServicioDemo, String> colTiempo;

    @FXML
    private TableColumn<ServicioDemo, String> colPrecio;

    @FXML
    private TableColumn<ServicioDemo, String> colRepuestos;

    @FXML
    private TableColumn<ServicioDemo, String> colEstado;

    @FXML
    private TableColumn<ServicioDemo, Void> colAccionesServicio;

    @FXML
    private TableView<OrdenDemo> tvOrdenes;

    @FXML
    private TableColumn<OrdenDemo, String> colOrden;

    @FXML
    private TableColumn<OrdenDemo, String> colVehiculoOrden;

    @FXML
    private TableColumn<OrdenDemo, String> colServicioOrden;

    @FXML
    private TableColumn<OrdenDemo, String> colTecnico;

    @FXML
    private TableColumn<OrdenDemo, Integer> colProgreso;

    @FXML
    private TableColumn<OrdenDemo, String> colCosto;

    @FXML
    private TableColumn<OrdenDemo, String> colPrioridad;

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
        cargarDatosDemo();
        configurarTablas();
        configurarFiltros();
        configurarAcciones();
        configurarFormulario();
    }

    private void cargarDatosDemo() {
        servicios.setAll(
                new ServicioDemo("112051", "Mantenimiento", "Mantenimiento",
                        "4 horas", "$270.00", "Sí", "Activo"),
                new ServicioDemo("112004", "Mecánica General", "Mecánica General",
                        "2 horas", "$350.00", "Sí", "Activo"),
                new ServicioDemo("112057", "Electricidad", "Electricidad",
                        "19 horas", "$350.00", "Sí", "Descontinuado"),
                new ServicioDemo("112058", "Frenos y Suspensión", "Frenos y Suspensión",
                        "2 horas", "$250.00", "Sí", "Activo"),
                new ServicioDemo("112019", "Chapa y Pintura", "Chapa y Pintura",
                        "12 horas", "$300.00", "Sí", "Descontinuado"),
                new ServicioDemo("112020", "Diagnóstico Computarizado", "Diagnóstico Computarizado",
                        "2 horas", "$1000.00", "Sí", "Descontinuado")
        );

        ordenes.setAll(
                new OrdenDemo("11001", "Toyota Axon 500", "Mantenimiento",
                        "Joromy Martin", 45, "$1,800.00", "Alta"),
                new OrdenDemo("11002", "Honda DXE15", "Mecánica General",
                        "Dominico Castan", 80, "$1,500.00", "Media"),
                new OrdenDemo("11003", "Casada R7850", "Diagnóstico Computarizado",
                        "Luig Eup Wera", 30, "$1,700.00", "Alta"),
                new OrdenDemo("11004", "Honda SHP-810 MP", "Chapa y Pintura",
                        "Jane Harclen", 75, "$1,200.00", "Media"),
                new OrdenDemo("11005", "Monda EH615", "Electricidad",
                        "John Seiker", 10, "$860.00", "Media")
        );
    }

    private void configurarTablas() {
        tvServicios.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tvOrdenes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        serviciosFiltrados = new FilteredList<>(servicios, servicio -> true);
        tvServicios.setItems(serviciosFiltrados);
        tvOrdenes.setItems(ordenes);

        colCodigo.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().codigo()));
        colNombreServicio.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().nombre()));
        colCategoria.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().categoria()));
        colTiempo.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().tiempo()));
        colPrecio.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().precio()));
        colRepuestos.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().repuestos()));

        colEstado.setCellFactory(columna -> crearCeldaEstado());
        colAccionesServicio.setCellFactory(columna -> crearCeldaAcciones());

        colOrden.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().orden()));
        colVehiculoOrden.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().vehiculo()));
        colServicioOrden.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().servicio()));
        colTecnico.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().tecnico()));
        colProgreso.setCellValueFactory(dato ->
                new ReadOnlyObjectWrapper<>(dato.getValue().progreso()));
        colCosto.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().costo()));
        colPrioridad.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(dato.getValue().prioridad()));

        colProgreso.setCellFactory(columna -> crearCeldaProgreso());
        colPrioridad.setCellFactory(columna -> crearCeldaPrioridad());
    }

    private TableCell<ServicioDemo, String> crearCeldaEstado() {
        return new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String estado, boolean vacia) {
                super.updateItem(estado, vacia);
                if (vacia || estado == null) {
                    setGraphic(null);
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

    private TableCell<ServicioDemo, Void> crearCeldaAcciones() {
        return new TableCell<>() {
            private final Button editar = crearBotonAccion("Editar", "accion-link");
            private final Button detalle = crearBotonAccion("Detalle", "accion-link");
            private final Button eliminar = crearBotonAccion("Eliminar", "accion-link", "accion-peligro");
            private final HBox caja = new HBox(4.0, editar, detalle, eliminar);

            {
                caja.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(Void item, boolean vacia) {
                super.updateItem(item, vacia);
                if (vacia || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    return;
                }

                ServicioDemo servicio = getTableRow().getItem();
                editar.setOnAction(evento ->
                        mostrarPendiente("Editar el servicio " + servicio.codigo() + "."));
                detalle.setOnAction(evento -> mostrarDetalle(servicio));
                eliminar.setOnAction(evento ->
                        mostrarPendiente("Eliminar el servicio " + servicio.codigo() + "."));

                setGraphic(caja);
                setText(null);
            }
        };
    }

    private TableCell<OrdenDemo, Integer> crearCeldaProgreso() {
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
                    return;
                }
                barra.setProgress(avance / 100.0);
                etiqueta.setText(avance + "%");
                setGraphic(caja);
            }
        };
    }

    private TableCell<OrdenDemo, String> crearCeldaPrioridad() {
        return new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String prioridad, boolean vacia) {
                super.updateItem(prioridad, vacia);
                if (vacia || prioridad == null) {
                    setGraphic(null);
                    return;
                }
                badge.setText(prioridad);
                badge.getStyleClass().setAll("badge", estiloPrioridad(prioridad));
                setGraphic(badge);
                setText(null);
            }
        };
    }

    private String estiloPrioridad(String prioridad) {
        return switch (prioridad) {
            case "Alta" -> "badge-alta";
            case "Media" -> "badge-media";
            default -> "badge-baja";
        };
    }

    private Button crearBotonAccion(String texto, String... estilos) {
        Button boton = new Button(texto);
        boton.getStyleClass().addAll(estilos);
        boton.setFocusTraversable(false);
        return boton;
    }

    private void configurarFiltros() {
        botonesCategoria.put("Mantenimiento", btnCatMantenimiento);
        botonesCategoria.put("Mecánica General", btnCatMecanica);
        botonesCategoria.put("Electricidad", btnCatElectricidad);
        botonesCategoria.put("Frenos y Suspensión", btnCatFrenos);
        botonesCategoria.put("Chapa y Pintura", btnCatChapa);
        botonesCategoria.put("Diagnóstico Computarizado", btnCatDiagnostico);

        botonesCategoria.forEach((categoria, boton) ->
                boton.setOnAction(evento -> alternarCategoria(categoria)));

        tfBuscar.textProperty().addListener((observable, anterior, actual) -> aplicarFiltro());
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
        String texto = tfBuscar.getText() == null
                ? ""
                : tfBuscar.getText().trim().toLowerCase(Locale.ROOT);

        serviciosFiltrados.setPredicate(servicio -> {
            if (categoriaActiva != null && !categoriaActiva.equals(servicio.categoria())) {
                return false;
            }
            if (texto.isEmpty()) {
                return true;
            }
            return servicio.codigo().toLowerCase(Locale.ROOT).contains(texto)
                    || servicio.nombre().toLowerCase(Locale.ROOT).contains(texto)
                    || servicio.categoria().toLowerCase(Locale.ROOT).contains(texto)
                    || servicio.estado().toLowerCase(Locale.ROOT).contains(texto);
        });
    }

    private void configurarAcciones() {
        btnNuevoServicio.setOnAction(evento ->
                mostrarPendiente("Crear un nuevo servicio."));
        btnNuevaOrden.setOnAction(evento ->
                mostrarPendiente("Crear una nueva orden de trabajo."));
        btnCategorias.setOnAction(evento ->
                mostrarPendiente("Administrar las categorías de servicios."));
        btnGuardarServicio.setOnAction(evento ->
                mostrarPendiente("Guardar el servicio del formulario."));
    }

    private void configurarFormulario() {
        cbCategoriaServicio.setItems(FXCollections.observableArrayList(
                "Mantenimiento",
                "Mecánica General",
                "Electricidad",
                "Frenos y Suspensión",
                "Chapa y Pintura",
                "Diagnóstico Computarizado"
        ));
    }

    private void mostrarDetalle(ServicioDemo servicio) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle("Detalle del servicio");
        alerta.setHeaderText(servicio.codigo() + " · " + servicio.nombre());
        alerta.setContentText("Categoría: " + servicio.categoria()
                + "\nTiempo estimado: " + servicio.tiempo()
                + "\nPrecio mano de obra: " + servicio.precio()
                + "\nRepuestos incluidos: " + servicio.repuestos()
                + "\nEstado: " + servicio.estado());
        alerta.showAndWait();
    }

    private void mostrarPendiente(String detalle) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle(TITULO_PENDIENTE);
        alerta.setHeaderText(TITULO_PENDIENTE);
        alerta.setContentText(detalle + "\n\n" + MENSAJE_PENDIENTE);
        alerta.showAndWait();
    }

    private record ServicioDemo(String codigo, String nombre, String categoria,
                                String tiempo, String precio, String repuestos,
                                String estado) {
    }

    private record OrdenDemo(String orden, String vehiculo, String servicio,
                             String tecnico, int progreso, String costo,
                             String prioridad) {
    }
}
