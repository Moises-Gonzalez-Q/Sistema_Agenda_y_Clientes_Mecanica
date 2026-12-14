package model.mainmodels;

/**
 * Categoría del catálogo de gastos (tabla {@code categoria_gasto}).
 *
 * <p>Es un catálogo global. El {@code id_categoria_gasto} lo genera la base de
 * datos y el gasto la referencia de forma opcional.</p>
 */
public class CategoriaGasto {

    private long idCategoriaGasto;
    private String nombre;
    private String descripcion;

    public CategoriaGasto() {
    }

    public CategoriaGasto(long idCategoriaGasto, String nombre, String descripcion) {
        this.idCategoriaGasto = idCategoriaGasto;
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    public long getIdCategoriaGasto() { return idCategoriaGasto; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }

    public void setIdCategoriaGasto(long idCategoriaGasto) {
        this.idCategoriaGasto = idCategoriaGasto;
    }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public void validar() {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la categoría es obligatorio.");
        }
        if (nombre.length() > 60) {
            throw new IllegalArgumentException(
                    "El nombre de la categoría supera los 60 caracteres.");
        }
    }

    @Override
    public String toString() {
        return nombre == null ? "" : nombre;
    }
}
