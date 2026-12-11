package model.login;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public class SesionUsuario {

    // Constantes alineadas con la tabla estado_empresa en PostgreSQL
    public static final long ESTADO_NUEVO = 1L;
    public static final long ESTADO_ACTIVO = 2L;
    public static final long ESTADO_IMPAGO = 3L;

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

    public boolean esEmpresaNueva() {
        return this.estadoEmpresa == ESTADO_NUEVO;
    }

    public boolean esEmpresaActiva() {
        return this.estadoEmpresa == ESTADO_ACTIVO;
    }

    public boolean esEmpresaImpaga() {
        return this.estadoEmpresa == ESTADO_IMPAGO;
    }

    // Las empresas en estado nuevo, activo o impago pueden ingresar al sistema.
    public boolean tieneAccesoAlSistema() {
        return esEmpresaNueva() || esEmpresaActiva() || esEmpresaImpaga();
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

    // Actualiza el estado en memoria después de confirmar el pago en la BD.
    public void registrarPagoEnSesion(LocalDate fechaPago, OffsetDateTime horaPago) {
        refrescar(ESTADO_ACTIVO, fechaPago, horaPago);
    }
}
