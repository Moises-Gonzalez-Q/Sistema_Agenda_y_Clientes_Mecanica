package model.mainmodels;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class Suscripcion {

    private long idSuscripcion;
    private long idEmpresa;
    private PlanSuscripcion plan;
    private EstadoSuscripcion estado;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private BigDecimal montoPactado;
    private boolean renovacionAutomatica;
    private OffsetDateTime creadoEn;
    private List<PagoSuscripcion> pagos = new ArrayList<>();

    public Suscripcion() {
    }

    public long getIdSuscripcion() { return idSuscripcion; }
    public long getIdEmpresa() { return idEmpresa; }
    public PlanSuscripcion getPlan() { return plan; }
    public EstadoSuscripcion getEstado() { return estado; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
    public BigDecimal getMontoPactado() { return montoPactado; }
    public boolean isRenovacionAutomatica() { return renovacionAutomatica; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }
    public List<PagoSuscripcion> getPagos() { return pagos; }

    public void setIdSuscripcion(long idSuscripcion) { this.idSuscripcion = idSuscripcion; }
    public void setIdEmpresa(long idEmpresa) { this.idEmpresa = idEmpresa; }
    public void setPlan(PlanSuscripcion plan) { this.plan = plan; }
    public void setEstado(EstadoSuscripcion estado) { this.estado = estado; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }
    public void setFechaFin(LocalDate fechaFin) { this.fechaFin = fechaFin; }
    public void setMontoPactado(BigDecimal montoPactado) { this.montoPactado = montoPactado; }
    public void setRenovacionAutomatica(boolean renovacionAutomatica) {
        this.renovacionAutomatica = renovacionAutomatica;
    }
    public void setCreadoEn(OffsetDateTime creadoEn) { this.creadoEn = creadoEn; }
    public void setPagos(List<PagoSuscripcion> pagos) {
        this.pagos = pagos == null ? new ArrayList<>() : pagos;
    }

    public void agregarPago(PagoSuscripcion pago) {
        if (pago == null) return;
        if (pago.getIdSuscripcion() <= 0) {
            pago.setIdSuscripcion(idSuscripcion);
        }
        this.pagos.add(pago);
    }

    public long getDiasRestantes() {
        if (fechaFin == null) return 0;
        long dias = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), fechaFin);
        return Math.max(dias, 0);
    }

    public boolean estaActiva() {
        return estado != null && estado.esActiva()
                && (fechaFin == null || !fechaFin.isBefore(LocalDate.now()));
    }

    public BigDecimal getTotalPagado() {
        BigDecimal total = BigDecimal.ZERO;
        for (PagoSuscripcion pago : pagos) {
            if (pago.getMonto() != null) {
                total = total.add(pago.getMonto());
            }
        }
        return total;
    }

    public BigDecimal getSaldoPendiente() {
        if (montoPactado == null) return BigDecimal.ZERO;
        BigDecimal saldo = montoPactado.subtract(getTotalPagado());
        return saldo.signum() < 0 ? BigDecimal.ZERO : saldo;
    }

    public PagoSuscripcion getUltimoPago() {
        PagoSuscripcion ultimo = null;
        for (PagoSuscripcion pago : pagos) {
            if (ultimo == null) {
                ultimo = pago;
                continue;
            }
            LocalDate fecha = pago.getFechaPago();
            LocalDate ultimaFecha = ultimo.getFechaPago();
            if (fecha != null && (ultimaFecha == null || fecha.isAfter(ultimaFecha))) {
                ultimo = pago;
            }
        }
        return ultimo;
    }

    public double getProgresoPeriodo() {
        if (fechaInicio == null || fechaFin == null || !fechaFin.isAfter(fechaInicio)) {
            return 0;
        }
        long total = java.time.temporal.ChronoUnit.DAYS.between(fechaInicio, fechaFin);
        long transcurridos = java.time.temporal.ChronoUnit.DAYS.between(fechaInicio, LocalDate.now());
        double progreso = (double) transcurridos / total;
        return Math.max(0, Math.min(1, progreso));
    }

    public void validar() {
        if (idEmpresa <= 0) {
            throw new IllegalArgumentException("El id_empresa debe ser mayor que cero.");
        }
        if (plan == null || plan.getIdPlan() <= 0) {
            throw new IllegalArgumentException("La suscripción debe tener un plan válido.");
        }
        if (estado == null || estado.getIdEstado() <= 0) {
            throw new IllegalArgumentException("La suscripción debe tener un estado válido.");
        }
        if (fechaInicio == null || fechaFin == null) {
            throw new IllegalArgumentException("Las fechas de inicio y fin son obligatorias.");
        }
        if (!fechaFin.isAfter(fechaInicio)) {
            throw new IllegalArgumentException("La fecha de fin debe ser posterior a la de inicio.");
        }
        if (montoPactado == null || montoPactado.signum() < 0) {
            throw new IllegalArgumentException("El monto pactado no puede ser negativo.");
        }
    }
}
