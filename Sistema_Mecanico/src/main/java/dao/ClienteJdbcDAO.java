package dao;

import config.ConexionBD;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.login.UsuarioLogin;
import model.mainmodels.Automovil;
import model.mainmodels.Cliente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO de clientes.
 *
 * La lógica CRUD de automóviles vive en {@link VehiculoJdbcDAO}; este DAO
 * la usa para adjuntar los automóviles de cada cliente y para el alta
 * conjunta cliente + automóvil.
 */
public class ClienteJdbcDAO {

    private static final String SQL_INSERT_CLIENTE =
            "INSERT INTO cliente(nombre, numero_telefono, correo, direccion, rut, id_empresa) " +
            "VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SQL_BUSCAR_EMPRESA =
            "SELECT id_empresa FROM empresa WHERE nombre_empresa = ? ORDER BY id_empresa LIMIT 1";

    private static final String SQL_LISTAR_CLIENTES =
            "SELECT c.id_cliente, c.id_empresa, c.nombre, c.numero_telefono, c.correo, " +
            "c.direccion, c.rut, c.activo, " +
            "       c.creado_en, " +
            "       (SELECT max(ot.fecha_ingreso) " +
            "          FROM vehiculo v " +
            "          INNER JOIN orden_trabajo ot ON ot.id_vehiculo = v.id_vehiculo " +
            "         WHERE v.id_cliente = c.id_cliente) AS ultima_visita " +
            "FROM cliente c WHERE c.id_empresa = ? AND c.activo = true ORDER BY c.nombre";

    private static final String SQL_BUSCAR_CLIENTE_ACTIVO =
            "SELECT c.id_cliente, c.id_empresa, c.nombre, c.numero_telefono, c.correo, " +
            "c.direccion, c.rut, c.activo, " +
            "       c.creado_en, " +
            "       (SELECT max(ot.fecha_ingreso) " +
            "          FROM vehiculo v " +
            "          INNER JOIN orden_trabajo ot ON ot.id_vehiculo = v.id_vehiculo " +
            "         WHERE v.id_cliente = c.id_cliente) AS ultima_visita " +
            "FROM cliente c " +
            "WHERE c.id_cliente = ? AND c.id_empresa = ? AND c.activo = true";

    private final VehiculoJdbcDAO vehiculoJdbcDAO = new VehiculoJdbcDAO();
    private final AuditoriaJdbcDAO auditoria = new AuditoriaJdbcDAO();

    // ---------------------------------------------------------------------
    // Registro de cliente
    // ---------------------------------------------------------------------

    public long registrarCliente(Cliente cliente, long idEmpresa) {
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                long idCliente = insertarCliente(conexion, cliente, idEmpresa);

                auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CREAR,
                        AuditoriaJdbcDAO.ENTIDAD_CLIENTE, idCliente,
                        "Cliente creado: " + cliente.getNombre());

