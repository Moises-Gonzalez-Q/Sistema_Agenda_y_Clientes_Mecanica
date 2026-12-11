package dao;

import config.ConexionBD;
import model.mainmodels.Automovil;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de automóviles (tabla vehiculo).
 *
 * Toda la capa de vehículos trabaja con {@link Automovil}; las columnas
 * booleanas es_a_combustion, es_manual y es_automovil se leen/escriben
 * directamente como boolean.
 */
public class VehiculoJdbcDAO {

    private static final String SQL_INSERTAR =
            "INSERT INTO vehiculo(id_marca, id_cliente, kilometraje, es_a_combustion, " +
            "es_manual, patente, anio_fabricacion, id_modelo, es_automovil, " +
            "color, estado_taller, activo) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR =
            "UPDATE vehiculo SET id_marca = ?, id_cliente = ?, kilometraje = ?, " +
            "es_a_combustion = ?, es_manual = ?, patente = ?, anio_fabricacion = ?, " +
            "id_modelo = ?, es_automovil = ?, color = ?, estado_taller = ?, activo = ? " +
            "WHERE id_vehiculo = ?";

    private static final String SQL_SELECT =
            "SELECT v.id_vehiculo, v.id_marca, m.nombre_marca, v.id_modelo, " +
            "mo.nombre_modelo, v.id_cliente, c.nombre AS nombre_cliente, " +
            "v.kilometraje, v.es_a_combustion, v.es_manual, v.patente, " +
            "v.anio_fabricacion, v.es_automovil, v.color, v.estado_taller, v.activo " +
            "FROM vehiculo v " +
            "INNER JOIN marca m ON m.id_marca = v.id_marca " +
            "INNER JOIN modelo mo ON mo.id_modelo = v.id_modelo " +
            "INNER JOIN cliente c ON c.id_cliente = v.id_cliente";

    private static final String SQL_LISTAR_POR_CLIENTE =
            SQL_SELECT + " WHERE v.id_cliente = ? AND v.activo = true ORDER BY v.patente";

    private static final String SQL_LISTAR_POR_EMPRESA =
            SQL_SELECT +
            " WHERE c.id_empresa = ? AND v.activo = true ORDER BY v.id_cliente, v.patente";

    private static final String SQL_BUSCAR_POR_ID =
            SQL_SELECT + " WHERE v.id_vehiculo = ?";

    private static final String SQL_ELIMINAR =
            "UPDATE vehiculo SET activo = false WHERE id_vehiculo = ? AND activo = true";

    // ---------------------------------------------------------------------
    // CRUD
    // ---------------------------------------------------------------------

