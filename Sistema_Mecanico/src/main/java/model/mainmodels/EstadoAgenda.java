package model.mainmodels;

/**
 * Estado de una cita de agenda (tabla {@code estado}).
 *
 * <p>El catálogo de estados es global y sus valores se leen de la base de
 * datos; no se fijan en el código. La tabla {@code agenda} referencia este
 * catálogo mediante {@code id_estado}.</p>
 */
public class EstadoAgenda {

    private long idEstado;
    private String nombreEstado;
    private String descripcion;

    public EstadoAgenda() {
    }

    public EstadoAgenda(long idEstado, String nombreEstado, String descripcion) {
        this.idEstado = idEstado;
        this.nombreEstado = nombreEstado;
        this.descripcion = descripcion;
    }

    public long getIdEstado() { return idEstado; }
    public String getNombreEstado() { return nombreEstado; }
    public String getDescripcion() { return descripcion; }

    public void setIdEstado(long idEstado) { this.idEstado = idEstado; }
    public void setNombreEstado(String nombreEstado) { this.nombreEstado = nombreEstado; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public void validar() {
        if (nombreEstado == null || nombreEstado.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del estado es obligatorio.");
        }
        if (nombreEstado.length() > 50) {
            throw new IllegalArgumentException(
                    "El nombre del estado supera los 50 caracteres.");
        }
    }

    @Override
    public String toString() {
        return nombreEstado == null ? "" : nombreEstado;
    }
}
