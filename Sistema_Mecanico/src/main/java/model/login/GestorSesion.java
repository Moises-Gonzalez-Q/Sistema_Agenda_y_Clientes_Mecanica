package model.login;

public class GestorSesion {

    // Variable estática: vive en memoria mientras la aplicación esté abierta
    private static SesionUsuario sesionActual;

    // Constructor privado para evitar que alguien haga "new GestorSesion()"
    private GestorSesion() {
    }

    // Se llama una sola vez en LoginController cuando el login es exitoso
    public static void iniciarSesion(SesionUsuario sesion) {
        sesionActual = sesion;
    }

    // Se llama desde CUALQUIER controlador (MainStage, Suscripción, Clientes, etc.)
    public static SesionUsuario obtenerSesion() {
        return sesionActual;
    }

    // Útil para validar si hay alguien logueado antes de cargar vistas
    public static boolean haySesionActiva() {
        return sesionActual != null;
    }

    // Se llama si el usuario presiona "Cerrar Sesión"
    public static void cerrarSesion() {
        sesionActual = null;
    }

    /**
     * Refresca la sesión activa con el estado real que viene de la base de datos.
     * Si no hay sesión o el estado es nulo, no hace nada.
     */
    public static void refrescarSesion(EstadoEmpresaSesion estado) {
        if (sesionActual != null && estado != null) {
            sesionActual.refrescar(estado.getEstadoEmpresa(),
                    estado.getFechaUltimoPago(),
                    estado.getHoraUltimoPago());
        }
    }
}