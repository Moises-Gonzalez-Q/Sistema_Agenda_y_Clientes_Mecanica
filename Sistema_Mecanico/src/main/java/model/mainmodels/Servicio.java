package model.mainmodels;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Servicio del catálogo de una empresa (tabla {@code servicio}).
 *
 * El {@code id_servicio} lo genera la base de datos; {@code id_empresa} lo
 * resuelve el DAO a partir de la sesión, nunca la vista.
 */
public class Servicio {

    private long idServicio;
    private long idEmpresa;
    private String nombre;
    private String descripcion;
    private String tipoMantenimiento;
    private Integer duracionEstimadaMin;
    private BigDecimal precioManoObra;
    private boolean incluyeRepuestos;
    private boolean activo = true;
    private OffsetDateTime creadoEn;

    public Servicio() {
    }

    public long getIdServicio() { return idServicio; }
    public long getIdEmpresa() { return idEmpresa; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public String getTipoMantenimiento() { return tipoMantenimiento; }
    public Integer getDuracionEstimadaMin() { return duracionEstimadaMin; }
    public BigDecimal getPrecioManoObra() { return precioManoObra; }
    public boolean isIncluyeRepuestos() { return incluyeRepuestos; }
    public boolean isActivo() { return activo; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }

    public void setIdServicio(long idServicio) { this.idServicio = idServicio; }
    public void setIdEmpresa(long idEmpresa) { this.idEmpresa = idEmpresa; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setTipoMantenimiento(String tipoMantenimiento) {
        this.tipoMantenimiento = tipoMantenimiento;
    }
    public void setDuracionEstimadaMin(Integer duracionEstimadaMin) {
        this.duracionEstimadaMin = duracionEstimadaMin;
    }
    public void setPrecioManoObra(BigDecimal precioManoObra) {
        this.precioManoObra = precioManoObra;
    }
    public void setIncluyeRepuestos(boolean incluyeRepuestos) {
        this.incluyeRepuestos = incluyeRepuestos;
    }
    public void setActivo(boolean activo) { this.activo = activo; }
    public void setCreadoEn(OffsetDateTime creadoEn) { this.creadoEn = creadoEn; }

    /**
     * Valida los datos persistibles del servicio. El id_empresa se valida en
     * el DAO según la operación.
     */
    public void validar() {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del servicio es obligatorio.");
        }
        if (nombre.length() > 100) {
            throw new IllegalArgumentException("El nombre del servicio supera los 100 caracteres.");
        }
        if (duracionEstimadaMin != null && duracionEstimadaMin < 0) {
            throw new IllegalArgumentException(
                    "La duración estimada no puede ser negativa.");
        }
        if (precioManoObra == null) {
            throw new IllegalArgumentException("El precio de mano de obra es obligatorio.");
        }
        if (precioManoObra.signum() < 0) {
            throw new IllegalArgumentException(
                    "El precio de mano de obra no puede ser negativo.");
        }
    }

    @Override
    public String toString() {
        return nombre == null ? "" : nombre;
    }
}
