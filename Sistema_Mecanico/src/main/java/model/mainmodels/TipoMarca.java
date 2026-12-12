package model.mainmodels;

public class TipoMarca {

    public static final String CODIGO_AUTOMOVIL = "AUTOMOVIL";
    public static final String CODIGO_MOTO = "MOTO";
    public static final String CODIGO_AMBOS = "AMBOS";

    private long idTipoMarca;
    private String codigo;
    private String nombreTipo;
    private String descripcion;

    public TipoMarca() {
    }

    public TipoMarca(long idTipoMarca, String codigo, String nombreTipo, String descripcion) {
        this.idTipoMarca = idTipoMarca;
        this.codigo = codigo;
        this.nombreTipo = nombreTipo;
        this.descripcion = descripcion;
    }

    public long getIdTipoMarca() { return idTipoMarca; }
    public String getCodigo() { return codigo; }
    public String getNombreTipo() { return nombreTipo; }
    public String getDescripcion() { return descripcion; }

    public void setIdTipoMarca(long idTipoMarca) { this.idTipoMarca = idTipoMarca; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public void setNombreTipo(String nombreTipo) { this.nombreTipo = nombreTipo; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    @Override
    public String toString() {
        return nombreTipo;
    }
}
