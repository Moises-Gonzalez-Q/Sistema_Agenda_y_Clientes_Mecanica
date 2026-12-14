package model.mainmodels;

import java.time.OffsetDateTime;

/**
 * Usuario del sistema (tabla {@code usuario}).
 *
 * <p>El {@code id_usuario} lo genera la base de datos y la contraseña no forma
 * parte del objeto: se entrega por separado al DAO para no transportar hashes.
 * Los campos {@code nombreEmpresa} y {@code estadoEmpresa} se completan con
 * JOIN. {@code ultimoAcceso} todavía no existe como columna en la tabla y queda
 * en {@code null}.</p>
 */
public class Usuario {

    private long idUsuario;
    private String nombreUsuario;
    private String correo;
    private long idEmpresa;
    private String rol;
    private boolean activo = true;
    private OffsetDateTime creadoEn;

    // Datos de apoyo para la vista (solo lectura, se completan con JOIN).
    private String nombreEmpresa;
    private String estadoEmpresa;
    private OffsetDateTime ultimoAcceso;

    public Usuario() {
    }

    public long getIdUsuario() { return idUsuario; }
    public String getNombreUsuario() { return nombreUsuario; }
    public String getCorreo() { return correo; }
    public long getIdEmpresa() { return idEmpresa; }
    public String getRol() { return rol; }
    public boolean isActivo() { return activo; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }

    public String getNombreEmpresa() { return nombreEmpresa; }
    public String getEstadoEmpresa() { return estadoEmpresa; }
    public OffsetDateTime getUltimoAcceso() { return ultimoAcceso; }

    public void setIdUsuario(long idUsuario) { this.idUsuario = idUsuario; }
    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }
    public void setCorreo(String correo) { this.correo = correo; }
    public void setIdEmpresa(long idEmpresa) { this.idEmpresa = idEmpresa; }
    public void setRol(String rol) { this.rol = rol; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public void setCreadoEn(OffsetDateTime creadoEn) { this.creadoEn = creadoEn; }

    public void setNombreEmpresa(String nombreEmpresa) {
        this.nombreEmpresa = nombreEmpresa;
    }
    public void setEstadoEmpresa(String estadoEmpresa) {
        this.estadoEmpresa = estadoEmpresa;
    }
    public void setUltimoAcceso(OffsetDateTime ultimoAcceso) {
        this.ultimoAcceso = ultimoAcceso;
    }

    /**
     * Valida los datos persistibles del usuario. El {@code id_empresa} y la
     * unicidad del nombre se validan en el DAO según la operación.
     */
    public void validar() {
        if (nombreUsuario == null || nombreUsuario.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de usuario es obligatorio.");
        }
        if (nombreUsuario.length() > 50) {
            throw new IllegalArgumentException(
                    "El nombre de usuario supera los 50 caracteres.");
        }
        if (correo == null || correo.trim().isEmpty()) {
            throw new IllegalArgumentException("El correo del usuario es obligatorio.");
        }
        if (correo.length() > 100) {
            throw new IllegalArgumentException(
                    "El correo del usuario supera los 100 caracteres.");
        }
        if (!correo.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException(
                    "El correo del usuario no tiene un formato válido.");
        }
        if (!RolUsuario.esValido(rol)) {
            throw new IllegalArgumentException(
                    "El rol del usuario no es válido: " + rol);
        }
    }

    @Override
    public String toString() {
        return nombreUsuario == null ? "" : nombreUsuario;
    }
}
