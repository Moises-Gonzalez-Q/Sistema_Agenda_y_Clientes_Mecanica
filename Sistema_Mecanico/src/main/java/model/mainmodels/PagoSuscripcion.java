package model.mainmodels;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public class PagoSuscripcion {

    private long idPagoSuscripcion;
    private long idSuscripcion;
    private MetodoPago metodoPago;
    private BigDecimal monto;
    private LocalDate fechaPago;
    private OffsetDateTime horaPago;
    private String referencia;
    private String nombrePlan;

    public PagoSuscripcion() {
    }

    public long getIdPagoSuscripcion() { return idPagoSuscripcion; }
    public long getIdSuscripcion() { return idSuscripcion; }
    public MetodoPago getMetodoPago() { return metodoPago; }
    public BigDecimal getMonto() { return monto; }
    public LocalDate getFechaPago() { return fechaPago; }
    public OffsetDateTime getHoraPago() { return horaPago; }
    public String getReferencia() { return referencia; }
    public String getNombrePlan() { return nombrePlan; }

    public void setIdPagoSuscripcion(long idPagoSuscripcion) {
        this.idPagoSuscripcion = idPagoSuscripcion;
    }
    public void setIdSuscripcion(long idSuscripcion) { this.idSuscripcion = idSuscripcion; }
    public void setMetodoPago(MetodoPago metodoPago) { this.metodoPago = metodoPago; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
    public void setFechaPago(LocalDate fechaPago) { this.fechaPago = fechaPago; }
    public void setHoraPago(OffsetDateTime horaPago) { this.horaPago = horaPago; }
    public void setReferencia(String referencia) { this.referencia = referencia; }
    public void setNombrePlan(String nombrePlan) { this.nombrePlan = nombrePlan; }

    public void validar() {
        if (idSuscripcion <= 0) {
            throw new IllegalArgumentException("El id_suscripcion debe ser mayor que cero.");
        }
        if (metodoPago == null || metodoPago.getIdMetodoPago() <= 0) {
            throw new IllegalArgumentException("El pago debe tener un método válido.");
        }
        if (monto == null || monto.signum() <= 0) {
            throw new IllegalArgumentException("El monto del pago debe ser mayor que cero.");
        }
        if (fechaPago == null || horaPago == null) {
            throw new IllegalArgumentException("La fecha y hora del pago son obligatorias.");
        }
    }
}
