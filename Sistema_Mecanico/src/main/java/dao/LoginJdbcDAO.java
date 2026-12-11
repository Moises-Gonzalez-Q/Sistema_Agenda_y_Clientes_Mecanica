package dao;

import config.ConexionBD;
import model.login.SesionUsuario;
import model.login.UsuarioLogin;
import security.PasswordHasher;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public class LoginJdbcDAO {

    public SesionUsuario validarLogin(UsuarioLogin usuarioLogin) {
        new SuscripcionJdbcDAO().actualizarVencidas();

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

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                if (!rs.getBoolean("activo")) {
                    return null;
                }

                String hashGuardado = rs.getString("passwd");

                if (!PasswordHasher.verify(usuarioLogin.getPassword(), hashGuardado)) {
                    return null;
                }

                Date sqlFechaPago = rs.getDate("fecha_ultimo_pago");
                LocalDate fechaUltimoPago = (sqlFechaPago != null) ? sqlFechaPago.toLocalDate() : null;
                OffsetDateTime horaUltimoPago = rs.getObject("hora_ultimo_pago", OffsetDateTime.class);

                return new SesionUsuario(
                        rs.getLong("id_usuario"),
                        rs.getString("nombre_usuario"),
                        rs.getLong("id_empresa"),
                        rs.getString("nombre_empresa"),
                        rs.getLong("estado_empresa"),
                        fechaUltimoPago,
                        horaUltimoPago
                );
            }

        } catch (Exception e) {
            throw new RuntimeException("Error al validar el inicio de sesión", e);
        }
    }
}
