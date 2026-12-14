package model.mainmodels;

/**
 * Motivo de una cita de agenda (tabla {@code motivo}).
 *
 * <p>El catálogo de motivos es global y sus valores se leen de la base de
 * datos. La tabla {@code agenda} referencia este catálogo mediante
 * {@code id_motivo}.</p>
 */
public class Motivo {

    private long idMotivo;
    private String nombreMotivo;
    private String descripcion;

    public Motivo() {
    }

    public Motivo(long idMotivo, String nombreMotivo, String descripcion) {
        this.idMotivo = idMotivo;
        this.nombreMotivo = nombreMotivo;
        this.descripcion = descripcion;
    }

    public long getIdMotivo() { return idMotivo; }
    public String getNombreMotivo() { return nombreMotivo; }
    public String getDescripcion() { return descripcion; }

    public void setIdMotivo(long idMotivo) { this.idMotivo = idMotivo; }
    public void setNombreMotivo(String nombreMotivo) { this.nombreMotivo = nombreMotivo; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public void validar() {
        if (nombreMotivo == null || nombreMotivo.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del motivo es obligatorio.");
        }
        if (nombreMotivo.length() > 100) {
            throw new IllegalArgumentException(
                    "El nombre del motivo supera los 100 caracteres.");
        }
    }

    @Override
    public String toString() {
        return nombreMotivo == null ? "" : nombreMotivo;
    }
}
