package dao;


import config.ConexionBD;
import model.login.UsuarioLogin;

import javax.xml.transform.Result;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class LoginJdbc {

    public boolean validarLogin(UsuarioLogin usuarioLogin) {
        String sql = "SELECT u.id_usuario " +
                "FROM usuario u " +
                "INNER JOIN empresa e ON u.id_empresa = e.id_empresa " +
                "WHERE e.nombre_empresa = ? " +
                "AND u.nombre_usuario = ? " +
                "AND u.contrasena = ?";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setString(1, usuarioLogin.getNombreEmpresa());
            ps.setString(2, usuarioLogin.getNombreUsuario());
            ps.setString(3, usuarioLogin.getPassword());

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }



}