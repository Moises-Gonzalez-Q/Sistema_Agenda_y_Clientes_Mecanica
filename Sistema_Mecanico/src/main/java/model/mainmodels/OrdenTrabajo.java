package model.mainmodels;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Orden de trabajo del taller (tabla {@code orden_trabajo}).
 *
 * El {@code id_orden_trabajo} lo genera la base de datos. Los campos
 * {@code nombreMarca}, {@code nombreModelo}, {@code patenteVehiculo},
 * {@code nombreCliente}, {@code nombreEmpleado} y {@code nombreServicio} son
 * de solo lectura y se completan al consultar la orden con sus JOIN.
 */
public class OrdenTrabajo {

    private long idOrdenTrabajo;
    private LocalDate fechaIngreso;
    private LocalDate fechaEntrega;
    private String diagnostico;
    private Integer kilometrajeEntrada;
    private long idVehiculo;
    private Long idAgenda;
    private long idEmpleado;
    private Long idServicio;
    private String estado;
    private String prioridad;
    private Integer porcentajeAvance;
    private BigDecimal costoEstimado;
    private OffsetDateTime fechaCreacion;

    // Datos de apoyo para mostrar la orden en la vista (solo lectura).
    private String patenteVehiculo;
    private String nombreMarca;
    private String nombreModelo;
    private String nombreCliente;
    private String nombreEmpleado;
    private String nombreServicio;

    public OrdenTrabajo() {
    }

    public long getIdOrdenTrabajo() { return idOrdenTrabajo; }
    public LocalDate getFechaIngreso() { return fechaIngreso; }
    public LocalDate getFechaEntrega() { return fechaEntrega; }
    public String getDiagnostico() { return diagnostico; }
    public Integer getKilometrajeEntrada() { return kilometrajeEntrada; }
    public long getIdVehiculo() { return idVehiculo; }
    public Long getIdAgenda() { return idAgenda; }
    public long getIdEmpleado() { return idEmpleado; }
    public Long getIdServicio() { return idServicio; }
    public String getEstado() { return estado; }
    public String getPrioridad() { return prioridad; }
    public Integer getPorcentajeAvance() { return porcentajeAvance; }
    public BigDecimal getCostoEstimado() { return costoEstimado; }
    public OffsetDateTime getFechaCreacion() { return fechaCreacion; }

    public String getPatenteVehiculo() { return patenteVehiculo; }
    public String getNombreMarca() { return nombreMarca; }
    public String getNombreModelo() { return nombreModelo; }
    public String getNombreCliente() { return nombreCliente; }
    public String getNombreEmpleado() { return nombreEmpleado; }
    public String getNombreServicio() { return nombreServicio; }

    public void setIdOrdenTrabajo(long idOrdenTrabajo) {
        this.idOrdenTrabajo = idOrdenTrabajo;
    }
    public void setFechaIngreso(LocalDate fechaIngreso) { this.fechaIngreso = fechaIngreso; }
    public void setFechaEntrega(LocalDate fechaEntrega) { this.fechaEntrega = fechaEntrega; }
    public void setDiagnostico(String diagnostico) { this.diagnostico = diagnostico; }
    public void setKilometrajeEntrada(Integer kilometrajeEntrada) {
        this.kilometrajeEntrada = kilometrajeEntrada;
    }
    public void setIdVehiculo(long idVehiculo) { this.idVehiculo = idVehiculo; }
    public void setIdAgenda(Long idAgenda) { this.idAgenda = idAgenda; }
    public void setIdEmpleado(long idEmpleado) { this.idEmpleado = idEmpleado; }
    public void setIdServicio(Long idServicio) { this.idServicio = idServicio; }
    public void setEstado(String estado) { this.estado = estado; }
    public void setPrioridad(String prioridad) { this.prioridad = prioridad; }
    public void setPorcentajeAvance(Integer porcentajeAvance) {
        this.porcentajeAvance = porcentajeAvance;
    }
    public void setCostoEstimado(BigDecimal costoEstimado) {
        this.costoEstimado = costoEstimado;
    }
    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public void setPatenteVehiculo(String patenteVehiculo) {
        this.patenteVehiculo = patenteVehiculo;
    }
    public void setNombreMarca(String nombreMarca) { this.nombreMarca = nombreMarca; }
    public void setNombreModelo(String nombreModelo) { this.nombreModelo = nombreModelo; }
    public void setNombreCliente(String nombreCliente) { this.nombreCliente = nombreCliente; }
    public void setNombreEmpleado(String nombreEmpleado) {
        this.nombreEmpleado = nombreEmpleado;
    }
    public void setNombreServicio(String nombreServicio) {
        this.nombreServicio = nombreServicio;
    }

    /**
     * Valida los datos persistibles de la orden. La pertenencia de vehículo,
     * empleado, servicio y agenda a la empresa se valida en el DAO.
     */
    public void validar() {
        if (fechaIngreso == null) {
            throw new IllegalArgumentException("La fecha de ingreso es obligatoria.");
        }
        if (fechaEntrega != null && fechaEntrega.isBefore(fechaIngreso)) {
            throw new IllegalArgumentException(
                    "La fecha de entrega no puede ser anterior a la fecha de ingreso.");
        }
        if (diagnostico == null || diagnostico.trim().isEmpty()) {
            throw new IllegalArgumentException("El diagnóstico es obligatorio.");
        }
        if (kilometrajeEntrada == null) {
            throw new IllegalArgumentException("El kilometraje de entrada es obligatorio.");
        }
        if (kilometrajeEntrada < 0) {
            throw new IllegalArgumentException("El kilometraje de entrada no puede ser negativo.");
        }
        if (idVehiculo <= 0) {
            throw new IllegalArgumentException("El id_vehiculo debe ser mayor que cero.");
        }
        if (idEmpleado <= 0) {
            throw new IllegalArgumentException("El id_empleado debe ser mayor que cero.");
        }
        if (idAgenda != null && idAgenda <= 0) {
            throw new IllegalArgumentException("El id_agenda debe ser mayor que cero.");
        }
        if (idServicio != null && idServicio <= 0) {
            throw new IllegalArgumentException("El id_servicio debe ser mayor que cero.");
        }
        if (!EstadoOrden.esValido(estado)) {
            throw new IllegalArgumentException("El estado de la orden no es válido: " + estado);
        }
        if (!PrioridadOrden.esValida(prioridad)) {
            throw new IllegalArgumentException(
                    "La prioridad de la orden no es válida: " + prioridad);
        }
        if (porcentajeAvance != null
                && (porcentajeAvance < 0 || porcentajeAvance > 100)) {
            throw new IllegalArgumentException(
                    "El porcentaje de avance debe estar entre 0 y 100.");
        }
        if (costoEstimado != null && costoEstimado.signum() < 0) {
            throw new IllegalArgumentException("El costo estimado no puede ser negativo.");
        }
    }

    @Override
    public String toString() {
        String patente = patenteVehiculo == null ? "" : patenteVehiculo;
        return "OT " + idOrdenTrabajo + " - " + patente;
    }
}
