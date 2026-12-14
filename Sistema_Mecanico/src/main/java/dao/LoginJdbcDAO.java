package dao;

import config.ConexionBD;
import model.login.SesionUsuario;
import model.login.UsuarioLogin;
import security.PasswordHasher;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * DAO de autenticación.
 *
 * <p>El login exitoso y los intentos fallidos de usuarios existentes quedan
 * registrados en {@code evento_historial} con acción {@code login} o
 * {@code login fallido}. Si la empresa o el usuario no existen, no hay un
 * {@code id_empresa}/{@code id_usuario} válido para la auditoría (ambos son
 * obligatorios), así que el intento se registra solo en el log de la
 * aplicación; no se inventan identificadores ni se atribuye el intento a otra
 * empresa.</p>
 */
public class LoginJdbcDAO {

    private static final Logger LOGGER = Logger.getLogger(LoginJdbcDAO.class.getName());

    private final AuditoriaJdbcDAO auditoria = new AuditoriaJdbcDAO();

    public SesionUsuario validarLogin(UsuarioLogin usuarioLogin) {
        String sql = "SELECT u.id_usuario, u.nombre_usuario, u.passwd, u.activo, " +
                "e.id_empresa, e.nombre_empresa, e.estado_empresa, " +
                "e.fecha_ultimo_pago, e.hora_ultimo_pago " +
                "FROM usuario u " +
                "INNER JOIN empresa e ON u.id_empresa = e.id_empresa " +
                "WHERE e.nombre_empresa = ? " +
                "AND u.nombre_usuario = ?";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setString(1, usuarioLogin.getNombreEmpresa());
            ps.setString(2, usuarioLogin.getNombreUsuario());

            long idUsuario;
            long idEmpresa;
            boolean activo;
            String hashGuardado;
            String nombreUsuario;
            String nombreEmpresa;
            long estadoEmpresa;
            LocalDate fechaUltimoPago;
            OffsetDateTime horaUltimoPago;

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    LOGGER.warning(
                            "Intento de inicio de sesión con empresa o usuario inexistente.");
                    return null;
                }

                idUsuario = rs.getLong("id_usuario");
                idEmpresa = rs.getLong("id_empresa");
                activo = rs.getBoolean("activo");
                hashGuardado = rs.getString("passwd");
                nombreUsuario = rs.getString("nombre_usuario");
                nombreEmpresa = rs.getString("nombre_empresa");
                estadoEmpresa = rs.getLong("estado_empresa");

                Date sqlFechaPago = rs.getDate("fecha_ultimo_pago");
                fechaUltimoPago = sqlFechaPago == null ? null : sqlFechaPago.toLocalDate();
                horaUltimoPago = rs.getObject("hora_ultimo_pago", OffsetDateTime.class);
            }

            if (!activo) {
                registrarLoginFallido(conexion, idEmpresa, idUsuario, "usuario inactivo");
                return null;
            }

            if (!PasswordHasher.verify(usuarioLogin.getPassword(), hashGuardado)) {
                registrarLoginFallido(conexion, idEmpresa, idUsuario, "contraseña incorrecta");
                return null;
            }

            SesionUsuario sesion = new SesionUsuario(
                    idUsuario,
                    nombreUsuario,
                    idEmpresa,
                    nombreEmpresa,
                    estadoEmpresa,
                    fechaUltimoPago,
                    horaUltimoPago
            );

            registrarLoginExitoso(conexion, idEmpresa, idUsuario);
            return sesion;

        } catch (Exception e) {
            throw new RuntimeException("Error al validar el inicio de sesión", e);
        }
    }

    private void registrarLoginExitoso(Connection conexion, long idEmpresa, long idUsuario)
            throws SQLException {

        auditar(conexion, idEmpresa, idUsuario,
                AuditoriaJdbcDAO.ACCION_LOGIN,
                AuditoriaJdbcDAO.ENTIDAD_USUARIO,
                idUsuario,
                "Inicio de sesión exitoso");
    }

    private void registrarLoginFallido(Connection conexion, long idEmpresa, long idUsuario,
                                       String motivo) {

        try {
            auditar(conexion, idEmpresa, idUsuario,
                    AuditoriaJdbcDAO.ACCION_LOGIN_FALLIDO,
                    AuditoriaJdbcDAO.ENTIDAD_USUARIO,
                    idUsuario,
                    "Intento de inicio de sesión fallido: " + motivo);
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.WARNING,
                    "No se pudo registrar el intento de inicio de sesión fallido.", e);
        }
    }

    private void auditar(Connection conexion, long idEmpresa, long idUsuario,
                         String accion, String entidad, long idEntidad, String detalle)
            throws SQLException {

        boolean autoCommitOriginal = conexion.getAutoCommit();
        conexion.setAutoCommit(false);

        try {
            auditoria.registrar(conexion, idEmpresa, idUsuario,
                    accion, entidad, idEntidad, detalle);
            conexion.commit();
        } catch (SQLException e) {
            rollback(conexion, e);
            throw e;
        } catch (RuntimeException e) {
            rollback(conexion, e);
            throw e;
        } finally {
            try {
                conexion.setAutoCommit(autoCommitOriginal);
            } catch (SQLException ignored) {
                // La conexión se cierra igualmente.
            }
        }
    }

    private void rollback(Connection conexion, Exception causa) {
        try {
            conexion.rollback();
        } catch (SQLException rollbackEx) {
            causa.addSuppressed(rollbackEx);
        }
    }
}
