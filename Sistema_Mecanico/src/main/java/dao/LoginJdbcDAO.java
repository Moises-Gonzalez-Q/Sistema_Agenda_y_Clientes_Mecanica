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

public class LoginJdbcDAO {

    public SesionUsuario validarLogin(UsuarioLogin usuarioLogin) {
        String sql = "SELECT u.id_usuario, u.nombre_usuario, u.passwd, " +
                "e.id_empresa, e.nombre_empresa, e.estado_empresa, " +
                "e.fecha_ultimo_pago, e.fecha_vencimiento " +
                "FROM usuario u " +
                "INNER JOIN empresa e ON u.id_empresa = e.id_empresa " +
                "WHERE e.nombre_empresa = ? " +
                "AND u.nombre_usuario = ?";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setString(1, usuarioLogin.getNombreEmpresa());
            ps.setString(2, usuarioLogin.getNombreUsuario());

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                String hashGuardado = rs.getString("passwd");

                if (!PasswordHasher.verify(usuarioLogin.getPassword(), hashGuardado)) {
                    return null;
                }

                long idEmpresa = rs.getLong("id_empresa");
                long estadoEmpresa = rs.getLong("estado_empresa");

                Date sqlFechaPago = rs.getDate("fecha_ultimo_pago");
                Date sqlFechaVencimiento = rs.getDate("fecha_vencimiento");

                LocalDate fechaUltimoPago = (sqlFechaPago != null) ? sqlFechaPago.toLocalDate() : null;
                LocalDate fechaVencimiento = (sqlFechaVencimiento != null) ? sqlFechaVencimiento.toLocalDate() : null;

                if (estadoEmpresa == SesionUsuario.ESTADO_ACTIVO
                        && fechaVencimiento != null
                        && LocalDate.now().isAfter(fechaVencimiento)) {

                    marcarEmpresaComoImpaga(conexion, idEmpresa);
                    estadoEmpresa = SesionUsuario.ESTADO_IMPAGO;
                }

                return new SesionUsuario(
                        rs.getLong("id_usuario"),
                        rs.getString("nombre_usuario"),
                        idEmpresa,
                        rs.getString("nombre_empresa"),
                        estadoEmpresa,
                        fechaUltimoPago,
                        fechaVencimiento
                );
            }

        } catch (Exception e) {
            throw new RuntimeException("Error al validar el inicio de sesión", e);
        }
    }

    private void marcarEmpresaComoImpaga(Connection conexion, long idEmpresa) throws SQLException {
        String sqlUpdate = "UPDATE empresa SET estado_empresa = ? WHERE id_empresa = ?";
        try (PreparedStatement psUpdate = conexion.prepareStatement(sqlUpdate)) {
            psUpdate.setLong(1, SesionUsuario.ESTADO_IMPAGO);
            psUpdate.setLong(2, idEmpresa);
            psUpdate.executeUpdate();
        }
    }
}