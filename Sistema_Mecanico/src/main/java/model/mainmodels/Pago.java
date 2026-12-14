package model.mainmodels;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Pago o factura de una orden de trabajo (tabla {@code pago}).
 *
 * <p>El {@code id_pago} lo genera la base de datos y el {@code codigo_pago} lo
 * resuelve el DAO. El {@code id_empresa} es opcional en la tabla; cuando no
 * viene informado, la empresa se deduce de la orden de trabajo. Los campos de
 * cliente, vehículo y servicio son de solo lectura y se completan con JOIN.</p>
 */
public class Pago {

    private long idPago;
    private long codigoPago;
    private long idOrdenTrabajo;
    private boolean pagado;
    private MetodoPago metodoPago;
    private BigDecimal montoAPagar;
    private LocalDate fechaPago;
    private Long idEmpresa;

    // Datos de apoyo para la vista (solo lectura, se completan con JOIN).
    private Long idCliente;
    private String nombreCliente;
    private String patente;
    private String nombreServicio;
    private String tipoMantenimiento;

    public Pago() {
    }

    public long getIdPago() { return idPago; }
    public long getCodigoPago() { return codigoPago; }
    public long getIdOrdenTrabajo() { return idOrdenTrabajo; }
    public boolean isPagado() { return pagado; }
    public MetodoPago getMetodoPago() { return metodoPago; }
    public BigDecimal getMontoAPagar() { return montoAPagar; }
    public LocalDate getFechaPago() { return fechaPago; }
    public Long getIdEmpresa() { return idEmpresa; }

    public Long getIdCliente() { return idCliente; }
    public String getNombreCliente() { return nombreCliente; }
    public String getPatente() { return patente; }
    public String getNombreServicio() { return nombreServicio; }
    public String getTipoMantenimiento() { return tipoMantenimiento; }

    public void setIdPago(long idPago) { this.idPago = idPago; }
    public void setCodigoPago(long codigoPago) { this.codigoPago = codigoPago; }
    public void setIdOrdenTrabajo(long idOrdenTrabajo) {
        this.idOrdenTrabajo = idOrdenTrabajo;
    }
    public void setPagado(boolean pagado) { this.pagado = pagado; }
    public void setMetodoPago(MetodoPago metodoPago) { this.metodoPago = metodoPago; }
    public void setMontoAPagar(BigDecimal montoAPagar) {
        this.montoAPagar = montoAPagar;
    }
    public void setFechaPago(LocalDate fechaPago) { this.fechaPago = fechaPago; }
    public void setIdEmpresa(Long idEmpresa) { this.idEmpresa = idEmpresa; }

    public void setIdCliente(Long idCliente) { this.idCliente = idCliente; }
    public void setNombreCliente(String nombreCliente) {
        this.nombreCliente = nombreCliente;
    }
    public void setPatente(String patente) { this.patente = patente; }
    public void setNombreServicio(String nombreServicio) {
        this.nombreServicio = nombreServicio;
    }
    public void setTipoMantenimiento(String tipoMantenimiento) {
        this.tipoMantenimiento = tipoMantenimiento;
    }

    /**
     * Valida los datos persistibles del pago. El {@code id_empresa} y el
     * {@code codigo_pago} se resuelven en el DAO según la operación.
     */
    public void validar() {
        if (idOrdenTrabajo <= 0) {
            throw new IllegalArgumentException("El id_orden_trabajo debe ser mayor que cero.");
        }
        if (metodoPago == null || metodoPago.getIdMetodoPago() <= 0) {
            throw new IllegalArgumentException("El pago debe tener un método válido.");
        }
        if (montoAPagar == null) {
            throw new IllegalArgumentException("El monto a pagar es obligatorio.");
        }
        if (montoAPagar.signum() < 0) {
            throw new IllegalArgumentException("El monto a pagar no puede ser negativo.");
        }
        if (fechaPago == null) {
            throw new IllegalArgumentException("La fecha de pago es obligatoria.");
        }
    }

    @Override
    public String toString() {
        return "Pago " + codigoPago;
    }
}
