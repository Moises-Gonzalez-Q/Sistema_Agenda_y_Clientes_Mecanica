package model.mainmodels;

import java.util.List;

/**
 * Dominio de la prioridad de una orden de trabajo ({@code orden_trabajo.prioridad}).
 *
 * La columna es VARCHAR(10) sin CHECK en la base de datos; la aplicación
 * valida el valor contra esta lista antes de escribir.
 */
public final class PrioridadOrden {

    public static final String ALTA = "alta";
    public static final String MEDIA = "media";
    public static final String BAJA = "baja";

    public static final List<String> TODAS = List.of(ALTA, MEDIA, BAJA);

    private PrioridadOrden() {
    }

    public static boolean esValida(String prioridad) {
        if (prioridad == null || prioridad.isBlank()) {
            return true;
        }
        return TODAS.contains(prioridad.trim().toLowerCase());
    }
}
