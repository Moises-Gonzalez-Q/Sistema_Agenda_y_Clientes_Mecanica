package dao;

import config.ConexionBD;
import model.login.GestorSesion;
import model.login.SesionUsuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * DAO de auditoría: inserta los sucesos en {@code evento_historial}.
 *
 * <p>Debe invocarse con la misma {@link Connection} de la operación que se está
 * auditando para que el suceso quede en la misma transacción. El usuario y la
 * empresa se resuelven desde {@link GestorSesion}; si no hay sesión activa se
 * lanza {@link IllegalStateException} para no dejar escrituras sin auditar.</p>
 *
 * <p>Las acciones del catálogo {@code accion} se buscan por nombre y se crean
 * si no existen, para que el alta del primer suceso no dependa de un seed
 * manual. El catálogo no tiene restricción única; a esta escala es suficiente.</p>
 */
public class AuditoriaJdbcDAO {

    public static final String ACCION_CREAR = "crear";
    public static final String ACCION_ACTUALIZAR = "actualizar";
    public static final String ACCION_ELIMINAR = "eliminar";
    public static final String ACCION_CAMBIAR_ESTADO = "cambiar estado";
    public static final String ACCION_PAGO = "pago";
    public static final String ACCION_LOGIN = "login";
    public static final String ACCION_LOGIN_FALLIDO = "login fallido";

    public static final String ENTIDAD_CLIENTE = "CLIENTE";
    public static final String ENTIDAD_VEHICULO = "VEHICULO";
    public static final String ENTIDAD_SERVICIO = "SERVICIO";
    public static final String ENTIDAD_ORDEN_TRABAJO = "ORDEN_TRABAJO";
    public static final String ENTIDAD_EMPLEADO = "EMPLEADO";
    public static final String ENTIDAD_TURNO = "TURNO";
    public static final String ENTIDAD_AGENDA = "AGENDA";
    public static final String ENTIDAD_PAGO = "PAGO";
    public static final String ENTIDAD_GASTO = "GASTO";
    public static final String ENTIDAD_USUARIO = "USUARIO";
    public static final String ENTIDAD_SUSCRIPCION = "SUSCRIPCION";
    public static final String ENTIDAD_EMPRESA = "EMPRESA";

    private static final String SQL_BUSCAR_ACCION =
            "SELECT id_accion FROM accion " +
            "WHERE lower(nombre_accion) = lower(?) ORDER BY id_accion LIMIT 1";

    private static final String SQL_INSERTAR_ACCION =
            "INSERT INTO accion(nombre_accion, descripcion) VALUES (?, ?) " +
            "RETURNING id_accion";

    private static final String SQL_INSERTAR_EVENTO =
            "INSERT INTO evento_historial(id_empresa, id_usuario, id_accion, entidad, " +
            "id_entidad, detalle) VALUES (?, ?, ?, ?, ?, ?)";

    /**
     * Registra un suceso usando la sesión activa. Pensado para llamarse desde
     * los DAO con la conexión de la operación.
     */
    public void registrar(Connection conexion, String accion, String entidad,
                          long idEntidad, String detalle) throws SQLException {

        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion == null) {
            throw new IllegalStateException(
                    "No hay una sesión activa para registrar la auditoría.");
        }
        registrar(conexion, sesion.getIdEmpresa(), sesion.getIdUsuario(),
                accion, entidad, idEntidad, detalle);
    }

    /**
     * Registra un suceso con empresa y usuario explícitos. Útil para procesos
     * que todavía no tienen sesión (por ejemplo, el login).
     */
    public void registrar(Connection conexion, long idEmpresa, long idUsuario,
                          String accion, String entidad, long idEntidad, String detalle)
            throws SQLException {

        if (idEmpresa <= 0) {
            throw new IllegalArgumentException("El id_empresa de auditoría debe ser mayor que cero.");
        }
        if (idUsuario <= 0) {
            throw new IllegalArgumentException("El id_usuario de auditoría debe ser mayor que cero.");
        }
        if (accion == null || accion.isBlank()) {
            throw new IllegalArgumentException("La acción de auditoría es obligatoria.");
        }
        if (entidad == null || entidad.isBlank() || entidad.length() > 40) {
            throw new IllegalArgumentException("La entidad de auditoría no es válida.");
        }

        long idAccion = obtenerOCrearAccion(conexion, accion);

        try (PreparedStatement ps = conexion.prepareStatement(SQL_INSERTAR_EVENTO)) {
            ps.setLong(1, idEmpresa);
            ps.setLong(2, idUsuario);
            ps.setLong(3, idAccion);
            ps.setString(4, entidad);
            ps.setLong(5, idEntidad);
            ps.setString(6, detalle);
            ps.executeUpdate();
        }
    }

    /**
     * Registra un suceso en su propia transacción. Para operaciones que no
     * comparten conexión con la escritura auditada.
     */
    public void registrar(long idEmpresa, long idUsuario, String accion,
                          String entidad, long idEntidad, String detalle) {

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                registrar(conexion, idEmpresa, idUsuario, accion, entidad, idEntidad, detalle);
                conexion.commit();
            } catch (SQLException e) {
                try {
                    conexion.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw e;
            } catch (RuntimeException e) {
                try {
                    conexion.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw e;
            } finally {
                try {
                    conexion.setAutoCommit(autoCommitOriginal);
                } catch (SQLException ignored) {
                    // La conexión se cierra igualmente.
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar la auditoría", e);
        }
    }

    private long obtenerOCrearAccion(Connection conexion, String accion)
            throws SQLException {

        try (PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_ACCION)) {
            ps.setString(1, accion);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("id_accion");
                }
            }
        }

        try (PreparedStatement ps = conexion.prepareStatement(SQL_INSERTAR_ACCION)) {
            ps.setString(1, accion);
            ps.setString(2, "Acción de auditoría: " + accion);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("No se pudo crear la acción de auditoría.");
                }
                return rs.getLong("id_accion");
            }
        }
    }
}
