package dao;

import config.ConexionBD;
import model.mainmodels.RolUsuario;
import model.mainmodels.Usuario;
import security.PasswordHasher;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de la vista de Administración.
 *
 * Gestiona los usuarios de la empresa de la sesión: alta, consulta,
 * actualización, baja lógica y restablecimiento de contraseña. La contraseña se
 * recibe en texto plano y se guarda con BCrypt; el hash nunca se lee ni se
 * expone en el modelo.
 *
 * <p>La tabla {@code usuario} no tiene columnas de permisos por módulo,
 * último acceso ni nombre completo. La vista muestra esos datos, pero este DAO
 * no puede persistirlos hasta que se agreguen al esquema.</p>
 */
public class AdminJdbcDAO {

    private final AuditoriaJdbcDAO auditoria = new AuditoriaJdbcDAO();

    private static final String SQL_SELECT_USUARIO =
            "SELECT u.id_usuario, u.nombre_usuario, u.correo, u.id_empresa, u.rol, " +
            "u.activo, u.creado_en, e.nombre_empresa, " +
            "ee.nombre_estado AS estado_empresa " +
            "FROM usuario u " +
            "INNER JOIN empresa e ON e.id_empresa = u.id_empresa " +
            "INNER JOIN estado_empresa ee ON ee.id_estado = e.estado_empresa";

    private static final String SQL_LISTAR_USUARIOS =
            SQL_SELECT_USUARIO +
            " WHERE u.id_empresa = ? ORDER BY u.nombre_usuario";

    private static final String SQL_BUSCAR_USUARIO =
            SQL_SELECT_USUARIO + " WHERE u.id_usuario = ? AND u.id_empresa = ?";

    private static final String SQL_INSERTAR_USUARIO =
            "INSERT INTO usuario(nombre_usuario, passwd, correo, id_empresa, rol, activo) " +
            "VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR_USUARIO =
            "UPDATE usuario SET nombre_usuario = ?, correo = ?, rol = ?, activo = ? " +
            "WHERE id_usuario = ? AND id_empresa = ?";

    private static final String SQL_ACTUALIZAR_ESTADO_USUARIO =
            "UPDATE usuario SET activo = ? WHERE id_usuario = ? AND id_empresa = ?";

    private static final String SQL_ACTUALIZAR_PASSWORD =
            "UPDATE usuario SET passwd = ? WHERE id_usuario = ? AND id_empresa = ?";

    private static final String SQL_DESACTIVAR_USUARIO =
            "UPDATE usuario SET activo = false " +
            "WHERE id_usuario = ? AND id_empresa = ? AND activo = true";

    private static final String SQL_EXISTE_NOMBRE_USUARIO =
            "SELECT 1 FROM usuario " +
            "WHERE id_empresa = ? AND lower(nombre_usuario) = lower(?) " +
            "AND id_usuario <> ? LIMIT 1";

    // ---------------------------------------------------------------------
    // CRUD de usuarios
    // ---------------------------------------------------------------------

    /**
     * Crea un usuario con contraseña hasheada. El {@code idEmpresa} se recibe
     * desde la sesión; nunca desde la vista.
     */
    public long registrarUsuario(Usuario usuario, String passwordPlano, long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        if (usuario == null) {
            throw new IllegalArgumentException("El usuario no puede ser nulo.");
        }
        usuario.validar();
        validarPassword(passwordPlano);

        String rol = RolUsuario.normalizar(usuario.getRol());
        usuario.setRol(rol);

        String hash = PasswordHasher.hash(passwordPlano);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                validarNombreUsuarioDisponible(
                        conexion, usuario.getNombreUsuario(), idEmpresa, 0);

                long idUsuario;
                try (PreparedStatement ps = conexion.prepareStatement(
                        SQL_INSERTAR_USUARIO, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, usuario.getNombreUsuario().trim());
                    ps.setString(2, hash);
                    ps.setString(3, usuario.getCorreo().trim());
                    ps.setLong(4, idEmpresa);
                    ps.setString(5, rol);
                    ps.setBoolean(6, usuario.isActivo());
                    ps.executeUpdate();

                    idUsuario = obtenerIdGenerado(ps, "usuario");
                }

                auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CREAR,
                        AuditoriaJdbcDAO.ENTIDAD_USUARIO, idUsuario,
                        "Usuario creado: " + usuario.getNombreUsuario());

