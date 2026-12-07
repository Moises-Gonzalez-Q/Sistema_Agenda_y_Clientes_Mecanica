package dao;

import config.ConexionBD;
import model.signup.EmpresaSignUp;
import model.signup.UsuarioSignUp;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class SignUpJdbcDAO {


    // TRUE = NOMBRE VÁLIDO (NO EXISTE EL NOMBRE EN LA DB)
    // FALSE = NOMBRE NO VÁLIDO (NOMBRE YA EXISTE EN LA DB)
    public boolean validarDisponibilidadEmpresa(EmpresaSignUp empresaSignUp)
    {
        String sql = "SELECT nombre_empresa" +
                "  FROM empresa " +
                "  WHERE nombre_empresa = ?";

    try (Connection conexion = ConexionBD.obtenerConexion();
         PreparedStatement ps = conexion.prepareStatement(sql)
    )
    {

        ps.setString(1,empresaSignUp.getNombreEmpresa());

        try (ResultSet rs = ps.executeQuery())
        {

            return !rs.next();

        }

    } catch (Exception e) {
        throw new RuntimeException(e);
    }

    }

    //TRUE = LOS DATOS DE EMPRESA Y USUARIO SE INGRESARON CORRECTAMENTE
    //FALSE= LOS DATOS DE EMPRESA O SUARIO DIERON PROBLEMA.
    //LOS THROWS INDICARÁN CUÁL FUE EL ERROR
    public boolean SignUpEmpresaUsuario(EmpresaSignUp empresa, UsuarioSignUp usuario) {

        String sqlEmpresa = "INSERT INTO empresa(nombre_empresa,razon_social,correo)" +
                "VALUES(?,?,?)";

        String sqlUsuario = "INSERT INTO usuario(nombre_usuario,passwd,correo,id_empresa)" +
                "  VALUES(?,?,?,?)";

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            //setAutoCommit(FALSE) = TRANSACCION MANUAL, TODO SERA TEMPORAL HASTA QUE SE VALIDE
            // QUE TODO EL BLOQUE SE EJECUTA CORRECTAMENTE

            conexion.setAutoCommit(false);

            try (PreparedStatement psEmpresa = conexion.prepareStatement(sqlEmpresa);
                 PreparedStatement psUsuario = conexion.prepareStatement(sqlUsuario)) {
                //INSERSION DE EMPRESA
                psEmpresa.setString(1, empresa.getNombreEmpresa());
                psEmpresa.setString(2, empresa.getRazonSocial());
                psEmpresa.setString(3, empresa.getCorreo());
                psEmpresa.executeUpdate();


                //RECUPERAR ID GENERADO PARA EMPRESA
                int idEmpresaGenerado;
                try (ResultSet rsKeys = psEmpresa.getGeneratedKeys()) {
                    if (rsKeys.next()) {
                        idEmpresaGenerado = rsKeys.getInt(1);
                    } else {
                        throw new SQLException("No se pudo obtener el ID generado de la empresa");
                    }

                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }

                //INSERSION DE USUARIO
                psUsuario.setString(1, usuario.getNombreUsuario());
                psUsuario.setString(2, usuario.getPasswd());
                psUsuario.setString(3, usuario.getCorreo());
                psUsuario.setInt(4, idEmpresaGenerado);
                psUsuario.executeUpdate();

                conexion.commit();
                return true;


            } catch (SQLException e) {
                conexion.rollback();
                throw e;
            }


        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar empresa y usuario",e);
        }

    }


}
