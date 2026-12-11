package model.login;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Estado real de una empresa leído desde la base de datos.
 *
 * Se usa para refrescar la sesión (SesionUsuario) después de que cambie
 * el estado de la empresa o la suscripción en la base de datos.
 */
public class EstadoEmpresaSesion {

    private final long idEmpresa;
    private final long estadoEmpresa;
    private final LocalDate fechaUltimoPago;
    private final OffsetDateTime horaUltimoPago;

    public EstadoEmpresaSesion(long idEmpresa, long estadoEmpresa,
                               LocalDate fechaUltimoPago, OffsetDateTime horaUltimoPago) {
        this.idEmpresa = idEmpresa;
        this.estadoEmpresa = estadoEmpresa;
        this.fechaUltimoPago = fechaUltimoPago;
        this.horaUltimoPago = horaUltimoPago;
    }

    public long getIdEmpresa() {
        return idEmpresa;
    }

    public long getEstadoEmpresa() {
        return estadoEmpresa;
    }

    public LocalDate getFechaUltimoPago() {
        return fechaUltimoPago;
    }

    public OffsetDateTime getHoraUltimoPago() {
        return horaUltimoPago;
    }
}
