package dao;

import config.ConexionBD;
import model.mainmodels.Turno;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO del catálogo global de turnos (tabla {@code turno}).
 *
 * No tiene {@code id_empresa}: es un catálogo compartido y los empleados de
 * cualquier empresa lo referencian mediante {@code empleado.id_turno}.
 */
public class TurnoJdbcDAO {

    private final AuditoriaJdbcDAO auditoria = new AuditoriaJdbcDAO();

    private static final String SQL_SELECT_TURNO =
            "SELECT id_turno, nombre_turno, hora_inicio, hora_fin FROM turno";

    private static final String SQL_LISTAR_TURNOS =
            SQL_SELECT_TURNO + " ORDER BY hora_inicio, id_turno";

    private static final String SQL_BUSCAR_TURNO =
            SQL_SELECT_TURNO + " WHERE id_turno = ?";

    private static final String SQL_INSERTAR_TURNO =
            "INSERT INTO turno(nombre_turno, hora_inicio, hora_fin) VALUES (?, ?, ?)";

    private static final String SQL_ACTUALIZAR_TURNO =
            "UPDATE turno SET nombre_turno = ?, hora_inicio = ?, hora_fin = ? " +
            "WHERE id_turno = ?";

    private static final String SQL_ELIMINAR_TURNO =
            "DELETE FROM turno WHERE id_turno = ?";

    // ---------------------------------------------------------------------
    // CRUD
    // ---------------------------------------------------------------------

    /**
     * Crea un turno con todos los datos de la tabla, salvo la PK (la genera
     * la base de datos).
     */
    public long registrarTurno(Turno turno) {
        if (turno == null) {
            throw new IllegalArgumentException("El turno no puede ser nulo.");
        }
        turno.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                long idTurno;
                try (PreparedStatement ps = conexion.prepareStatement(
                        SQL_INSERTAR_TURNO, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, turno.getNombreTurno().trim());
                    ps.setTime(2, Time.valueOf(turno.getHoraInicio()));
                    ps.setTime(3, Time.valueOf(turno.getHoraFin()));
                    ps.executeUpdate();
                    idTurno = obtenerIdGenerado(ps, "turno");
                }

                auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CREAR,
                        AuditoriaJdbcDAO.ENTIDAD_TURNO, idTurno,
                        "Turno creado: " + turno.getNombreTurno());

                conexion.commit();
                turno.setIdTurno(idTurno);
                return idTurno;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw traducirError(e, "registrar");
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar el turno", e);
        }
    }

    public List<Turno> listarTurnos() {
        List<Turno> turnos = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_TURNOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                turnos.add(mapearTurno(rs));
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar los turnos", e);
        }

        return turnos;
    }

    public Turno buscarTurnoPorId(long idTurno) {
        if (idTurno <= 0) {
            throw new IllegalArgumentException("El id_turno debe ser mayor que cero.");
        }

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_TURNO)) {

            ps.setLong(1, idTurno);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapearTurno(rs) : null;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar el turno", e);
        }
    }

    public boolean actualizarTurno(Turno turno) {
        if (turno == null) {
            throw new IllegalArgumentException("El turno no puede ser nulo.");
        }
        if (turno.getIdTurno() <= 0) {
            throw new IllegalArgumentException("El id_turno debe ser mayor que cero.");
        }
        turno.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ACTUALIZAR_TURNO)) {
                    ps.setString(1, turno.getNombreTurno().trim());
                    ps.setTime(2, Time.valueOf(turno.getHoraInicio()));
                    ps.setTime(3, Time.valueOf(turno.getHoraFin()));
                    ps.setLong(4, turno.getIdTurno());
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ACTUALIZAR,
                            AuditoriaJdbcDAO.ENTIDAD_TURNO, turno.getIdTurno(),
                            "Turno actualizado: " + turno.getNombreTurno());
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw traducirError(e, "actualizar");
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al actualizar el turno", e);
        }
    }

    /**
     * Baja física del turno. La tabla no tiene columna {@code activo}; si el
     * turno está asignado a uno o más empleados, la FK impide el borrado y se
     * devuelve un error de negocio. En ese caso hay que reasignar primero a
     * los empleados.
     */
    public boolean eliminarTurno(long idTurno) {
        if (idTurno <= 0) {
            throw new IllegalArgumentException("El id_turno debe ser mayor que cero.");
        }

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ELIMINAR_TURNO)) {
                    ps.setLong(1, idTurno);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ELIMINAR,
                            AuditoriaJdbcDAO.ENTIDAD_TURNO, idTurno,
                            "Turno eliminado");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                if ("23503".equals(e.getSQLState())) {
                    throw new IllegalArgumentException(
                            "No se puede eliminar el turno porque está asignado a uno o más " +
                            "empleados.", e);
                }
                throw new RuntimeException("Error al eliminar el turno", e);
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al eliminar el turno", e);
        }
    }

    // ---------------------------------------------------------------------
    // Mapeo y utilidades
    // ---------------------------------------------------------------------

    private Turno mapearTurno(ResultSet rs) throws SQLException {
        Turno turno = new Turno();
        turno.setIdTurno(rs.getLong("id_turno"));
        turno.setNombreTurno(rs.getString("nombre_turno"));
        turno.setHoraInicio(rs.getObject("hora_inicio", LocalTime.class));
        turno.setHoraFin(rs.getObject("hora_fin", LocalTime.class));
        return turno;
    }

    private long obtenerIdGenerado(PreparedStatement ps, String entidad) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new SQLException("No se pudo obtener el ID generado de " + entidad + ".");
            }
            return keys.getLong(1);
        }
    }

    private void rollback(Connection conexion, Exception causa) {
        try {
            conexion.rollback();
        } catch (SQLException rollbackEx) {
            causa.addSuppressed(rollbackEx);
        }
    }

    private void restaurarAutoCommit(Connection conexion, boolean autoCommitOriginal) {
        try {
            conexion.setAutoCommit(autoCommitOriginal);
        } catch (SQLException ignored) {
            // La conexión se cierra igualmente al salir del try-with-resources.
        }
    }

    private RuntimeException traducirError(SQLException e, String accion) {
        if ("22001".equals(e.getSQLState())) {
            return new IllegalArgumentException(
                    "El nombre del turno supera el largo permitido por la base de datos.", e);
        }
        return new RuntimeException("Error al " + accion + " el turno", e);
    }
}
