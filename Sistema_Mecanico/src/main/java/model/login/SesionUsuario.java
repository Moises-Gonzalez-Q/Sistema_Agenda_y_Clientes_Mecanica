package model.login;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public class SesionUsuario {

    private final long idUsuario;
    private final String nombreUsuario;
    private final long idEmpresa;
    private final String nombreEmpresa;

    // No son final porque cambian cuando la empresa paga su suscripción
    private long estadoEmpresa;
    private LocalDate fechaUltimoPago;
    private OffsetDateTime horaUltimoPago;

    public SesionUsuario(long idUsuario, String nombreUsuario, long idEmpresa,
                         String nombreEmpresa, long estadoEmpresa,
                         LocalDate fechaUltimoPago, OffsetDateTime horaUltimoPago) {
        this.idUsuario = idUsuario;
        this.nombreUsuario = nombreUsuario;
        this.idEmpresa = idEmpresa;
        this.nombreEmpresa = nombreEmpresa;
        this.estadoEmpresa = estadoEmpresa;
        this.fechaUltimoPago = fechaUltimoPago;
        this.horaUltimoPago = horaUltimoPago;
    }

    public long getIdUsuario() { return idUsuario; }
    public String getNombreUsuario() { return nombreUsuario; }
    public long getIdEmpresa() { return idEmpresa; }
    public String getNombreEmpresa() { return nombreEmpresa; }
    public long getEstadoEmpresa() { return estadoEmpresa; }
    public LocalDate getFechaUltimoPago() { return fechaUltimoPago; }
    public OffsetDateTime getHoraUltimoPago() { return horaUltimoPago; }

    /**
     * Las empresas con un estado configurado en el catálogo pueden ingresar.
     * El catálogo {@code estado_empresa} es la fuente de verdad; el valor 0
     * significa que la empresa no tiene estado asignado.
     */
    public boolean tieneAccesoAlSistema() {
        return this.estadoEmpresa > 0;
    }

    /**
     * Refresca los datos de la empresa con la información real de la base de datos.
     * Debe llamarse cada vez que cambie el estado de la empresa o su suscripción.
     */
    public void refrescar(long estadoEmpresa, LocalDate fechaUltimoPago,
                          OffsetDateTime horaUltimoPago) {
        this.estadoEmpresa = estadoEmpresa;
        this.fechaUltimoPago = fechaUltimoPago;
        this.horaUltimoPago = horaUltimoPago;
    }

}
