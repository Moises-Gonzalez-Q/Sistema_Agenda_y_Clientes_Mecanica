package model.mainmodels;

public class Marca {

    private long idMarca;
    private String nombreMarca;
    private String descripcion;
    private long idTipoMarca;

    public Marca() {
    }

    public Marca(long idMarca, String nombreMarca, String descripcion, long idTipoMarca) {
        this.idMarca = idMarca;
        this.nombreMarca = nombreMarca;
        this.descripcion = descripcion;
        this.idTipoMarca = idTipoMarca;
    }

    public long getIdMarca() { return idMarca; }
    public String getNombreMarca() { return nombreMarca; }
    public String getDescripcion() { return descripcion; }
    public long getIdTipoMarca() { return idTipoMarca; }

    public void setIdMarca(long idMarca) { this.idMarca = idMarca; }
    public void setNombreMarca(String nombreMarca) { this.nombreMarca = nombreMarca; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setIdTipoMarca(long idTipoMarca) { this.idTipoMarca = idTipoMarca; }

    @Override
    public String toString() {
        return nombreMarca;
    }
}
