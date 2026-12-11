package model.login;

import java.time.LocalDate;

public class SesionUsuario {

    // Constantes alineadas con tu tabla estado_empresa en PostgreSQL
    public static final long ESTADO_NUEVO = 1L;
    public static final long ESTADO_ACTIVO = 2L;
    public static final long ESTADO_IMPAGO = 3L;

    private final long idUsuario;
    private final String nombreUsuario;
    private final long idEmpresa;
    private final String nombreEmpresa;

    // No son final porque cambian cuando la empresa paga o vence su suscripción
    private long estadoEmpresa;
    private LocalDate fechaUltimoPago;
    private LocalDate fechaVencimiento;

    public SesionUsuario(long idUsuario, String nombreUsuario, long idEmpresa,
                         String nombreEmpresa, long estadoEmpresa,
                         LocalDate fechaUltimoPago, LocalDate fechaVencimiento) {
        this.idUsuario = idUsuario;
        this.nombreUsuario = nombreUsuario;
        this.idEmpresa = idEmpresa;
        this.nombreEmpresa = nombreEmpresa;
        this.estadoEmpresa = estadoEmpresa;
        this.fechaUltimoPago = fechaUltimoPago;
        this.fechaVencimiento = fechaVencimiento;
    }

    // --- GETTERS BÁSICOS ---
    public long getIdUsuario() { return idUsuario; }
    public String getNombreUsuario() { return nombreUsuario; }
    public long getIdEmpresa() { return idEmpresa; }
    public String getNombreEmpresa() { return nombreEmpresa; }
    public long getEstadoEmpresa() { return estadoEmpresa; }
    public LocalDate getFechaUltimoPago() { return fechaUltimoPago; }
    public LocalDate getFechaVencimiento() { return fechaVencimiento; }

    // --- MÉTODOS DE ESTADO (Para que el sistema sepa cómo reaccionar) ---

    public boolean esEmpresaNueva() {
        return this.estadoEmpresa == ESTADO_NUEVO;
    }

    public boolean esEmpresaActiva() {
        return this.estadoEmpresa == ESTADO_ACTIVO;
    }

    public boolean esEmpresaImpaga() {
        return this.estadoEmpresa == ESTADO_IMPAGO;
    }

    /**
     * Método central de permisos: el sistema solo habilita los módulos completos
     * si la empresa está ACTIVA (estado 2). Si es NUEVA (1) o IMPAGA (3), se bloquea.
     */
    public boolean tieneAccesoAlSistema() {
        return esEmpresaActiva();
    }

    /**
     * Actualiza el estado en memoria inmediatamente después de confirmar el pago en BD.
     * Una vez que paga, deja de ser NUEVA o IMPAGA y pasa a ACTIVA.
     */
    public void registrarPagoEnSesion(LocalDate fechaPago, LocalDate nuevaFechaVencimiento) {
        this.estadoEmpresa = ESTADO_ACTIVO;
        this.fechaUltimoPago = fechaPago;
        this.fechaVencimiento = nuevaFechaVencimiento;
    }
}