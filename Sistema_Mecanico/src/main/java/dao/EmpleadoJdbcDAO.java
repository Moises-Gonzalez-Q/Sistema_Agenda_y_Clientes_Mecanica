package dao;

import config.ConexionBD;
import model.mainmodels.Empleado;
import model.mainmodels.EstadoOrden;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de empleados (tabla {@code empleado}).
 *
 * El empleado pertenece a una empresa ({@code id_empresa}) y puede tener un
 * turno opcional ({@code id_turno}). El turno se valida contra la base antes
 * de escribir y se usa un LEFT JOIN para devolver el nombre y el horario en
 * los campos de apoyo de {@link Empleado}.
 */
public class EmpleadoJdbcDAO {

    private final AuditoriaJdbcDAO auditoria = new AuditoriaJdbcDAO();

    private static final String SQL_SELECT_EMPLEADO =
            "SELECT e.id_empleado, e.nombre_mecanico, e.id_empresa, e.cargo, " +
            "e.especialidad, e.id_turno, e.telefono, e.correo, e.estado_personal, " +
            "e.activo, e.fecha_ingreso, " +
            "t.nombre_turno, t.hora_inicio, t.hora_fin " +
            "FROM empleado e " +
            "LEFT JOIN turno t ON t.id_turno = e.id_turno";

    private static final String SQL_LISTAR_EMPLEADOS =
            SQL_SELECT_EMPLEADO + " WHERE e.id_empresa = ? ORDER BY e.nombre_mecanico";

    private static final String SQL_LISTAR_EMPLEADOS_ACTIVOS =
            SQL_SELECT_EMPLEADO +
            " WHERE e.id_empresa = ? AND e.activo = true ORDER BY e.nombre_mecanico";

    private static final String SQL_BUSCAR_EMPLEADO =
            SQL_SELECT_EMPLEADO + " WHERE e.id_empleado = ? AND e.id_empresa = ?";

    private static final String SQL_LISTAR_EMPLEADOS_CON_ORDEN =
            "SELECT e.id_empleado, e.nombre_mecanico, e.id_empresa, e.cargo, " +
            "e.especialidad, e.id_turno, e.telefono, e.correo, e.estado_personal, " +
            "e.activo, e.fecha_ingreso, " +
            "t.nombre_turno, t.hora_inicio, t.hora_fin, " +
            "oa.id_orden_trabajo AS id_orden_actual, " +
            "oa.estado AS estado_orden_actual, " +
            "oa.porcentaje_avance AS avance_orden_actual, " +
            "oa.nombre_servicio AS servicio_orden_actual, " +
            "oc.ordenes_asignadas " +
            "FROM empleado e " +
            "LEFT JOIN turno t ON t.id_turno = e.id_turno " +
            "LEFT JOIN LATERAL ( " +
            "  SELECT ot.id_orden_trabajo, ot.estado, ot.porcentaje_avance, " +
            "         s.nombre AS nombre_servicio " +
            "  FROM orden_trabajo ot " +
            "  INNER JOIN vehiculo v ON v.id_vehiculo = ot.id_vehiculo " +
            "  INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "  LEFT JOIN servicio s ON s.id_servicio = ot.id_servicio " +
            "  WHERE ot.id_empleado = e.id_empleado " +
            "    AND c.id_empresa = e.id_empresa " +
            "    AND ot.estado IN (?, ?, ?) " +
            "  ORDER BY ot.fecha_ingreso DESC, ot.id_orden_trabajo DESC " +
            "  LIMIT 1 " +
            ") oa ON true " +
            "LEFT JOIN LATERAL ( " +
            "  SELECT count(*)::int AS ordenes_asignadas " +
            "  FROM orden_trabajo ot2 " +
            "  INNER JOIN vehiculo v2 ON v2.id_vehiculo = ot2.id_vehiculo " +
            "  INNER JOIN cliente c2 ON c2.id_cliente = v2.id_cliente " +
            "  WHERE ot2.id_empleado = e.id_empleado " +
            "    AND c2.id_empresa = e.id_empresa " +
            "    AND ot2.estado IN (?, ?, ?) " +
            ") oc ON true " +
            "WHERE e.id_empresa = ? " +
            "ORDER BY e.nombre_mecanico";

    private static final String SQL_INSERTAR_EMPLEADO =
            "INSERT INTO empleado(nombre_mecanico, cargo, especialidad, id_turno, " +
            "telefono, correo, estado_personal, activo, fecha_ingreso, id_empresa) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR_EMPLEADO =
            "UPDATE empleado SET nombre_mecanico = ?, cargo = ?, especialidad = ?, " +
            "id_turno = ?, telefono = ?, correo = ?, estado_personal = ?, activo = ?, " +
            "fecha_ingreso = ? " +
            "WHERE id_empleado = ? AND id_empresa = ?";

    private static final String SQL_DESACTIVAR_EMPLEADO =
            "UPDATE empleado SET activo = false " +
            "WHERE id_empleado = ? AND id_empresa = ? AND activo = true";

