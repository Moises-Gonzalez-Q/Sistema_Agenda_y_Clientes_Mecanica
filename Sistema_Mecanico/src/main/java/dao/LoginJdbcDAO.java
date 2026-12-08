package dao;

import config.ConexionBD;
import model.login.SesionUsuario;
import model.login.UsuarioLogin;
import security.PasswordHasher;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class LoginJdbcDAO {

    public SesionUsuario validarLogin(UsuarioLogin usuarioLogin) {
        String sql = "SELECT u.id_usuario, u.nombre_usuario, u.passwd, " +
                "e.id_empresa, e.nombre_empresa, e.estado_empresa " +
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

                return new SesionUsuario(
                        rs.getLong("id_usuario"),
                        rs.getString("nombre_usuario"),
                        rs.getLong("id_empresa"),
                        rs.getString("nombre_empresa"),
                        rs.getLong("estado_empresa")
                );
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
