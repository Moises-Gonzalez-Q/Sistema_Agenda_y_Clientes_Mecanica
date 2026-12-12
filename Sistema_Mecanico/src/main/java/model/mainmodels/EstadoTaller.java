package model.mainmodels;

import java.util.List;

public class EstadoTaller {

    public static final String EN_ESPERA = "en_espera";
    public static final String EN_TALLER = "en_taller";
    public static final String LISTO = "listo";
    public static final String ENTREGADO = "entregado";

    public static final List<String> TODOS = List.of(EN_ESPERA, EN_TALLER, LISTO, ENTREGADO);

    private EstadoTaller() {
    }

    public static boolean esValido(String estado) {
        return estado == null || estado.isBlank() || TODOS.contains(estado);
    }
}
