package dao;

import config.ConexionBD;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.login.UsuarioLogin;
import model.mainmodels.Automovil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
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
            "SELECT c.id_cliente, c.nombre, c.numero_telefono, c.correo, c.direccion, c.rut " +
            "FROM cliente c WHERE c.id_empresa = ? ORDER BY c.nombre";

    private final VehiculoJdbcDAO vehiculoJdbcDAO = new VehiculoJdbcDAO();

    // ---------------------------------------------------------------------
    // Registro de cliente
    // ---------------------------------------------------------------------

    public long registrarCliente(Cliente cliente, long idEmpresa) {
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            return insertarCliente(conexion, cliente, idEmpresa);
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
                    Cliente cliente = new Cliente();
                    cliente.setIdCliente(rs.getLong("id_cliente"));
                    cliente.setNombre(rs.getString("nombre"));

                    int telefono = rs.getInt("numero_telefono");
                    cliente.setNumeroTelefono(rs.wasNull() ? null : telefono);

                    cliente.setCorreo(rs.getString("correo"));
                    cliente.setDireccion(rs.getString("direccion"));
                    cliente.setRut(rs.getString("rut"));
                    clientes.add(cliente);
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

        validarCliente(cliente);

        try (PreparedStatement ps = conexion.prepareStatement(
                SQL_INSERT_CLIENTE, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, cliente.getNombre());

            if (cliente.getNumeroTelefono() != null) {
                ps.setInt(2, cliente.getNumeroTelefono());
            } else {
                ps.setNull(2, Types.INTEGER);
            }

            ps.setString(3, cliente.getCorreo());
            ps.setString(4, cliente.getDireccion());
            ps.setString(5, cliente.getRut());
            ps.setLong(6, idEmpresa);

            ps.executeUpdate();
            return obtenerIdGenerado(ps, "cliente");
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

    private void validarCliente(Cliente cliente) {
        if (cliente == null) {
            throw new IllegalArgumentException("El cliente no puede ser nulo.");
        }
        if (estaVacio(cliente.getNombre())) {
            throw new IllegalArgumentException("El nombre del cliente es obligatorio.");
        }
        if (cliente.getNombre().length() > 100) {
            throw new IllegalArgumentException("El nombre del cliente supera los 100 caracteres.");
        }
        if (estaVacio(cliente.getRut())) {
            throw new IllegalArgumentException("El RUT del cliente es obligatorio.");
        }
        if (cliente.getRut().length() > 15) {
            throw new IllegalArgumentException("El RUT del cliente supera los 15 caracteres.");
        }
        if (cliente.getCorreo() != null && cliente.getCorreo().length() > 150) {
            throw new IllegalArgumentException("El correo del cliente supera los 150 caracteres.");
        }
        if (cliente.getDireccion() != null && cliente.getDireccion().length() > 200) {
            throw new IllegalArgumentException("La dirección del cliente supera los 200 caracteres.");
        }
        if (cliente.getNumeroTelefono() != null && cliente.getNumeroTelefono() < 0) {
            throw new IllegalArgumentException("El teléfono del cliente no puede ser negativo.");
        }
    }

    private boolean estaVacio(String valor) {
        return valor == null || valor.trim().isEmpty();
    }

    // ---------------------------------------------------------------------
    // DTOs y resultado
    // ---------------------------------------------------------------------

    public static class Cliente {
        private long idCliente;
        private List<Automovil> automoviles = new ArrayList<>();
        private String nombre;
        private Integer numeroTelefono;
        private String correo;
        private String direccion;
        private String rut;

        public Cliente() {
        }

        public Cliente(String nombre, Integer numeroTelefono, String correo,
                       String direccion, String rut) {
            this.nombre = nombre;
            this.numeroTelefono = numeroTelefono;
            this.correo = correo;
            this.direccion = direccion;
            this.rut = rut;
        }

        public long getIdCliente() { return idCliente; }
        public List<Automovil> getAutomoviles() { return automoviles; }
        public int getVehiculosAsociados() { return automoviles.size(); }
        public String getNombre() { return nombre; }
        public Integer getNumeroTelefono() { return numeroTelefono; }
        public String getCorreo() { return correo; }
        public String getDireccion() { return direccion; }
        public String getRut() { return rut; }

        public void setIdCliente(long idCliente) { this.idCliente = idCliente; }
        public void setAutomoviles(List<Automovil> automoviles) {
            this.automoviles = automoviles == null ? new ArrayList<>() : automoviles;
        }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public void setNumeroTelefono(Integer numeroTelefono) { this.numeroTelefono = numeroTelefono; }
        public void setCorreo(String correo) { this.correo = correo; }
        public void setDireccion(String direccion) { this.direccion = direccion; }
        public void setRut(String rut) { this.rut = rut; }
    }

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
