package model.mainmodels;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Cita de la agenda del taller (tabla {@code agenda}).
 *
 * <p>El {@code id_agenda} lo genera la base de datos. La cita referencia un
 * vehículo, un estado y un motivo; el cliente, sus datos de contacto, los
 * datos del vehículo y el servicio de la orden se obtienen al consultar con
 * JOIN y se dejan en campos de apoyo para la vista. La pertenencia a la
 * empresa se valida en el DAO a través del vehículo y su cliente; la tabla
 * {@code agenda} no guarda {@code id_empresa}.</p>
 */
public class Agenda {

    private long idAgenda;
    private LocalDate fechaAgenda;
    private OffsetDateTime horaAgenda;
    private long idVehiculo;
    private EstadoAgenda estado;
    private Motivo motivo;
    private Long idOrdenTrabajo;
    private OffsetDateTime horaFin;

    // Datos de apoyo para la vista (solo lectura, se completan con JOIN).
    private String patenteVehiculo;
    private String nombreMarca;
    private String nombreModelo;
    private Long idCliente;
    private String rutCliente;
    private String nombreCliente;
    private Integer telefonoCliente;
    private String correoCliente;
    private String nombreServicio;
    private Integer duracionEstimadaMin;

    public Agenda() {
    }

    public long getIdAgenda() { return idAgenda; }
    public LocalDate getFechaAgenda() { return fechaAgenda; }
    public OffsetDateTime getHoraAgenda() { return horaAgenda; }
    public long getIdVehiculo() { return idVehiculo; }
    public EstadoAgenda getEstado() { return estado; }
    public Motivo getMotivo() { return motivo; }
    public Long getIdOrdenTrabajo() { return idOrdenTrabajo; }
    public OffsetDateTime getHoraFin() { return horaFin; }

    public String getPatenteVehiculo() { return patenteVehiculo; }
    public String getNombreMarca() { return nombreMarca; }
    public String getNombreModelo() { return nombreModelo; }
    public Long getIdCliente() { return idCliente; }
    public String getRutCliente() { return rutCliente; }
    public String getNombreCliente() { return nombreCliente; }
    public Integer getTelefonoCliente() { return telefonoCliente; }
    public String getCorreoCliente() { return correoCliente; }
    public String getNombreServicio() { return nombreServicio; }
    public Integer getDuracionEstimadaMin() { return duracionEstimadaMin; }

    public void setIdAgenda(long idAgenda) { this.idAgenda = idAgenda; }
    public void setFechaAgenda(LocalDate fechaAgenda) { this.fechaAgenda = fechaAgenda; }
    public void setHoraAgenda(OffsetDateTime horaAgenda) { this.horaAgenda = horaAgenda; }
    public void setIdVehiculo(long idVehiculo) { this.idVehiculo = idVehiculo; }
    public void setEstado(EstadoAgenda estado) { this.estado = estado; }
    public void setMotivo(Motivo motivo) { this.motivo = motivo; }
    public void setIdOrdenTrabajo(Long idOrdenTrabajo) {
        this.idOrdenTrabajo = idOrdenTrabajo;
    }
    public void setHoraFin(OffsetDateTime horaFin) { this.horaFin = horaFin; }

    public void setPatenteVehiculo(String patenteVehiculo) {
        this.patenteVehiculo = patenteVehiculo;
    }
    public void setNombreMarca(String nombreMarca) { this.nombreMarca = nombreMarca; }
    public void setNombreModelo(String nombreModelo) { this.nombreModelo = nombreModelo; }
    public void setIdCliente(Long idCliente) { this.idCliente = idCliente; }
    public void setRutCliente(String rutCliente) { this.rutCliente = rutCliente; }
    public void setNombreCliente(String nombreCliente) { this.nombreCliente = nombreCliente; }
    public void setTelefonoCliente(Integer telefonoCliente) {
        this.telefonoCliente = telefonoCliente;
    }
    public void setCorreoCliente(String correoCliente) {
        this.correoCliente = correoCliente;
    }
    public void setNombreServicio(String nombreServicio) {
        this.nombreServicio = nombreServicio;
    }
    public void setDuracionEstimadaMin(Integer duracionEstimadaMin) {
        this.duracionEstimadaMin = duracionEstimadaMin;
    }

    /**
     * Devuelve la duración estimada del servicio o, si no está informada, la
     * calcula con la hora de inicio y fin de la cita.
     *
     * @return duración en minutos, o {@code null} si no se puede determinar
     */
    public Integer getDuracionMinutos() {
        if (duracionEstimadaMin != null) {
            return duracionEstimadaMin;
        }
        if (horaAgenda == null || horaFin == null || !horaFin.isAfter(horaAgenda)) {
            return null;
        }
        long minutos = Duration.between(horaAgenda, horaFin).toMinutes();
        return minutos > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) minutos;
    }

    /**
     * Valida los datos persistibles de la cita. La existencia del vehículo,
     * el estado, el motivo y la orden se valida en el DAO contra la base de
     * datos. La coherencia entre {@code fecha_agenda} y {@code hora_agenda} es
     * responsabilidad del controller/DAO al construir la cita.
     */
    public void validar() {
        if (fechaAgenda == null) {
            throw new IllegalArgumentException("La fecha de la cita es obligatoria.");
        }
        if (horaAgenda == null) {
            throw new IllegalArgumentException("La hora de la cita es obligatoria.");
        }
        if (idVehiculo <= 0) {
            throw new IllegalArgumentException("El id_vehiculo debe ser mayor que cero.");
        }
        if (estado == null || estado.getIdEstado() <= 0) {
            throw new IllegalArgumentException("La cita debe tener un estado válido.");
        }
        if (motivo == null || motivo.getIdMotivo() <= 0) {
            throw new IllegalArgumentException("La cita debe tener un motivo válido.");
        }
        if (idOrdenTrabajo != null && idOrdenTrabajo <= 0) {
            throw new IllegalArgumentException("El id_orden_trabajo debe ser mayor que cero.");
        }
        if (horaFin != null && !horaFin.isAfter(horaAgenda)) {
            throw new IllegalArgumentException(
                    "La hora de fin de la cita debe ser posterior a la hora de inicio.");
        }
    }

    @Override
    public String toString() {
        String patente = patenteVehiculo == null ? "" : patenteVehiculo;
        return patente.isEmpty() ? "Cita " + idAgenda : "Cita " + idAgenda + " - " + patente;
    }
}