                conexion.commit();
                usuario.setIdUsuario(idUsuario);
                usuario.setIdEmpresa(idEmpresa);
                return idUsuario;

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
            throw new RuntimeException("Error al registrar el usuario", e);
        }
    }

    public List<Usuario> listarUsuarios(long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        List<Usuario> usuarios = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_USUARIOS)) {

            ps.setLong(1, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    usuarios.add(mapearUsuario(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar los usuarios", e);
        }

        return usuarios;
    }

    public Usuario buscarUsuarioPorId(long idUsuario, long idEmpresa) {
        if (idUsuario <= 0) {
            throw new IllegalArgumentException("El id_usuario debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_USUARIO)) {

            ps.setLong(1, idUsuario);
            ps.setLong(2, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapearUsuario(rs) : null;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar el usuario", e);
        }
    }

    /**
     * Actualiza nombre, correo, rol y estado. La contraseña se cambia con
     * {@link #restablecerContrasena(long, String, long)}.
     */
    public boolean actualizarUsuario(Usuario usuario, long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        if (usuario == null) {
            throw new IllegalArgumentException("El usuario no puede ser nulo.");
        }
        if (usuario.getIdUsuario() <= 0) {
            throw new IllegalArgumentException("El id_usuario debe ser mayor que cero.");
        }
        usuario.validar();

        String rol = RolUsuario.normalizar(usuario.getRol());
        usuario.setRol(rol);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                validarNombreUsuarioDisponible(
                        conexion, usuario.getNombreUsuario(), idEmpresa,
                        usuario.getIdUsuario());

                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ACTUALIZAR_USUARIO)) {
                    ps.setString(1, usuario.getNombreUsuario().trim());
                    ps.setString(2, usuario.getCorreo().trim());
                    ps.setString(3, rol);
                    ps.setBoolean(4, usuario.isActivo());
                    ps.setLong(5, usuario.getIdUsuario());
                    ps.setLong(6, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ACTUALIZAR,
                            AuditoriaJdbcDAO.ENTIDAD_USUARIO, usuario.getIdUsuario(),
                            "Usuario actualizado: " + usuario.getNombreUsuario());
                }

                conexion.commit();
                if (filas > 0) {
                    usuario.setIdEmpresa(idEmpresa);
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
            throw new RuntimeException("Error al actualizar el usuario", e);
        }
    }

    public boolean cambiarEstadoUsuario(long idUsuario, boolean activo, long idEmpresa) {
        if (idUsuario <= 0) {
            throw new IllegalArgumentException("El id_usuario debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ACTUALIZAR_ESTADO_USUARIO)) {
                    ps.setBoolean(1, activo);
                    ps.setLong(2, idUsuario);
                    ps.setLong(3, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CAMBIAR_ESTADO,
                            AuditoriaJdbcDAO.ENTIDAD_USUARIO, idUsuario,
                            "Estado del usuario actualizado");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw new RuntimeException("Error al cambiar el estado del usuario", e);
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al cambiar el estado del usuario", e);
        }
    }

    /** Restablece la contraseña con BCrypt. */
    public boolean restablecerContrasena(long idUsuario, String passwordPlano,
                                         long idEmpresa) {
        if (idUsuario <= 0) {
            throw new IllegalArgumentException("El id_usuario debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);
        validarPassword(passwordPlano);

        String hash = PasswordHasher.hash(passwordPlano);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ACTUALIZAR_PASSWORD)) {
                    ps.setString(1, hash);
                    ps.setLong(2, idUsuario);
                    ps.setLong(3, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ACTUALIZAR,
                            AuditoriaJdbcDAO.ENTIDAD_USUARIO, idUsuario,
                            "Contraseña restablecida");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw new RuntimeException("Error al restablecer la contraseña", e);
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al restablecer la contraseña", e);
        }
    }

    /** Baja lógica: {@code activo = false}. */
    public boolean eliminarUsuario(long idUsuario, long idEmpresa) {
        if (idUsuario <= 0) {
            throw new IllegalArgumentException("El id_usuario debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_DESACTIVAR_USUARIO)) {
                    ps.setLong(1, idUsuario);
                    ps.setLong(2, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ELIMINAR,
                            AuditoriaJdbcDAO.ENTIDAD_USUARIO, idUsuario,
                            "Usuario dado de baja");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw new RuntimeException("Error al dar de baja al usuario", e);
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al dar de baja al usuario", e);
        }
    }

    // ---------------------------------------------------------------------
    // Validaciones contra la BD
    // ---------------------------------------------------------------------

    private void validarNombreUsuarioDisponible(Connection conexion, String nombreUsuario,
                                                 long idEmpresa, long idExcluir)
            throws SQLException {

        try (PreparedStatement ps =
                     conexion.prepareStatement(SQL_EXISTE_NOMBRE_USUARIO)) {
            ps.setLong(1, idEmpresa);
            ps.setString(2, nombreUsuario.trim());
            ps.setLong(3, idExcluir);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalArgumentException(
                            "Ya existe un usuario con ese nombre en la empresa.");
                }
            }
        }
    }

    private void validarPassword(String passwordPlano) {
        if (passwordPlano == null || passwordPlano.length() < 8) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener al menos 8 caracteres.");
        }
        if (passwordPlano.length() > 72) {
            throw new IllegalArgumentException(
                    "La contraseña supera el máximo permitido por BCrypt (72 caracteres).");
        }
    }

    // ---------------------------------------------------------------------
    // Mapeo y utilidades
    // ---------------------------------------------------------------------

    private Usuario mapearUsuario(ResultSet rs) throws SQLException {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(rs.getLong("id_usuario"));
        usuario.setNombreUsuario(rs.getString("nombre_usuario"));
        usuario.setCorreo(rs.getString("correo"));
        usuario.setIdEmpresa(rs.getLong("id_empresa"));
        usuario.setRol(rs.getString("rol"));
        usuario.setActivo(rs.getBoolean("activo"));
        usuario.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
        usuario.setNombreEmpresa(rs.getString("nombre_empresa"));
        usuario.setEstadoEmpresa(rs.getString("estado_empresa"));
        return usuario;
    }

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
                    "La empresa asociada al usuario no existe.", e);
        }
        if ("23505".equals(e.getSQLState())) {
            return new IllegalArgumentException(
                    "Ya existe un usuario con esos datos en la empresa.", e);
        }
        if ("22001".equals(e.getSQLState())) {
            return new IllegalArgumentException(
                    "Uno de los textos del usuario supera el largo permitido por la base de datos.",
                    e);
        }
        return new RuntimeException("Error al " + accion + " el usuario", e);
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
