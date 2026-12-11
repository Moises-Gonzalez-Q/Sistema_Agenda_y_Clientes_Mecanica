package model.mainmodels;

public class EstadoSuscripcion {

    private long idEstado;
    private String nombreEstado;
    private String descripcion;

    public EstadoSuscripcion() {
    }

    public long getIdEstado() { return idEstado; }
    public String getNombreEstado() { return nombreEstado; }
    public String getDescripcion() { return descripcion; }

    public void setIdEstado(long idEstado) { this.idEstado = idEstado; }
    public void setNombreEstado(String nombreEstado) { this.nombreEstado = nombreEstado; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public boolean esActiva() {
        if (nombreEstado == null) return false;
        String normalizado = nombreEstado.trim().toLowerCase();
        return normalizado.contains("activ") || normalizado.contains("vigente");
    }

    @Override
    public String toString() {
        return nombreEstado;
    }
}
