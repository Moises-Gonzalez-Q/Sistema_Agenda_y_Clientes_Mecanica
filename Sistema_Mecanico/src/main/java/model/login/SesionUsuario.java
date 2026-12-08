package model.login;

public class SesionUsuario {

    private final long idUsuario;
    private final String nombreUsuario;
    private final long idEmpresa;
    private final String nombreEmpresa;
    private final long estadoEmpresa;

    public SesionUsuario(long idUsuario, String nombreUsuario, long idEmpresa,
                         String nombreEmpresa, long estadoEmpresa) {
        this.idUsuario = idUsuario;
        this.nombreUsuario = nombreUsuario;
        this.idEmpresa = idEmpresa;
        this.nombreEmpresa = nombreEmpresa;
        this.estadoEmpresa = estadoEmpresa;
    }

    public long getIdUsuario() {
        return idUsuario;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public long getIdEmpresa() {
        return idEmpresa;
    }

    public String getNombreEmpresa() {
        return nombreEmpresa;
    }

    public long getEstadoEmpresa() {
        return estadoEmpresa;
    }

    public boolean estaPendienteAprobacion() {
        return estadoEmpresa == 2L;
    }
}
