package model.mainmodels;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Gasto del taller (tabla {@code gasto}).
 *
 * <p>El {@code id_gasto} lo genera la base de datos y el {@code id_empresa} lo
 * resuelve el DAO a partir de la sesión. La categoría es opcional; cuando
 * existe, {@code nombreCategoria} se completa con el JOIN para mostrarla en la
 * vista.</p>
 */
public class Gasto {

    private long idGasto;
    private long idEmpresa;
    private Long idCategoriaGasto;
    private String nombreCategoria;
    private String concepto;
    private BigDecimal monto;
    private LocalDate fecha;
    private String descripcion;
    private OffsetDateTime creadoEn;

    public Gasto() {
    }

    public long getIdGasto() { return idGasto; }
    public long getIdEmpresa() { return idEmpresa; }
    public Long getIdCategoriaGasto() { return idCategoriaGasto; }
    public String getNombreCategoria() { return nombreCategoria; }
    public String getConcepto() { return concepto; }
    public BigDecimal getMonto() { return monto; }
    public LocalDate getFecha() { return fecha; }
    public String getDescripcion() { return descripcion; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }

    public void setIdGasto(long idGasto) { this.idGasto = idGasto; }
    public void setIdEmpresa(long idEmpresa) { this.idEmpresa = idEmpresa; }
    public void setIdCategoriaGasto(Long idCategoriaGasto) {
        this.idCategoriaGasto = idCategoriaGasto;
    }
    public void setNombreCategoria(String nombreCategoria) {
        this.nombreCategoria = nombreCategoria;
    }
    public void setConcepto(String concepto) { this.concepto = concepto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setCreadoEn(OffsetDateTime creadoEn) { this.creadoEn = creadoEn; }

    /**
     * Valida los datos persistibles del gasto. El {@code id_empresa} se valida
     * en el DAO según la operación.
     */
    public void validar() {
        if (concepto == null || concepto.trim().isEmpty()) {
            throw new IllegalArgumentException("El concepto del gasto es obligatorio.");
        }
        if (concepto.length() > 150) {
            throw new IllegalArgumentException(
                    "El concepto del gasto supera los 150 caracteres.");
        }
        if (monto == null) {
            throw new IllegalArgumentException("El monto del gasto es obligatorio.");
        }
        if (monto.signum() < 0) {
            throw new IllegalArgumentException("El monto del gasto no puede ser negativo.");
        }
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha del gasto es obligatoria.");
        }
        if (idCategoriaGasto != null && idCategoriaGasto <= 0) {
            throw new IllegalArgumentException(
                    "El id_categoria_gasto debe ser mayor que cero.");
        }
    }

    @Override
    public String toString() {
        return concepto == null ? "" : concepto;
    }
}
