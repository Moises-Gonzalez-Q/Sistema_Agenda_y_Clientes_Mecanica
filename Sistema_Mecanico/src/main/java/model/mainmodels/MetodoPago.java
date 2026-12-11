package model.mainmodels;

public class MetodoPago {

    private long idMetodoPago;
    private String nombreMetodo;
    private String descripcion;

    public MetodoPago() {
    }

    public long getIdMetodoPago() { return idMetodoPago; }
    public String getNombreMetodo() { return nombreMetodo; }
    public String getDescripcion() { return descripcion; }

    public void setIdMetodoPago(long idMetodoPago) { this.idMetodoPago = idMetodoPago; }
    public void setNombreMetodo(String nombreMetodo) { this.nombreMetodo = nombreMetodo; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    @Override
    public String toString() {
        return nombreMetodo;
    }
}