    public long registrarAutomovil(Automovil automovil, long idCliente) {
        validarIdCliente(idCliente);
        validarAutomovil(automovil);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            return insertar(conexion, automovil, idCliente);
        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar el automóvil", e);
        }
    }

    public List<Automovil> listarPorCliente(long idCliente) {
        validarIdCliente(idCliente);
        return consultar(SQL_LISTAR_POR_CLIENTE, idCliente);
    }

    public List<Automovil> listarPorEmpresa(long idEmpresa) {
        if (idEmpresa <= 0) {
            throw new IllegalArgumentException("El id_empresa debe ser mayor que cero.");
        }
        return consultar(SQL_LISTAR_POR_EMPRESA, idEmpresa);
    }

    public Automovil buscarPorId(long idVehiculo) {
        if (idVehiculo <= 0) {
            throw new IllegalArgumentException("El id_vehiculo debe ser mayor que cero.");
        }

        List<Automovil> automoviles = consultar(SQL_BUSCAR_POR_ID, idVehiculo);
        return automoviles.isEmpty() ? null : automoviles.get(0);
    }

    public boolean actualizar(Automovil automovil) {
        validarAutomovil(automovil);

        if (automovil.getIdVehiculo() <= 0) {
            throw new IllegalArgumentException("El id_vehiculo debe ser mayor que cero.");
        }
        validarIdCliente(automovil.getIdCliente());

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            validarPatenteUnica(conexion, automovil, automovil.getIdVehiculo());

            try (PreparedStatement ps = conexion.prepareStatement(SQL_ACTUALIZAR)) {
                setDatos(ps, automovil, automovil.getIdCliente(), 1);
                ps.setLong(13, automovil.getIdVehiculo());
                return ps.executeUpdate() > 0;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al actualizar el automóvil", e);
        }
    }

    public boolean eliminar(long idVehiculo) {
        if (idVehiculo <= 0) {
            throw new IllegalArgumentException("El id_vehiculo debe ser mayor que cero.");
        }

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_ELIMINAR)) {

            ps.setLong(1, idVehiculo);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new RuntimeException("Error al eliminar el automóvil", e);
        }
    }

    // ---------------------------------------------------------------------
    // Inserción reutilizable por transacciones de otros DAOs
    // ---------------------------------------------------------------------

    long insertar(Connection conexion, Automovil automovil, long idCliente)
            throws SQLException {

        validarIdCliente(idCliente);
        validarAutomovil(automovil);
        validarPatenteUnica(conexion, automovil, 0);

        try (PreparedStatement ps = conexion.prepareStatement(
                SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {

            setDatos(ps, automovil, idCliente, 1);
            ps.executeUpdate();

            long idVehiculo = obtenerIdGenerado(ps);
            automovil.setIdVehiculo(idVehiculo);
            automovil.setIdCliente(idCliente);
            return idVehiculo;
        }
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private int setDatos(PreparedStatement ps, Automovil automovil,
                         long idCliente, int indiceInicial) throws SQLException {
        int i = indiceInicial;

        ps.setLong(i++, automovil.getIdMarca());
        ps.setLong(i++, idCliente);

        if (automovil.getKilometraje() != null) {
            ps.setInt(i++, automovil.getKilometraje());
        } else {
            ps.setNull(i++, Types.INTEGER);
        }

        ps.setBoolean(i++, automovil.isEsACombustion());
        ps.setBoolean(i++, automovil.isEsManual());
        ps.setString(i++, automovil.getPatente());

        if (automovil.getAnioFabricacion() != null) {
            ps.setDate(i++, Date.valueOf(automovil.getAnioFabricacion()));
        } else {
            ps.setNull(i++, Types.DATE);
        }

        ps.setLong(i++, automovil.getIdModelo());
        ps.setBoolean(i++, automovil.isEsAutomovil());
        ps.setString(i++, automovil.getColor());
        ps.setString(i++, automovil.getEstadoTaller());
        ps.setBoolean(i++, automovil.isActivo());

        return i;
    }

    private List<Automovil> consultar(String sql, long parametro) {
        List<Automovil> automoviles = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setLong(1, parametro);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    automoviles.add(mapear(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar los automóviles", e);
        }

        return automoviles;
    }

    private Automovil mapear(ResultSet rs) throws SQLException {
        Automovil automovil = new Automovil();

        automovil.setIdVehiculo(rs.getLong("id_vehiculo"));
        automovil.setIdMarca(rs.getLong("id_marca"));
        automovil.setNombreMarca(rs.getString("nombre_marca"));
        automovil.setIdModelo(rs.getLong("id_modelo"));
        automovil.setNombreModelo(rs.getString("nombre_modelo"));
        automovil.setIdCliente(rs.getLong("id_cliente"));
        automovil.setNombreCliente(rs.getString("nombre_cliente"));

        int kilometraje = rs.getInt("kilometraje");
        automovil.setKilometraje(rs.wasNull() ? null : kilometraje);

        automovil.setEsACombustion(rs.getBoolean("es_a_combustion"));
        automovil.setEsManual(rs.getBoolean("es_manual"));
        automovil.setPatente(rs.getString("patente"));

        Date fecha = rs.getDate("anio_fabricacion");
        automovil.setAnioFabricacion(fecha == null ? null : fecha.toLocalDate());
        automovil.setEsAutomovil(rs.getBoolean("es_automovil"));
        automovil.setColor(rs.getString("color"));
        automovil.setEstadoTaller(rs.getString("estado_taller"));
        automovil.setActivo(rs.getBoolean("activo"));

        return automovil;
    }

    private long obtenerIdGenerado(PreparedStatement ps) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new SQLException("No se pudo obtener el ID generado del automóvil.");
            }
            return keys.getLong(1);
        }
    }

    // ---------------------------------------------------------------------
    // Validaciones
    // ---------------------------------------------------------------------

    private void validarIdCliente(long idCliente) {
        if (idCliente <= 0) {
            throw new IllegalArgumentException("El id_cliente debe ser mayor que cero.");
        }
    }

    private void validarAutomovil(Automovil automovil) {
        if (automovil == null) {
            throw new IllegalArgumentException("El automóvil no puede ser nulo.");
        }
        automovil.validar();
    }

    private void validarPatenteUnica(Connection conexion, Automovil automovil,
                                     long idExcluir) throws SQLException {
        String sql = "SELECT 1 FROM vehiculo WHERE lower(patente) = lower(?) " +
                "AND activo = true" +
                (idExcluir > 0 ? " AND id_vehiculo <> ?" : "") +
                " LIMIT 1";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, automovil.getPatente());
            if (idExcluir > 0) {
                ps.setLong(2, idExcluir);
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalArgumentException(
                            "Ya existe un vehículo activo con la patente " + automovil.getPatente() + ".");
                }
            }
        }
    }
}
