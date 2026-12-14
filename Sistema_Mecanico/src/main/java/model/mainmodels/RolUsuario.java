package model.mainmodels;

import java.util.List;
import java.util.Locale;

/**
 * Roles de usuario que maneja la aplicación.
 *
 * <p>La tabla {@code usuario} guarda el rol como texto libre; estos valores son
 * el contrato con la vista de administración y con el login.</p>
 */
public final class RolUsuario {

    public static final String ADMIN = "admin";
    public static final String OPERADOR = "operador";

    public static final List<String> TODOS = List.of(ADMIN, OPERADOR);

    private RolUsuario() {
    }

    public static boolean esValido(String rol) {
        return rol != null && TODOS.contains(rol.trim().toLowerCase(Locale.ROOT));
    }

    public static String normalizar(String rol) {
        return rol == null ? null : rol.trim().toLowerCase(Locale.ROOT);
    }
}
