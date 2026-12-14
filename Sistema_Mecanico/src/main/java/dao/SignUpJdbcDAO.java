package dao;

import config.ConexionBD;
import model.signup.EmpresaSignUp;
import model.signup.UsuarioSignUp;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import security.PasswordHasher;
import java.sql.Statement;

public class SignUpJdbcDAO {
    private static final long ESTADO_EMPRESA_NUEVO = 1L;

    private final AuditoriaJdbcDAO auditoria = new AuditoriaJdbcDAO();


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
    public boolean RegistrarEmpresaUsuario(EmpresaSignUp empresa, UsuarioSignUp usuario) {

        String sqlEmpresa =
                "INSERT INTO empresa(nombre_empresa, razon_social, correo, estado_empresa) " +
                        "VALUES (?, ?, ?, ?)";

        String sqlUsuario =
                "INSERT INTO usuario(nombre_usuario, passwd, correo, id_empresa, rol) " +
                        "VALUES (?, ?, ?, ?, 'admin')";

        String hash = PasswordHasher.hash(usuario.getPasswd());


        try (Connection conexion = ConexionBD.obtenerConexion()) {
            //setAutoCommit(FALSE) = TRANSACCION MANUAL, TODO SERA TEMPORAL HASTA QUE SE VALIDE
            // QUE TODO EL BLOQUE SE EJECUTA CORRECTAMENTE

            conexion.setAutoCommit(false);

            try (PreparedStatement psEmpresa = conexion.prepareStatement(
                        sqlEmpresa, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement psUsuario = conexion.prepareStatement(
                        sqlUsuario, Statement.RETURN_GENERATED_KEYS)) {
                //INSERSION DE EMPRESA
                psEmpresa.setString(1, empresa.getNombreEmpresa());
                psEmpresa.setString(2, empresa.getRazonSocial());
                psEmpresa.setString(3, empresa.getCorreo());
                psEmpresa.setLong(4,ESTADO_EMPRESA_NUEVO);
                psEmpresa.executeUpdate();


                //RECUPERAR ID GENERADO PARA EMPRESA
                long idEmpresaGenerado;

                try (ResultSet rsKeys = psEmpresa.getGeneratedKeys()) {
                    if (!rsKeys.next()) {
                        throw new SQLException("No se pudo obtener el ID generado de la empresa");
                    }
                    idEmpresaGenerado = rsKeys.getLong(1);
                }

                //INSERSION DE USUARIO
                psUsuario.setString(1, usuario.getNombreUsuario());
                psUsuario.setString(2, hash);
                psUsuario.setString(3, usuario.getCorreo());
                psUsuario.setLong(4, idEmpresaGenerado);
                psUsuario.executeUpdate();

                //RECUPERAR ID GENERADO PARA USUARIO
                long idUsuarioGenerado;

                try (ResultSet rsKeys = psUsuario.getGeneratedKeys()) {
                    if (!rsKeys.next()) {
                        throw new SQLException("No se pudo obtener el ID generado del usuario");
                    }
                    idUsuarioGenerado = rsKeys.getLong(1);
                }

                //AUDITORIA DE LA EMPRESA Y DEL USUARIO EN LA MISMA TRANSACCION
                auditoria.registrar(conexion, idEmpresaGenerado, idUsuarioGenerado,
                        AuditoriaJdbcDAO.ACCION_CREAR,
                        AuditoriaJdbcDAO.ENTIDAD_EMPRESA,
                        idEmpresaGenerado,
                        "Empresa registrada: " + empresa.getNombreEmpresa());

                auditoria.registrar(conexion, idEmpresaGenerado, idUsuarioGenerado,
                        AuditoriaJdbcDAO.ACCION_CREAR,
                        AuditoriaJdbcDAO.ENTIDAD_USUARIO,
                        idUsuarioGenerado,
                        "Usuario administrador registrado: " + usuario.getNombreUsuario());

                conexion.commit();
                return true;


            } catch (Exception e) {
                try {
                    conexion.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw new RuntimeException("Error al registrar empresa y usuario", e);
            }


        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar empresa y usuario",e);
        }

    }


}