    private static final String SQL_EXISTE_TURNO =
            "SELECT 1 FROM turno WHERE id_turno = ?";

    // ---------------------------------------------------------------------
    // CRUD
    // ---------------------------------------------------------------------

    /**
     * Crea un empleado con todos los datos persistibles de la tabla
     * {@code empleado}, salvo la PK (la genera la BD). El {@code id_empresa}
     * se recibe desde la sesión, nunca desde la vista.
     */
    public long registrarEmpleado(Empleado empleado, long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        if (empleado == null) {
            throw new IllegalArgumentException("El empleado no puede ser nulo.");
        }
        empleado.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                validarTurno(conexion, empleado.getIdTurno());
                long idEmpleado = insertarEmpleado(conexion, empleado, idEmpresa);

                auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CREAR,
                        AuditoriaJdbcDAO.ENTIDAD_EMPLEADO, idEmpleado,
                        "Empleado creado: " + empleado.getNombreMecanico());

                conexion.commit();
                return idEmpleado;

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
            throw new RuntimeException("Error al registrar el empleado", e);
        }
    }

    public List<Empleado> listarEmpleados(long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        return consultarEmpleados(SQL_LISTAR_EMPLEADOS, idEmpresa);
    }

    public List<Empleado> listarEmpleadosActivos(long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        return consultarEmpleados(SQL_LISTAR_EMPLEADOS_ACTIVOS, idEmpresa);
    }

    /**
     * Lista los empleados de la empresa con su orden de trabajo activa más
     * reciente (estado pendiente, en proceso o listo) y el total de órdenes
     * activas asignadas. Los datos de la orden se devuelven en los campos de
     * apoyo de {@link Empleado}.
     */
    public List<Empleado> listarEmpleadosConOrdenActual(long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        List<Empleado> empleados = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps =
                     conexion.prepareStatement(SQL_LISTAR_EMPLEADOS_CON_ORDEN)) {

            ps.setString(1, EstadoOrden.PENDIENTE);
            ps.setString(2, EstadoOrden.EN_PROCESO);
            ps.setString(3, EstadoOrden.LISTO);
            ps.setString(4, EstadoOrden.PENDIENTE);
            ps.setString(5, EstadoOrden.EN_PROCESO);
            ps.setString(6, EstadoOrden.LISTO);
            ps.setLong(7, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    empleados.add(mapearEmpleadoConOrden(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Error al listar los empleados con su orden actual", e);
        }

        return empleados;
    }

    public Empleado buscarEmpleadoPorId(long idEmpleado, long idEmpresa) {
        if (idEmpleado <= 0) {
            throw new IllegalArgumentException("El id_empleado debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_EMPLEADO)) {

            ps.setLong(1, idEmpleado);
            ps.setLong(2, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapearEmpleado(rs) : null;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar el empleado", e);
        }
    }

    public boolean actualizarEmpleado(Empleado empleado, long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        if (empleado == null) {
            throw new IllegalArgumentException("El empleado no puede ser nulo.");
        }
        if (empleado.getIdEmpleado() <= 0) {
            throw new IllegalArgumentException("El id_empleado debe ser mayor que cero.");
        }
        empleado.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                validarTurno(conexion, empleado.getIdTurno());

                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ACTUALIZAR_EMPLEADO)) {
                    setDatosEmpleado(ps, empleado);
                    ps.setLong(10, empleado.getIdEmpleado());
                    ps.setLong(11, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ACTUALIZAR,
                            AuditoriaJdbcDAO.ENTIDAD_EMPLEADO, empleado.getIdEmpleado(),
                            "Empleado actualizado: " + empleado.getNombreMecanico());
                }

                conexion.commit();
                if (filas > 0) {
                    empleado.setIdEmpresa(idEmpresa);
                }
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
            throw new RuntimeException("Error al actualizar el empleado", e);
        }
    }

    /** Baja lógica: {@code activo = false}. */
    public boolean eliminarEmpleado(long idEmpleado, long idEmpresa) {
        if (idEmpleado <= 0) {
            throw new IllegalArgumentException("El id_empleado debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_DESACTIVAR_EMPLEADO)) {
                    ps.setLong(1, idEmpleado);
                    ps.setLong(2, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ELIMINAR,
                            AuditoriaJdbcDAO.ENTIDAD_EMPLEADO, idEmpleado,
                            "Empleado dado de baja");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw new RuntimeException("Error al eliminar el empleado", e);
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al eliminar el empleado", e);
        }
    }

    // ---------------------------------------------------------------------
    // Inserción y helpers de escritura
    // ---------------------------------------------------------------------

    private long insertarEmpleado(Connection conexion, Empleado empleado, long idEmpresa)
            throws SQLException {

        try (PreparedStatement ps = conexion.prepareStatement(
                SQL_INSERTAR_EMPLEADO, Statement.RETURN_GENERATED_KEYS)) {

            setDatosEmpleado(ps, empleado);
            ps.setLong(10, idEmpresa);
            ps.executeUpdate();

            long idEmpleado = obtenerIdGenerado(ps, "empleado");
            empleado.setIdEmpleado(idEmpleado);
            empleado.setIdEmpresa(idEmpresa);
            return idEmpleado;
        }
    }

    private void setDatosEmpleado(PreparedStatement ps, Empleado empleado)
            throws SQLException {
        int i = 1;

        ps.setString(i++, empleado.getNombreMecanico().trim());
        ps.setString(i++, empleado.getCargo());
        ps.setString(i++, empleado.getEspecialidad());

        if (empleado.getIdTurno() != null) {
            ps.setLong(i++, empleado.getIdTurno());
        } else {
            ps.setNull(i++, Types.BIGINT);
        }

        ps.setString(i++, empleado.getTelefono());
        ps.setString(i++, empleado.getCorreo());
        ps.setString(i++, empleado.getEstadoPersonal());
        ps.setBoolean(i++, empleado.isActivo());

        if (empleado.getFechaIngreso() != null) {
            ps.setDate(i++, Date.valueOf(empleado.getFechaIngreso()));
        } else {
            ps.setNull(i++, Types.DATE);
        }
    }

    // ---------------------------------------------------------------------
    // Validaciones contra la BD
    // ---------------------------------------------------------------------

    private void validarTurno(Connection conexion, Long idTurno) throws SQLException {
        if (idTurno == null) {
            return;
        }

        try (PreparedStatement ps = conexion.prepareStatement(SQL_EXISTE_TURNO)) {
            ps.setLong(1, idTurno);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException(
                            "El turno seleccionado no existe.");
                }
            }
        }
    }

    // ---------------------------------------------------------------------
    // Consulta y mapeo
    // ---------------------------------------------------------------------

    private List<Empleado> consultarEmpleados(String sql, long idEmpresa) {
        List<Empleado> empleados = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setLong(1, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    empleados.add(mapearEmpleado(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar los empleados", e);
        }

        return empleados;
    }

    private Empleado mapearEmpleado(ResultSet rs) throws SQLException {
        Empleado empleado = new Empleado();
        empleado.setIdEmpleado(rs.getLong("id_empleado"));
        empleado.setNombreMecanico(rs.getString("nombre_mecanico"));
        empleado.setIdEmpresa(rs.getLong("id_empresa"));
        empleado.setCargo(rs.getString("cargo"));
        empleado.setEspecialidad(rs.getString("especialidad"));

        long idTurno = rs.getLong("id_turno");
        empleado.setIdTurno(rs.wasNull() ? null : idTurno);

        empleado.setTelefono(rs.getString("telefono"));
        empleado.setCorreo(rs.getString("correo"));
        empleado.setEstadoPersonal(rs.getString("estado_personal"));
        empleado.setActivo(rs.getBoolean("activo"));

        Date fechaIngreso = rs.getDate("fecha_ingreso");
        empleado.setFechaIngreso(fechaIngreso == null ? null : fechaIngreso.toLocalDate());

        empleado.setNombreTurno(rs.getString("nombre_turno"));
        empleado.setHoraInicio(rs.getObject("hora_inicio", LocalTime.class));
        empleado.setHoraFin(rs.getObject("hora_fin", LocalTime.class));
        return empleado;
    }

    private Empleado mapearEmpleadoConOrden(ResultSet rs) throws SQLException {
        Empleado empleado = mapearEmpleado(rs);

        long idOrden = rs.getLong("id_orden_actual");
        empleado.setIdOrdenActual(rs.wasNull() ? null : idOrden);

        empleado.setEstadoOrdenActual(rs.getString("estado_orden_actual"));
        empleado.setServicioOrdenActual(rs.getString("servicio_orden_actual"));

        int avance = rs.getInt("avance_orden_actual");
        empleado.setAvanceOrdenActual(rs.wasNull() ? null : avance);

        empleado.setOrdenesAsignadas(rs.getInt("ordenes_asignadas"));
        return empleado;
    }

    // ---------------------------------------------------------------------
    // Utilidades
    // ---------------------------------------------------------------------

    private long obtenerIdGenerado(PreparedStatement ps, String entidad) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new SQLException("No se pudo obtener el ID generado de " + entidad + ".");
            }
            return keys.getLong(1);
        }
    }

    private RuntimeException traducirError(SQLException e, String accion) {
        if ("23503".equals(e.getSQLState())) {
            return new IllegalArgumentException(
                    "La empresa o el turno asociado al empleado no existe.", e);
        }
        if ("22001".equals(e.getSQLState())) {
            return new IllegalArgumentException(
                    "Uno de los textos del empleado supera el largo permitido por la base de datos.",
                    e);
        }
        return new RuntimeException("Error al " + accion + " el empleado", e);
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

    private void validarIdEmpresa(long idEmpresa) {
        if (idEmpresa <= 0) {
            throw new IllegalArgumentException("El id_empresa debe ser mayor que cero.");
        }
    }
}
