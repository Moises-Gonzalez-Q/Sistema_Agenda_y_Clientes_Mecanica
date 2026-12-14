package model.mainmodels;

import java.time.LocalTime;

/**
 * Turno del catálogo del taller (tabla {@code turno}).
 *
 * <p>El {@code id_turno} lo genera la base de datos. Es un catálogo global,
 * sin {@code id_empresa}: los empleados de cualquier empresa referencian el
 * mismo turno mediante {@code empleado.id_turno}.</p>
 */
public class Turno {

    private long idTurno;
    private String nombreTurno;
    private LocalTime horaInicio;
    private LocalTime horaFin;

    public Turno() {
    }

    public Turno(long idTurno, String nombreTurno,
                 LocalTime horaInicio, LocalTime horaFin) {
        this.idTurno = idTurno;
        this.nombreTurno = nombreTurno;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
    }

    public long getIdTurno() { return idTurno; }
    public String getNombreTurno() { return nombreTurno; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public LocalTime getHoraFin() { return horaFin; }

    public void setIdTurno(long idTurno) { this.idTurno = idTurno; }
    public void setNombreTurno(String nombreTurno) { this.nombreTurno = nombreTurno; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }

    /**
     * Valida los datos del turno. No se exige que {@code horaFin} sea
     * posterior a {@code horaInicio}, porque el turno noche puede cruzar la
     * medianoche (por ejemplo, 20:00 a 08:00).
     */
    public void validar() {
        if (nombreTurno == null || nombreTurno.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del turno es obligatorio.");
        }
        if (nombreTurno.length() > 50) {
            throw new IllegalArgumentException(
                    "El nombre del turno supera los 50 caracteres.");
        }
        if (horaInicio == null) {
            throw new IllegalArgumentException("La hora de inicio del turno es obligatoria.");
        }
        if (horaFin == null) {
            throw new IllegalArgumentException("La hora de fin del turno es obligatoria.");
        }
    }

    @Override
    public String toString() {
        return nombreTurno == null ? "" : nombreTurno;
    }
}
