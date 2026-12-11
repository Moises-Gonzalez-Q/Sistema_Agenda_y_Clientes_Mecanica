package dao;

import config.ConexionBD;
import model.login.GestorSesion;
import model.login.SesionUsuario;
import model.login.UsuarioLogin;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO para el alta de clientes y vehículos.
 *
 * El cliente siempre se inserta con el id_empresa de la sesión activa.
 * Si se recibe un UsuarioLogin, se usa la empresa del objeto; cuando existe
 * una sesión activa con la misma empresa se reutiliza su id_empresa y, si no,
 * se resuelve por nombre contra la tabla empresa.
 */
public class ClienteJdbcDAO {

    private static final String SQL_INSERT_CLIENTE =
            "INSERT INTO cliente(nombre, numero_telefono, correo, direccion, rut, id_empresa) " +
            "VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SQL_INSERT_VEHICULO =
            "INSERT INTO vehiculo(id_marca, id_cliente, kilometraje, es_a_combustion, es_manual, " +
            "patente, anio_fabricacion, id_modelo) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_BUSCAR_EMPRESA =
            "SELECT id_empresa FROM empresa WHERE nombre_empresa = ? ORDER BY id_empresa LIMIT 1";

    private static final String SQL_LISTAR_CLIENTES =
            "SELECT c.id_cliente, c.nombre, c.numero_telefono, c.correo, c.direccion, c.rut, " +
            "(SELECT COUNT(*) FROM vehiculo v WHERE v.id_cliente = c.id_cliente) AS vehiculos " +
            "FROM cliente c WHERE c.id_empresa = ? ORDER BY c.nombre";

    // ---------------------------------------------------------------------
    // Registro de cliente
    // ---------------------------------------------------------------------

