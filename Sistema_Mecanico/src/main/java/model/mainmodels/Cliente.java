package model.mainmodels;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class Cliente {

    private long idCliente;
    private long idEmpresa;
    private String nombre;
    private Integer numeroTelefono;
    private String correo;
    private String direccion;
    private String rut;
    private boolean activo = true;
    private LocalDate ultimaVisita;
    private OffsetDateTime creadoEn;
    private List<Automovil> automoviles = new ArrayList<>();

    public Cliente() {
    }

    public Cliente(String nombre, Integer numeroTelefono, String correo,
                   String direccion, String rut) {
        this.nombre = nombre;
        this.numeroTelefono = numeroTelefono;
        this.correo = correo;
        this.direccion = direccion;
        this.rut = rut;
    }

    public long getIdCliente() { return idCliente; }
    public long getIdEmpresa() { return idEmpresa; }
    public String getNombre() { return nombre; }
    public Integer getNumeroTelefono() { return numeroTelefono; }
    public String getCorreo() { return correo; }
    public String getDireccion() { return direccion; }
    public String getRut() { return rut; }
    public boolean isActivo() { return activo; }
    public LocalDate getUltimaVisita() { return ultimaVisita; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }
    public List<Automovil> getAutomoviles() { return automoviles; }
    public int getVehiculosAsociados() { return automoviles.size(); }

    public void setIdCliente(long idCliente) { this.idCliente = idCliente; }
    public void setIdEmpresa(long idEmpresa) { this.idEmpresa = idEmpresa; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setNumeroTelefono(Integer numeroTelefono) { this.numeroTelefono = numeroTelefono; }
    public void setCorreo(String correo) { this.correo = correo; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public void setRut(String rut) { this.rut = rut; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public void setUltimaVisita(LocalDate ultimaVisita) { this.ultimaVisita = ultimaVisita; }
    public void setCreadoEn(OffsetDateTime creadoEn) { this.creadoEn = creadoEn; }
    public void setAutomoviles(List<Automovil> automoviles) {
        this.automoviles = automoviles == null ? new ArrayList<>() : automoviles;
    }

    /**
     * Validaciones de los datos propios del cliente.
     * El id_empresa se valida en el DAO según la operación.
     */
    public void validar() {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del cliente es obligatorio.");
        }
        if (nombre.length() > 100) {
            throw new IllegalArgumentException("El nombre del cliente supera los 100 caracteres.");
        }
        if (rut == null || rut.trim().isEmpty()) {
            throw new IllegalArgumentException("El RUT del cliente es obligatorio.");
        }
        if (rut.length() > 15) {
            throw new IllegalArgumentException("El RUT del cliente supera los 15 caracteres.");
        }
        if (numeroTelefono == null) {
            throw new IllegalArgumentException("El teléfono del cliente es obligatorio.");
        }
        if (correo == null || correo.trim().isEmpty()) {
            throw new IllegalArgumentException("El correo del cliente es obligatorio.");
        }
        if (correo.length() > 150) {
            throw new IllegalArgumentException("El correo del cliente supera los 150 caracteres.");
        }
        if (direccion != null && direccion.length() > 200) {
            throw new IllegalArgumentException("La dirección del cliente supera los 200 caracteres.");
        }
        if (numeroTelefono < 0) {
            throw new IllegalArgumentException("El teléfono del cliente no puede ser negativo.");
        }
    }

    @Override
    public boolean equals(Object objeto) {
        if (this == objeto) {
            return true;
        }
        if (!(objeto instanceof Cliente)) {
            return false;
        }
        Cliente otro = (Cliente) objeto;
        return idCliente != 0 && idCliente == otro.idCliente;
    }

    @Override
    public int hashCode() {
        return idCliente == 0 ? System.identityHashCode(this) : Long.hashCode(idCliente);
    }

    @Override
    public String toString() {
        return nombre + " - " + rut;
    }
}
