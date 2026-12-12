package model.mainmodels;

public class Modelo {

    private long idModelo;
    private String nombreModelo;
    private String descripcion;
    private long idMarca;
    private boolean esAutomovil;

    public Modelo() {
    }

    public Modelo(long idModelo, String nombreModelo, String descripcion,
                  long idMarca, boolean esAutomovil) {
        this.idModelo = idModelo;
        this.nombreModelo = nombreModelo;
        this.descripcion = descripcion;
        this.idMarca = idMarca;
        this.esAutomovil = esAutomovil;
    }

    public long getIdModelo() { return idModelo; }
    public String getNombreModelo() { return nombreModelo; }
    public String getDescripcion() { return descripcion; }
    public long getIdMarca() { return idMarca; }
    public boolean isEsAutomovil() { return esAutomovil; }

    public void setIdModelo(long idModelo) { this.idModelo = idModelo; }
    public void setNombreModelo(String nombreModelo) { this.nombreModelo = nombreModelo; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setIdMarca(long idMarca) { this.idMarca = idMarca; }
    public void setEsAutomovil(boolean esAutomovil) { this.esAutomovil = esAutomovil; }

    @Override
    public String toString() {
        return nombreModelo;
    }
}