                conexion.commit();
                return idCliente;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw new RuntimeException("Error al registrar el cliente", e);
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
        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar el cliente", e);
        }
    }

    public long registrarCliente(Cliente cliente, SesionUsuario sesion) {
        if (sesion == null) {
            throw new IllegalStateException("No hay una sesión activa para obtener la empresa.");
        }
        return registrarCliente(cliente, sesion.getIdEmpresa());
    }

    public long registrarCliente(Cliente cliente, UsuarioLogin usuarioLogin) {
        return registrarCliente(cliente, resolverIdEmpresa(usuarioLogin));
    }

    // ---------------------------------------------------------------------
    // Consulta de clientes de la empresa activa
    // ---------------------------------------------------------------------

    public List<Cliente> listarClientes(long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        List<Cliente> clientes = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_CLIENTES)) {

            ps.setLong(1, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    clientes.add(mapearCliente(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar los clientes", e);
        }

        List<Automovil> automoviles = vehiculoJdbcDAO.listarPorEmpresa(idEmpresa);
        Map<Long, List<Automovil>> porCliente = new HashMap<>();

        for (Automovil automovil : automoviles) {
            porCliente.computeIfAbsent(automovil.getIdCliente(), clave -> new ArrayList<>())
                    .add(automovil);
        }

        for (Cliente cliente : clientes) {
            cliente.setAutomoviles(porCliente.getOrDefault(cliente.getIdCliente(), new ArrayList<>()));
        }

        return clientes;
    }

    public List<Cliente> listarClientes(SesionUsuario sesion) {
        if (sesion == null) {
            throw new IllegalStateException("No hay una sesión activa para obtener la empresa.");
        }
        return listarClientes(sesion.getIdEmpresa());
    }

    public List<Cliente> listarClientesActivos(long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        List<Cliente> clientes = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_CLIENTES)) {

            ps.setLong(1, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    clientes.add(mapearCliente(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar los clientes activos", e);
        }

        return clientes;
    }

    public Cliente buscarClienteActivo(long idCliente, long idEmpresa) {
        if (idCliente <= 0) {
            throw new IllegalArgumentException("El id_cliente debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_CLIENTE_ACTIVO)) {

            ps.setLong(1, idCliente);
            ps.setLong(2, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapearCliente(rs) : null;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar el cliente activo", e);
        }
    }

    private Cliente mapearCliente(ResultSet rs) throws SQLException {
        Cliente cliente = new Cliente();
        cliente.setIdCliente(rs.getLong("id_cliente"));
        cliente.setIdEmpresa(rs.getLong("id_empresa"));
        cliente.setNombre(rs.getString("nombre"));

        int telefono = rs.getInt("numero_telefono");
        cliente.setNumeroTelefono(rs.wasNull() ? null : telefono);

        cliente.setCorreo(rs.getString("correo"));
        cliente.setDireccion(rs.getString("direccion"));
        cliente.setRut(rs.getString("rut"));
        cliente.setActivo(rs.getBoolean("activo"));

        java.sql.Date ultimaVisita = rs.getDate("ultima_visita");
        cliente.setUltimaVisita(ultimaVisita == null ? null : ultimaVisita.toLocalDate());
        cliente.setCreadoEn(rs.getObject("creado_en", java.time.OffsetDateTime.class));
        return cliente;
    }

    // ---------------------------------------------------------------------
    // Alta conjunta cliente + automóvil (transacción)
    // ---------------------------------------------------------------------

    public RegistroClienteAutomovil registrarClienteConAutomovil(
            Cliente cliente, Automovil automovil, long idEmpresa) {

        validarIdEmpresa(idEmpresa);
        if (automovil == null) {
            throw new IllegalArgumentException("El automóvil no puede ser nulo.");
        }
        automovil.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                long idCliente = insertarCliente(conexion, cliente, idEmpresa);
                long idAutomovil = vehiculoJdbcDAO.insertar(conexion, automovil, idCliente);

                auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CREAR,
                        AuditoriaJdbcDAO.ENTIDAD_CLIENTE, idCliente,
                        "Cliente creado: " + cliente.getNombre());
                auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CREAR,
                        AuditoriaJdbcDAO.ENTIDAD_VEHICULO, idAutomovil,
                        "Vehículo creado: " + automovil.patenteNormalizada());

                conexion.commit();
                return new RegistroClienteAutomovil(idCliente, idAutomovil);

            } catch (SQLException e) {
                rollback(conexion, e);
                throw new RuntimeException("Error al registrar el cliente y el automóvil", e);
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                try {
                    conexion.setAutoCommit(autoCommitOriginal);
                } catch (SQLException ignored) {
                    // La conexión se cierra igualmente al salir del try-with-resources.
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar el cliente y el automóvil", e);
        }
    }

    public RegistroClienteAutomovil registrarClienteConAutomovil(
            Cliente cliente, Automovil automovil, SesionUsuario sesion) {

        if (sesion == null) {
            throw new IllegalStateException("No hay una sesión activa para obtener la empresa.");
        }
        return registrarClienteConAutomovil(cliente, automovil, sesion.getIdEmpresa());
    }

    public RegistroClienteAutomovil registrarClienteConAutomovil(
            Cliente cliente, Automovil automovil, UsuarioLogin usuarioLogin) {

        return registrarClienteConAutomovil(cliente, automovil, resolverIdEmpresa(usuarioLogin));
    }

    // ---------------------------------------------------------------------
    // Inserción de cliente y resolución de empresa
    // ---------------------------------------------------------------------

    private long insertarCliente(Connection conexion, Cliente cliente, long idEmpresa)
            throws SQLException {

        if (cliente == null) {
            throw new IllegalArgumentException("El cliente no puede ser nulo.");
        }
        cliente.validar();

        try (PreparedStatement ps = conexion.prepareStatement(
                SQL_INSERT_CLIENTE, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, cliente.getNombre());
            ps.setInt(2, cliente.getNumeroTelefono());
            ps.setString(3, cliente.getCorreo());
            ps.setString(4, cliente.getDireccion());
            ps.setString(5, cliente.getRut());
            ps.setLong(6, idEmpresa);

            ps.executeUpdate();
            long idCliente = obtenerIdGenerado(ps, "cliente");
            cliente.setIdCliente(idCliente);
            cliente.setIdEmpresa(idEmpresa);
            return idCliente;
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new IllegalArgumentException(
                        "Ya existe un cliente con ese RUT en la empresa.", e);
            }
            throw e;
        }
    }

    private long obtenerIdGenerado(PreparedStatement ps, String entidad) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new SQLException("No se pudo obtener el ID generado de " + entidad + ".");
            }
            return keys.getLong(1);
        }
    }

    private long resolverIdEmpresa(UsuarioLogin usuarioLogin) {
        if (usuarioLogin == null || estaVacio(usuarioLogin.getNombreEmpresa())) {
            throw new IllegalArgumentException("El usuario no tiene una empresa asociada.");
        }

        SesionUsuario sesion = GestorSesion.obtenerSesion();
        if (sesion != null
                && usuarioLogin.getNombreEmpresa().equalsIgnoreCase(sesion.getNombreEmpresa())) {
            return sesion.getIdEmpresa();
        }

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_EMPRESA)) {

            ps.setString(1, usuarioLogin.getNombreEmpresa());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("id_empresa");
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al obtener la empresa del usuario", e);
        }

        throw new IllegalArgumentException(
                "No existe una empresa con el nombre: " + usuarioLogin.getNombreEmpresa());
    }

    private void rollback(Connection conexion, Exception causa) {
        try {
            conexion.rollback();
        } catch (SQLException rollbackEx) {
            causa.addSuppressed(rollbackEx);
        }
    }

    // ---------------------------------------------------------------------
    // Validaciones
    // ---------------------------------------------------------------------

    private void validarIdEmpresa(long idEmpresa) {
        if (idEmpresa <= 0) {
            throw new IllegalArgumentException("El id_empresa debe ser mayor que cero.");
        }
    }

    private boolean estaVacio(String valor) {
        return valor == null || valor.trim().isEmpty();
    }

    // ---------------------------------------------------------------------
    // DTOs y resultado
    // ---------------------------------------------------------------------

    public static class RegistroClienteAutomovil {
        private final long idCliente;
        private final long idAutomovil;

        public RegistroClienteAutomovil(long idCliente, long idAutomovil) {
            this.idCliente = idCliente;
            this.idAutomovil = idAutomovil;
        }

        public long getIdCliente() { return idCliente; }
        public long getIdAutomovil() { return idAutomovil; }
    }
}
