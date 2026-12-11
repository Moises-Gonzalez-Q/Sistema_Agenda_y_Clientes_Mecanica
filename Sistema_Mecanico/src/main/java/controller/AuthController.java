package controller;

import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import java.io.IOException;

public class AuthController {

    @FXML private AnchorPane anchorCentral;
    @FXML private Pane contenedorRegistro;
    @FXML private Pane contenedorLogin;
    @FXML private VBox vboxLateral;
    @FXML private Label lblMensaje;
    @FXML private Button btnCambiarVista;

    private boolean mostrandoRegistro = false;
    private static final double DESPLAZAMIENTO = 800.0; // ancho del área de vistas (980 - 180)

    @FXML
    public void initialize() {
        // 1. Recorte (Clip) para que nada se vea fuera del área de 980x620 al deslizarse
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(anchorCentral.widthProperty());
        clip.heightProperty().bind(anchorCentral.heightProperty());
        anchorCentral.setClip(clip);

        // 2. Cargar tus vistas FXML dentro de cada contenedor (si las tienes en archivos separados)
        cargarVista("/view/ui-login.fxml", contenedorLogin);
        cargarVista("/view/ui-signup.fxml", contenedorRegistro);

        // Asegurar que el panel lateral siempre quede por encima
        vboxLateral.toFront();
    }

    @FXML
    private void alternarVista() {
        btnCambiarVista.setDisable(true); // Evita doble clic durante la animación
        Duration duracion = Duration.millis(400);

        if (!mostrandoRegistro) {
            // Preparar vista de registro antes de entrar
            contenedorRegistro.setVisible(true);

            ParallelTransition animacion = crearDesplazamiento(DESPLAZAMIENTO, duracion);
            animacion.setOnFinished(e -> {
                contenedorLogin.setVisible(false); // Ocultar login al salir de pantalla
                lblMensaje.setText("¿Ya tienes una cuenta?");
                btnCambiarVista.setText("Iniciar sesión");
                mostrandoRegistro = true;
                btnCambiarVista.setDisable(false);
            });
            animacion.play();

        } else {
            // Preparar vista de login antes de volver a entrar
            contenedorLogin.setVisible(true);

            ParallelTransition animacion = crearDesplazamiento(0, duracion);
            animacion.setOnFinished(e -> {
                contenedorRegistro.setVisible(false); // Ocultar registro al salir de pantalla
                lblMensaje.setText("¿Aún no tienes cuenta?");
                btnCambiarVista.setText("Regístrate");
                mostrandoRegistro = false;
                btnCambiarVista.setDisable(false);
            });
            animacion.play();
        }
    }

    private ParallelTransition crearDesplazamiento(double destinoX, Duration duracion) {
        TranslateTransition tLateral = new TranslateTransition(duracion, vboxLateral);
        tLateral.setToX(destinoX);

        TranslateTransition tLogin = new TranslateTransition(duracion, contenedorLogin);
        tLogin.setToX(destinoX);

        TranslateTransition tRegistro = new TranslateTransition(duracion, contenedorRegistro);
        tRegistro.setToX(destinoX);

        return new ParallelTransition(tLateral, tLogin, tRegistro);
    }

    private void cargarVista(String rutaFxml, Pane destino) {
        try {
            FXMLLoader cargador = new FXMLLoader(getClass().getResource(rutaFxml));
            Parent vista = cargador.load();
            destino.getChildren().setAll(vista);

            if (cargador.getController() instanceof SignUpController signUpController) {
                signUpController.setAlRegistroExitoso(this::volverAlLogin);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void volverAlLogin() {
        if (mostrandoRegistro) {
            alternarVista();
        }
    }
}
