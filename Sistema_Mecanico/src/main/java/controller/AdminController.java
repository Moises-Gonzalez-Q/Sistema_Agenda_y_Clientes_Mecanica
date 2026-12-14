package controller;

import dao.AdminJdbcDAO;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.mainmodels.RolUsuario;
import model.mainmodels.Usuario;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Controller de la vista de Administración.
 *
 * <p>La tabla de usuarios ya se alimenta desde {@link AdminJdbcDAO} con los
 * campos reales de la tabla {@code usuario}: nombre_usuario, correo, rol,
 * creado_en y activo. Las acciones de alta, edición, restablecimiento y baja
 * quedan pendientes de la siguiente etapa.</p>
 */
public class AdminController {

    private static final DateTimeFormatter FORMATO_FECHA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String TITULO_PENDIENTE = "Acción pendiente";
    private static final String MENSAJE_PENDIENTE =
            "La tabla ya está conectada a la base de datos. Las acciones de "
                    + "alta, edición, restablecimiento y baja se habilitarán en "
                    + "la siguiente etapa.";

    private final AdminJdbcDAO adminDAO = new AdminJdbcDAO();
    private final ObservableList<Usuario> usuarios = FXCollections.observableArrayList();

    @FXML
    private TableView<Usuario> tvUsuarios;

    @FXML
    private TableColumn<Usuario, String> colUsuario;

    @FXML
    private TableColumn<Usuario, String> colCorreo;

    @FXML
    private TableColumn<Usuario, String> colRol;

    @FXML
    private TableColumn<Usuario, String> colCreado;

    @FXML
    private TableColumn<Usuario, String> colEstado;

    @FXML
    private Button btnAgregarUsuario;

    @FXML
    private Button btnEditarUsuario;

    @FXML
    private Button btnRestablecerContrasena;

    @FXML
    private Button btnDarDeBaja;

    @FXML
    private void initialize() {
        configurarTabla();
        configurarAcciones();
        cargarUsuarios();
    }

    private void configurarTabla() {
        colUsuario.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(
                        valorOTexto(dato.getValue().getNombreUsuario(), "—")));
        colCorreo.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(
                        valorOTexto(dato.getValue().getCorreo(), "—")));
        colRol.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(
                        formatearRol(dato.getValue().getRol())));
        colCreado.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(
                        formatearFecha(dato.getValue().getCreadoEn())));
        colEstado.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(
                        dato.getValue().isActivo() ? "Activo" : "Inactivo"));

        tvUsuarios.setItems(usuarios);
    }

    private void configurarAcciones() {
        btnAgregarUsuario.setOnAction(evento ->
                mostrarPendiente("Crear un nuevo usuario del sistema."));
        btnEditarUsuario.setOnAction(evento ->
                mostrarPendiente("Editar el usuario seleccionado."));
        btnRestablecerContrasena.setOnAction(evento ->
                mostrarPendiente("Restablecer la contraseña del usuario seleccionado."));
        btnDarDeBaja.setOnAction(evento ->
                mostrarPendiente("Dar de baja al usuario seleccionado."));
    }

    private void cargarUsuarios() {
        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            usuarios.clear();
            mostrarAlerta(Alert.AlertType.WARNING, "Sesión requerida",
                    "No hay una sesión activa. Inicia sesión nuevamente.");
            return;
        }

        try {
            usuarios.setAll(adminDAO.listarUsuarios(sesion.getIdEmpresa()));
        } catch (RuntimeException e) {
            usuarios.clear();
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar usuarios",
                    "No se pudieron cargar los usuarios de la empresa.");
            e.printStackTrace();
        }
    }

    private static String formatearRol(String rol) {
        String normalizado = RolUsuario.normalizar(rol);
        if (normalizado == null) {
            return "—";
        }

        return switch (normalizado) {
            case RolUsuario.ADMIN -> "Administrador";
            case RolUsuario.OPERADOR -> "Operador";
            default -> capitalizar(normalizado);
        };
    }

    private static String formatearFecha(OffsetDateTime fecha) {
        return fecha == null ? "—" : FORMATO_FECHA_HORA.format(fecha);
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

    private void mostrarPendiente(String detalle) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle(TITULO_PENDIENTE);
        alerta.setHeaderText(TITULO_PENDIENTE);
        alerta.setContentText(detalle + "\n\n" + MENSAJE_PENDIENTE);
        alerta.showAndWait();
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
