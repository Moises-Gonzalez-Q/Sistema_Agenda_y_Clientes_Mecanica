package model.mainmodels;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class PlanSuscripcion {

    private long idPlan;
    private String nombrePlan;
    private String descripcion;
    private BigDecimal precio;
    private String moneda;
    private int duracionDias;
    private boolean activo;
    private OffsetDateTime creadoEn;

    public PlanSuscripcion() {
    }

    public long getIdPlan() { return idPlan; }
    public String getNombrePlan() { return nombrePlan; }
    public String getDescripcion() { return descripcion; }
    public BigDecimal getPrecio() { return precio; }
    public String getMoneda() { return moneda; }
    public int getDuracionDias() { return duracionDias; }
    public boolean isActivo() { return activo; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }

    public void setIdPlan(long idPlan) { this.idPlan = idPlan; }
    public void setNombrePlan(String nombrePlan) { this.nombrePlan = nombrePlan; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public void setMoneda(String moneda) { this.moneda = moneda; }
    public void setDuracionDias(int duracionDias) { this.duracionDias = duracionDias; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public void setCreadoEn(OffsetDateTime creadoEn) { this.creadoEn = creadoEn; }

    @Override
    public String toString() {
        return nombrePlan;
    }
}
