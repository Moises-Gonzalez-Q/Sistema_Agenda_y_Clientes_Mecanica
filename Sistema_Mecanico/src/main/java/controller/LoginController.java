package controller;

import dao.LoginJdbcDAO;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.login.UsuarioLogin;

public class LoginController {

    @FXML
    private Button btnIngresar;

    @FXML
    private Label lblMsgLogin;

    @FXML
    private PasswordField tfContraseña;

    @FXML
    private TextField tfEmpresa;

    @FXML
    private TextField tfUsuario;

    private final LoginJdbcDAO loginJdbc = new LoginJdbcDAO();

    @FXML
    public void initialize() {
        tfContraseña.textProperty().addListener((obs, textoAnterior, textoNuevo) -> {
        if (textoNuevo == null || textoNuevo.isEmpty()) {
            tfContraseña.getStyleClass().remove("con-texto");
        } else if (!tfContraseña.getStyleClass().contains("con-texto")) {
            tfContraseña.getStyleClass().add("con-texto");
        }
    });
    }

    @FXML
    void iniciarSesion(ActionEvent event) {

        String empresa = tfEmpresa.getText().trim();
        String usuario = tfUsuario.getText().trim();
        String password = tfContraseña.getText();

        UsuarioLogin usuarioLogin = new UsuarioLogin(usuario, password, empresa);

        try {
            SesionUsuario sesion = loginJdbc.validarLogin(usuarioLogin);

            if (sesion == null) {
                lblMsgLogin.setStyle("-fx-text-fill: red;");
                lblMsgLogin.setText("Usuario o contraseña incorrectos");
                return;
            }

            if (!sesion.tieneAccesoAlSistema()) {
                lblMsgLogin.setStyle("-fx-text-fill: #b76e00;");
                lblMsgLogin.setText("La empresa no está activa para ingresar.");
                return;
            }

            GestorSesion.iniciarSesion(sesion);
            Navegacion.irAlMain((Stage) btnIngresar.getScene().getWindow());

        } catch (RuntimeException e) {
            lblMsgLogin.setStyle("-fx-text-fill: red;");
            lblMsgLogin.setText("Error de conexión con la base de datos");
            e.printStackTrace();
        }
    }
}