    /**
     * Registra un cliente usando explícitamente el id_empresa indicado.
     */
    public long registrarCliente(Cliente cliente, long idEmpresa) {
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            return insertarCliente(conexion, cliente, idEmpresa);
        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar el cliente", e);
        }
    }

    /**
     * Registra un cliente con la empresa de la sesión activa.
     * Es la vía recomendada cuando ya existe un login válido.
     */
    public long registrarCliente(Cliente cliente, SesionUsuario sesion) {
        if (sesion == null) {
            throw new IllegalStateException("No hay una sesión activa para obtener la empresa.");
        }
        return registrarCliente(cliente, sesion.getIdEmpresa());
    }

    /**
     * Registra un cliente con la empresa asociada al UsuarioLogin.
     * UsuarioLogin solo guarda el nombre de la empresa; el id se obtiene de la
     * sesión activa o, en su defecto, se busca en la tabla empresa.
     */
    public long registrarCliente(Cliente cliente, UsuarioLogin usuarioLogin) {
        return registrarCliente(cliente, resolverIdEmpresa(usuarioLogin));
    }

    // ---------------------------------------------------------------------
    // Registro de vehículo
    // ---------------------------------------------------------------------

    /**
     * Registra un vehículo asociado a un cliente ya existente.
     */
    public long registrarVehiculo(Vehiculo vehiculo, long idCliente) {
        if (idCliente <= 0) {
            throw new IllegalArgumentException("El id_cliente debe ser mayor que cero.");
        }

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            return insertarVehiculo(conexion, vehiculo, idCliente);
        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar el vehículo", e);
        }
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
                    cliente.setVehiculosAsociados(rs.getInt("vehiculos"));
                    clientes.add(cliente);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar los clientes", e);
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
    // Alta conjunta cliente + vehículo (transacción)
    // ---------------------------------------------------------------------

    public RegistroClienteVehiculo registrarClienteConVehiculo(
            Cliente cliente, Vehiculo vehiculo, long idEmpresa) {

        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                long idCliente = insertarCliente(conexion, cliente, idEmpresa);
                long idVehiculo = insertarVehiculo(conexion, vehiculo, idCliente);

                conexion.commit();
                return new RegistroClienteVehiculo(idCliente, idVehiculo);

            } catch (SQLException e) {
                rollback(conexion, e);
                throw new RuntimeException("Error al registrar el cliente y el vehículo", e);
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
            throw new RuntimeException("Error al registrar el cliente y el vehículo", e);
        }
    }

    public RegistroClienteVehiculo registrarClienteConVehiculo(
            Cliente cliente, Vehiculo vehiculo, SesionUsuario sesion) {

        if (sesion == null) {
            throw new IllegalStateException("No hay una sesión activa para obtener la empresa.");
        }
        return registrarClienteConVehiculo(cliente, vehiculo, sesion.getIdEmpresa());
    }

    public RegistroClienteVehiculo registrarClienteConVehiculo(
            Cliente cliente, Vehiculo vehiculo, UsuarioLogin usuarioLogin) {

        return registrarClienteConVehiculo(cliente, vehiculo, resolverIdEmpresa(usuarioLogin));
    }

    // ---------------------------------------------------------------------
    // Inserción y resolución de empresa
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

    private long insertarVehiculo(Connection conexion, Vehiculo vehiculo, long idCliente)
            throws SQLException {

        validarVehiculo(vehiculo);

        try (PreparedStatement ps = conexion.prepareStatement(
                SQL_INSERT_VEHICULO, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, vehiculo.getIdMarca());
            ps.setLong(2, idCliente);

            if (vehiculo.getKilometraje() != null) {
                ps.setInt(3, vehiculo.getKilometraje());
            } else {
                ps.setNull(3, Types.INTEGER);
            }

            ps.setString(4, vehiculo.isEsACombustion() ? "S" : "N");
            ps.setString(5, vehiculo.isEsManual() ? "S" : "N");
            ps.setString(6, vehiculo.getPatente());

            if (vehiculo.getAnioFabricacion() != null) {
                ps.setDate(7, Date.valueOf(vehiculo.getAnioFabricacion()));
            } else {
                ps.setNull(7, Types.DATE);
            }

            ps.setLong(8, vehiculo.getIdModelo());

            ps.executeUpdate();
            long idVehiculo = obtenerIdGenerado(ps, "vehículo");
            vehiculo.setIdCliente(idCliente);
            return idVehiculo;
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

        // Si la sesión activa corresponde a la misma empresa, ya tenemos el id.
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

    private void validarVehiculo(Vehiculo vehiculo) {
        if (vehiculo == null) {
            throw new IllegalArgumentException("El vehículo no puede ser nulo.");
        }
        if (vehiculo.getIdMarca() <= 0) {
            throw new IllegalArgumentException("El id_marca debe ser mayor que cero.");
        }
        if (vehiculo.getIdModelo() <= 0) {
            throw new IllegalArgumentException("El id_modelo debe ser mayor que cero.");
        }
        if (estaVacio(vehiculo.getPatente())) {
            throw new IllegalArgumentException("La patente del vehículo es obligatoria.");
        }
        if (vehiculo.getPatente().length() > 15) {
            throw new IllegalArgumentException("La patente del vehículo supera los 15 caracteres.");
        }
        if (vehiculo.getKilometraje() != null && vehiculo.getKilometraje() < 0) {
            throw new IllegalArgumentException("El kilometraje no puede ser negativo.");
        }
        if (vehiculo.getAnioFabricacion() != null
                && vehiculo.getAnioFabricacion().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de fabricación no puede ser futura.");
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
        private int vehiculosAsociados;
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
        public int getVehiculosAsociados() { return vehiculosAsociados; }
        public String getNombre() { return nombre; }
        public Integer getNumeroTelefono() { return numeroTelefono; }
        public String getCorreo() { return correo; }
        public String getDireccion() { return direccion; }
        public String getRut() { return rut; }

        public void setIdCliente(long idCliente) { this.idCliente = idCliente; }
        public void setVehiculosAsociados(int vehiculosAsociados) { this.vehiculosAsociados = vehiculosAsociados; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public void setNumeroTelefono(Integer numeroTelefono) { this.numeroTelefono = numeroTelefono; }
        public void setCorreo(String correo) { this.correo = correo; }
        public void setDireccion(String direccion) { this.direccion = direccion; }
        public void setRut(String rut) { this.rut = rut; }
    }

    public static class Vehiculo {
        private long idMarca;
        private long idCliente;
        private Integer kilometraje;
        private boolean esACombustion;
        private boolean esManual;
        private String patente;
        private LocalDate anioFabricacion;
        private long idModelo;

        public Vehiculo() {
        }

        public Vehiculo(long idMarca, Integer kilometraje, boolean esACombustion,
                        boolean esManual, String patente, LocalDate anioFabricacion,
                        long idModelo) {
            this.idMarca = idMarca;
            this.kilometraje = kilometraje;
            this.esACombustion = esACombustion;
            this.esManual = esManual;
            this.patente = patente;
            this.anioFabricacion = anioFabricacion;
            this.idModelo = idModelo;
        }

        public long getIdMarca() { return idMarca; }
        public long getIdCliente() { return idCliente; }
        public Integer getKilometraje() { return kilometraje; }
        public boolean isEsACombustion() { return esACombustion; }
        public boolean isEsManual() { return esManual; }
        public String getPatente() { return patente; }
        public LocalDate getAnioFabricacion() { return anioFabricacion; }
        public long getIdModelo() { return idModelo; }

        public void setIdMarca(long idMarca) { this.idMarca = idMarca; }
        public void setIdCliente(long idCliente) { this.idCliente = idCliente; }
        public void setKilometraje(Integer kilometraje) { this.kilometraje = kilometraje; }
        public void setEsACombustion(boolean esACombustion) { this.esACombustion = esACombustion; }
        public void setEsManual(boolean esManual) { this.esManual = esManual; }
        public void setPatente(String patente) { this.patente = patente; }
        public void setAnioFabricacion(LocalDate anioFabricacion) { this.anioFabricacion = anioFabricacion; }
        public void setIdModelo(long idModelo) { this.idModelo = idModelo; }
    }

    public static class RegistroClienteVehiculo {
        private final long idCliente;
        private final long idVehiculo;

        public RegistroClienteVehiculo(long idCliente, long idVehiculo) {
            this.idCliente = idCliente;
            this.idVehiculo = idVehiculo;
        }

        public long getIdCliente() { return idCliente; }
        public long getIdVehiculo() { return idVehiculo; }
    }
}
