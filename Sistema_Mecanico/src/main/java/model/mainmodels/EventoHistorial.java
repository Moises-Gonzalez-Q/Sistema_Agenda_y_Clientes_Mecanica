package model.mainmodels;

import java.time.OffsetDateTime;

/**
 * Suceso del historial de auditoría (tabla {@code evento_historial}).
 *
 * <p>La tabla es de solo lectura para la vista: se alimenta desde los DAOs de
 * cada módulo y no se actualiza ni se borra. Los campos
 * {@code nombreUsuario}, {@code nombreAccion} y {@code nivel} son de apoyo y se
 * completan con JOIN o con la deducción del nivel.</p>
 *
 */
public class EventoHistorial {

    private long idEventoHistorial;
    private long idEmpresa;
    private long idUsuario;
    private long idAccion;
    private String entidad;
    private long idEntidad;
    private String detalle;
    private OffsetDateTime fechaHora;

    // Datos de apoyo para la vista (solo lectura, se completan con JOIN).
    private String nombreUsuario;
    private String nombreAccion;
    private String nivel;

    public EventoHistorial() {
    }

    public long getIdEventoHistorial() { return idEventoHistorial; }
    public long getIdEmpresa() { return idEmpresa; }
    public long getIdUsuario() { return idUsuario; }
    public long getIdAccion() { return idAccion; }
    public String getEntidad() { return entidad; }
    public long getIdEntidad() { return idEntidad; }
    public String getDetalle() { return detalle; }
    public OffsetDateTime getFechaHora() { return fechaHora; }

    public String getNombreUsuario() { return nombreUsuario; }
    public String getNombreAccion() { return nombreAccion; }
    public String getNivel() { return nivel; }

    public void setIdEventoHistorial(long idEventoHistorial) {
        this.idEventoHistorial = idEventoHistorial;
    }
    public void setIdEmpresa(long idEmpresa) { this.idEmpresa = idEmpresa; }
    public void setIdUsuario(long idUsuario) { this.idUsuario = idUsuario; }
    public void setIdAccion(long idAccion) { this.idAccion = idAccion; }
    public void setEntidad(String entidad) { this.entidad = entidad; }
    public void setIdEntidad(long idEntidad) { this.idEntidad = idEntidad; }
    public void setDetalle(String detalle) { this.detalle = detalle; }
    public void setFechaHora(OffsetDateTime fechaHora) { this.fechaHora = fechaHora; }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }
    public void setNombreAccion(String nombreAccion) {
        this.nombreAccion = nombreAccion;
    }
    public void setNivel(String nivel) { this.nivel = nivel; }

    @Override
    public String toString() {
        return "Evento " + idEventoHistorial + " - " + (entidad == null ? "" : entidad);
    }
}
