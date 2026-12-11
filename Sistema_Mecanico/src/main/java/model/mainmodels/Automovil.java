package model.mainmodels;

import java.time.LocalDate;

public class Automovil {

    private long idVehiculo;
    private long idMarca;
    private String nombreMarca;
    private long idModelo;
    private String nombreModelo;
    private long idCliente;
    private String nombreCliente;
    private Integer kilometraje;
    private boolean esACombustion;
    private boolean esManual;
    private String patente;
    private LocalDate anioFabricacion;
    private boolean esAutomovil;
    private String color;
    private String estadoTaller;
    private boolean activo = true;

    public Automovil() {
    }

    public Automovil(long idMarca, long idModelo, Integer kilometraje,
                     boolean esACombustion, boolean esManual, String patente,
                     LocalDate anioFabricacion, boolean esAutomovil) {
        this.idMarca = idMarca;
        this.idModelo = idModelo;
        this.kilometraje = kilometraje;
        this.esACombustion = esACombustion;
        this.esManual = esManual;
        this.patente = patente;
        this.anioFabricacion = anioFabricacion;
        this.esAutomovil = esAutomovil;
    }

    public long getIdVehiculo() { return idVehiculo; }
    public long getIdMarca() { return idMarca; }
    public String getNombreMarca() { return nombreMarca; }
    public long getIdModelo() { return idModelo; }
    public String getNombreModelo() { return nombreModelo; }
    public long getIdCliente() { return idCliente; }
    public String getNombreCliente() { return nombreCliente; }
    public Integer getKilometraje() { return kilometraje; }
    public boolean isEsACombustion() { return esACombustion; }
    public boolean isEsManual() { return esManual; }
    public String getPatente() { return patente; }
    public LocalDate getAnioFabricacion() { return anioFabricacion; }
    public boolean isEsAutomovil() { return esAutomovil; }
    public String getColor() { return color; }
    public String getEstadoTaller() { return estadoTaller; }
    public boolean isActivo() { return activo; }

    public void setIdVehiculo(long idVehiculo) { this.idVehiculo = idVehiculo; }
    public void setIdMarca(long idMarca) { this.idMarca = idMarca; }
    public void setNombreMarca(String nombreMarca) { this.nombreMarca = nombreMarca; }
    public void setIdModelo(long idModelo) { this.idModelo = idModelo; }
    public void setNombreModelo(String nombreModelo) { this.nombreModelo = nombreModelo; }
    public void setIdCliente(long idCliente) { this.idCliente = idCliente; }
    public void setNombreCliente(String nombreCliente) { this.nombreCliente = nombreCliente; }
    public void setKilometraje(Integer kilometraje) { this.kilometraje = kilometraje; }
    public void setEsACombustion(boolean esACombustion) { this.esACombustion = esACombustion; }
    public void setEsManual(boolean esManual) { this.esManual = esManual; }
    public void setPatente(String patente) { this.patente = patente; }
    public void setAnioFabricacion(LocalDate anioFabricacion) { this.anioFabricacion = anioFabricacion; }
    public void setEsAutomovil(boolean esAutomovil) { this.esAutomovil = esAutomovil; }
    public void setColor(String color) { this.color = color; }
    public void setEstadoTaller(String estadoTaller) { this.estadoTaller = estadoTaller; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public String getTipoVehiculo() {
        return esAutomovil ? "Automóvil" : "Otro";
    }

    /**
     * Validaciones comunes para crear o actualizar un automóvil.
     * El id_cliente y el id_vehiculo se validan en el DAO según la operación.
     */
    public void validar() {
        if (idMarca <= 0) {
            throw new IllegalArgumentException("El id_marca debe ser mayor que cero.");
        }
        if (idModelo <= 0) {
            throw new IllegalArgumentException("El id_modelo debe ser mayor que cero.");
        }
        if (patente == null || patente.trim().isEmpty()) {
            throw new IllegalArgumentException("La patente del vehículo es obligatoria.");
        }
        if (patente.length() > 15) {
            throw new IllegalArgumentException("La patente del vehículo supera los 15 caracteres.");
        }
        if (kilometraje != null && kilometraje < 0) {
            throw new IllegalArgumentException("El kilometraje no puede ser negativo.");
        }
        if (anioFabricacion != null && anioFabricacion.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de fabricación no puede ser futura.");
        }
        if (color != null && color.length() > 30) {
            throw new IllegalArgumentException("El color del vehículo supera los 30 caracteres.");
        }
        if (estadoTaller != null && !estadoTaller.isBlank()) {
            String estado = estadoTaller.trim().toLowerCase();
            if (!estado.equals("en_espera") && !estado.equals("en_taller")
                    && !estado.equals("listo") && !estado.equals("entregado")) {
                throw new IllegalArgumentException(
                        "El estado del taller no es válido: " + estadoTaller);
            }
            if (estadoTaller.length() > 20) {
                throw new IllegalArgumentException(
                        "El estado del taller supera los 20 caracteres.");
            }
        }
    }

    @Override
    public String toString() {
        String marca = nombreMarca == null ? "" : nombreMarca;
        String modelo = nombreModelo == null ? "" : nombreModelo;
        return patente + " - " + marca + " " + modelo;
    }
}
