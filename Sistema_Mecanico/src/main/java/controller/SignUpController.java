package controller;

import dao.SignUpJdbcDAO;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.Stage;
import model.signup.EmpresaSignUp;
import model.signup.UsuarioSignUp;

public class SignUpController {

    @FXML
    private TextField tfNombreEmpresa;

    @FXML
    private TextField tfRazonSocial;

    @FXML
    private TextField tfCorreoEmpresa;

    @FXML
    private TextField tfNombreUsuario;

    @FXML
    private PasswordField pfContrasena;

    @FXML
    private TextField tfCorreoAdministrador;

    @FXML
    private Button btnMostrarContrasena;

    @FXML
    private Button btnCancelar;

    @FXML
    private Button btnCrearEmpresaUsuario;

    @FXML
    private HBox hbContrasena;

    private final SignUpJdbcDAO signUpJdbcDAO = new SignUpJdbcDAO();

    private Runnable alRegistroExitoso;

    private TextField tfContrasenaVisible;
    private boolean contrasenaVisible = false;

    public void setAlRegistroExitoso(Runnable alRegistroExitoso) {
        this.alRegistroExitoso = alRegistroExitoso;
    }

    @FXML
    private void initialize() {
        btnCrearEmpresaUsuario.setOnAction(this::crearEmpresaUsuario);
        btnCancelar.setOnAction(this::cancelar);
        btnMostrarContrasena.setOnAction(this::alternarContrasena);
    }

    private void crearEmpresaUsuario(ActionEvent event) {
        String nombreEmpresa = tfNombreEmpresa.getText().trim();
        String razonSocial = tfRazonSocial.getText().trim();
        String correoEmpresa = tfCorreoEmpresa.getText().trim();
        String nombreUsuario = tfNombreUsuario.getText().trim();
        String correoUsuario = tfCorreoAdministrador.getText().trim();
        String contrasena = obtenerContrasena();

        if (nombreEmpresa.isEmpty() || razonSocial.isEmpty() || correoEmpresa.isEmpty()
                || nombreUsuario.isEmpty() || correoUsuario.isEmpty() || contrasena.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos incompletos",
                    "Debes completar todos los campos.");
            return;
        }

        if (!esCorreoValido(correoEmpresa) || !esCorreoValido(correoUsuario)) {
            mostrarAlerta(Alert.AlertType.WARNING, "Correo inválido",
                    "Ingresa correos con un formato válido.");
            return;
        }

        if (contrasena.length() < 8) {
            mostrarAlerta(Alert.AlertType.WARNING, "Contraseña inválida",
                    "La contraseña debe tener al menos 8 caracteres.");
            return;
        }

        EmpresaSignUp empresa = new EmpresaSignUp(nombreEmpresa, razonSocial, correoEmpresa);
        UsuarioSignUp usuario = new UsuarioSignUp(nombreUsuario, contrasena, correoUsuario);

        try {
            if (!signUpJdbcDAO.validarDisponibilidadEmpresa(empresa)) {
                mostrarAlerta(Alert.AlertType.WARNING, "Empresa no disponible",
                        "Ya existe una empresa con ese nombre.");
                return;
            }

            boolean registrado = signUpJdbcDAO.RegistrarEmpresaUsuario(empresa, usuario);

            if (registrado) {
                mostrarAlerta(Alert.AlertType.INFORMATION, "Registro exitoso",
                        "La empresa y el usuario fueron creados. La empresa queda pendiente de aprobación.");
                limpiarCampos();

                if (alRegistroExitoso != null) {
                    alRegistroExitoso.run();
                }
            } else {
                mostrarAlerta(Alert.AlertType.ERROR, "No se pudo registrar",
                        "No se pudo crear la empresa y el usuario.");
            }

        } catch (IllegalArgumentException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Contraseña inválida", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error de registro",
                    "No se pudo registrar la empresa y el usuario. Intenta nuevamente.");
            e.printStackTrace();
        }
    }

    private void cancelar(ActionEvent event) {
        Stage stage = (Stage) btnCancelar.getScene().getWindow();
        stage.close();
    }

    private void alternarContrasena(ActionEvent event) {
        if (!contrasenaVisible) {
            tfContrasenaVisible = new TextField(pfContrasena.getText());
            tfContrasenaVisible.setPromptText(pfContrasena.getPromptText());
            tfContrasenaVisible.setMaxWidth(Double.MAX_VALUE);
            tfContrasenaVisible.setMaxHeight(Double.MAX_VALUE);
            HBox.setHgrow(tfContrasenaVisible, Priority.ALWAYS);

            hbContrasena.getChildren().set(0, tfContrasenaVisible);
            btnMostrarContrasena.setText("Ocultar contraseña");
            contrasenaVisible = true;
        } else {
            pfContrasena.setText(tfContrasenaVisible.getText());
            hbContrasena.getChildren().set(0, pfContrasena);
            btnMostrarContrasena.setText("Mostrar contraseña");
            contrasenaVisible = false;
        }
    }

    private String obtenerContrasena() {
        return contrasenaVisible ? tfContrasenaVisible.getText() : pfContrasena.getText();
    }

    private boolean esCorreoValido(String correo) {
        return correo.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }

    private void limpiarCampos() {
        tfNombreEmpresa.clear();
        tfRazonSocial.clear();
        tfCorreoEmpresa.clear();
        tfNombreUsuario.clear();
        tfCorreoAdministrador.clear();
        pfContrasena.clear();
        if (tfContrasenaVisible != null) {
            tfContrasenaVisible.clear();
        }
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
