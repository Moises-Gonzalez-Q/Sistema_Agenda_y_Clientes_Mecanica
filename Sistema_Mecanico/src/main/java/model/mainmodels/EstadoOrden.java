package model.mainmodels;

import java.util.List;

/**
 * Dominio del estado de una orden de trabajo ({@code orden_trabajo.estado}).
 *
 * La columna es VARCHAR(20) sin CHECK en la base de datos; la aplicación
 * valida el valor contra esta lista antes de escribir.
 */
public final class EstadoOrden {

    public static final String PENDIENTE = "pendiente";
    public static final String EN_PROCESO = "en_proceso";
    public static final String LISTO = "listo";
    public static final String ENTREGADO = "entregado";
    public static final String CANCELADO = "cancelado";

    public static final List<String> TODOS = List.of(
            PENDIENTE, EN_PROCESO, LISTO, ENTREGADO, CANCELADO);

    private EstadoOrden() {
    }

    public static boolean esValido(String estado) {
        if (estado == null || estado.isBlank()) {
            return true;
        }
        return TODOS.contains(estado.trim().toLowerCase());
    }
}
