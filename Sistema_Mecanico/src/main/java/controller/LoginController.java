package controller;

import dao.LoginJdbcDAO;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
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
    void iniciarSesion(ActionEvent event) {

        String empresa = tfEmpresa.getText().trim();
        String usuario = tfUsuario.getText().trim();
        String password = tfContraseña.getText().trim();


        UsuarioLogin usuarioLogin = new UsuarioLogin(usuario,password,empresa);

        try
        {
            boolean esValido = loginJdbc.validarLogin(usuarioLogin);
            if (esValido) {
                lblMsgLogin.setStyle("-fx-text-fill: green;");
                lblMsgLogin.setText("Usuario Encontrado");
            } else {
                lblMsgLogin.setStyle("-fx-text-fill: red;");
                lblMsgLogin.setText("Usuario no valido");
            }

        } catch (RuntimeException e) {
            lblMsgLogin.setStyle("-fx-text-fill: red;");
            lblMsgLogin.setText("Error de conexión con la base de datos");
            e.printStackTrace();
        }


    }

}