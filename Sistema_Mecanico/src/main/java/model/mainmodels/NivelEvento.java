package model.mainmodels;

import java.util.List;
import java.util.Locale;

/**
 * Niveles con los que la vista de historial clasifica los sucesos.
 *
 * <p>La tabla {@code evento_historial} no tiene una columna de nivel; el DAO
 * deduce el nivel a partir del nombre de la acción mientras no exista esa
 * columna. Estos valores son el contrato con la vista.</p>
 */
public final class NivelEvento {

    public static final String TODOS = "TODOS";
    public static final String INFO = "INFO";
    public static final String ADVERTENCIA = "ADVERTENCIA";
    public static final String ERROR = "ERROR";
    public static final String EXITO = "EXITO";

    public static final List<String> NIVELES = List.of(
            INFO, ADVERTENCIA, ERROR, EXITO);

    private NivelEvento() {
    }

    public static boolean esValido(String nivel) {
        if (nivel == null || nivel.isBlank() || TODOS.equalsIgnoreCase(nivel)) {
            return true;
        }
        return NIVELES.contains(nivel.trim().toUpperCase(Locale.ROOT));
    }

    /**
     * Devuelve el nivel normalizado o {@code null} cuando el filtro es
     * "TODOS"/vacío.
     */
    public static String normalizar(String nivel) {
        if (nivel == null || nivel.isBlank() || TODOS.equalsIgnoreCase(nivel)) {
            return null;
        }
        return nivel.trim().toUpperCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return INFO;
    }
}
