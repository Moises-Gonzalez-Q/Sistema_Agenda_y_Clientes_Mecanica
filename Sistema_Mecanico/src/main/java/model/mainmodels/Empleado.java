package model.mainmodels;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Empleado del taller (tabla {@code empleado}).
 *
 * <p>El {@code id_empleado} lo genera la base de datos y el {@code id_empresa}
 * lo resuelve el DAO a partir de la sesión, nunca la vista. Los campos
 * {@code nombreTurno}, {@code horaInicio}, {@code horaFin},
 * {@code idOrdenActual}, {@code estadoOrdenActual}, {@code servicioOrdenActual},
 * {@code avanceOrdenActual} y {@code ordenesAsignadas} son de solo lectura y
 * se completan al consultar el empleado con sus JOIN.</p>
 */
public class Empleado {

    public static final String CARGO_TECNICO = "tecnico";
    public static final String CARGO_ADMINISTRATIVO = "administrativo";
    public static final String CARGO_SUPERVISOR = "supervisor";

    public static final List<String> CARGOS = List.of(
            CARGO_TECNICO, CARGO_ADMINISTRATIVO, CARGO_SUPERVISOR);

    public static final String ESTADO_DISPONIBLE = "disponible";
    public static final String ESTADO_OCUPADO = "ocupado";
    public static final String ESTADO_VACACIONES = "vacaciones";
    public static final String ESTADO_LIBRE = "libre";

    public static final List<String> ESTADOS_PERSONAL = List.of(
            ESTADO_DISPONIBLE, ESTADO_OCUPADO, ESTADO_VACACIONES, ESTADO_LIBRE);

    private long idEmpleado;
    private String nombreMecanico;
    private long idEmpresa;
    private String cargo;
    private String especialidad;
    private Long idTurno;
    private String telefono;
    private String correo;
    private String estadoPersonal;
    private boolean activo = true;
    private LocalDate fechaIngreso;

    // Datos de apoyo para la vista Personal (solo lectura).
    private String nombreTurno;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private Long idOrdenActual;
    private String estadoOrdenActual;
    private String servicioOrdenActual;
    private Integer avanceOrdenActual;
    private int ordenesAsignadas;

    public Empleado() {
    }

    public long getIdEmpleado() { return idEmpleado; }
    public String getNombreMecanico() { return nombreMecanico; }
    public long getIdEmpresa() { return idEmpresa; }
    public String getCargo() { return cargo; }
    public String getEspecialidad() { return especialidad; }
    public Long getIdTurno() { return idTurno; }
    public String getTelefono() { return telefono; }
    public String getCorreo() { return correo; }
    public String getEstadoPersonal() { return estadoPersonal; }
    public boolean isActivo() { return activo; }
    public LocalDate getFechaIngreso() { return fechaIngreso; }
    public String getNombreTurno() { return nombreTurno; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public LocalTime getHoraFin() { return horaFin; }
    public Long getIdOrdenActual() { return idOrdenActual; }
    public String getEstadoOrdenActual() { return estadoOrdenActual; }
    public String getServicioOrdenActual() { return servicioOrdenActual; }
    public Integer getAvanceOrdenActual() { return avanceOrdenActual; }
    public int getOrdenesAsignadas() { return ordenesAsignadas; }

    public void setIdEmpleado(long idEmpleado) { this.idEmpleado = idEmpleado; }
    public void setNombreMecanico(String nombreMecanico) {
        this.nombreMecanico = nombreMecanico;
    }
    public void setIdEmpresa(long idEmpresa) { this.idEmpresa = idEmpresa; }
    public void setCargo(String cargo) { this.cargo = cargo; }
    public void setEspecialidad(String especialidad) { this.especialidad = especialidad; }
    public void setIdTurno(Long idTurno) { this.idTurno = idTurno; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public void setCorreo(String correo) { this.correo = correo; }
    public void setEstadoPersonal(String estadoPersonal) {
        this.estadoPersonal = estadoPersonal;
    }
    public void setActivo(boolean activo) { this.activo = activo; }
    public void setFechaIngreso(LocalDate fechaIngreso) {
        this.fechaIngreso = fechaIngreso;
    }
    public void setNombreTurno(String nombreTurno) { this.nombreTurno = nombreTurno; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }
    public void setIdOrdenActual(Long idOrdenActual) { this.idOrdenActual = idOrdenActual; }
    public void setEstadoOrdenActual(String estadoOrdenActual) {
        this.estadoOrdenActual = estadoOrdenActual;
    }
    public void setServicioOrdenActual(String servicioOrdenActual) {
        this.servicioOrdenActual = servicioOrdenActual;
    }
    public void setAvanceOrdenActual(Integer avanceOrdenActual) {
        this.avanceOrdenActual = avanceOrdenActual;
    }
    public void setOrdenesAsignadas(int ordenesAsignadas) {
        this.ordenesAsignadas = ordenesAsignadas;
    }

    /**
     * Valida los datos persistibles del empleado. La pertenencia del
     * {@code id_empresa} y del {@code id_turno} se valida en el DAO contra la
     * base de datos.
     */
    public void validar() {
        if (nombreMecanico == null || nombreMecanico.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del empleado es obligatorio.");
        }
        if (nombreMecanico.length() > 50) {
            throw new IllegalArgumentException(
                    "El nombre del empleado supera los 50 caracteres.");
        }
        if (cargo != null && !cargo.isBlank()) {
            if (cargo.length() > 20) {
                throw new IllegalArgumentException(
                        "El cargo del empleado supera los 20 caracteres.");
            }
            if (!CARGOS.contains(cargo)) {
                throw new IllegalArgumentException(
                        "El cargo del empleado no es válido: " + cargo);
            }
        }
        if (especialidad != null && especialidad.length() > 60) {
            throw new IllegalArgumentException(
                    "La especialidad del empleado supera los 60 caracteres.");
        }
        if (idTurno != null && idTurno <= 0) {
            throw new IllegalArgumentException("El id_turno debe ser mayor que cero.");
        }
        if (telefono != null && telefono.length() > 20) {
            throw new IllegalArgumentException(
                    "El teléfono del empleado supera los 20 caracteres.");
        }
        if (correo != null && correo.length() > 100) {
            throw new IllegalArgumentException(
                    "El correo del empleado supera los 100 caracteres.");
        }
        if (estadoPersonal != null && !estadoPersonal.isBlank()) {
            if (estadoPersonal.length() > 20) {
                throw new IllegalArgumentException(
                        "El estado del empleado supera los 20 caracteres.");
            }
            if (!ESTADOS_PERSONAL.contains(estadoPersonal)) {
                throw new IllegalArgumentException(
                        "El estado del empleado no es válido: " + estadoPersonal);
            }
        }
    }

    public static boolean esCargoValido(String cargo) {
        return cargo == null || cargo.isBlank() || CARGOS.contains(cargo);
    }

    public static boolean esEstadoPersonalValido(String estado) {
        return estado == null || estado.isBlank() || ESTADOS_PERSONAL.contains(estado);
    }

    @Override
    public boolean equals(Object objeto) {
        if (this == objeto) {
            return true;
        }
        if (!(objeto instanceof Empleado)) {
            return false;
        }
        Empleado otro = (Empleado) objeto;
        return idEmpleado != 0 && idEmpleado == otro.idEmpleado;
    }

    @Override
    public int hashCode() {
        return idEmpleado == 0 ? System.identityHashCode(this) : Long.hashCode(idEmpleado);
    }

    @Override
    public String toString() {
        return nombreMecanico == null ? "" : nombreMecanico;
    }
}
