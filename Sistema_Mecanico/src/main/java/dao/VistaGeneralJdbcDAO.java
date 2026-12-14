package dao;

import config.ConexionBD;
import model.mainmodels.Agenda;
import model.mainmodels.EstadoAgenda;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de la vista general (dashboard).
 *
 * <p>Concentra las consultas agregadas que alimentan los indicadores y las
 * próximas citas. Todos los datos salen de la base y se filtran por la empresa
 * de la sesión; no se calculan cifras de maqueta.</p>
 */
public class VistaGeneralJdbcDAO {

    private static final String SQL_CONTAR_CLIENTES_ACTIVOS =
            "SELECT count(*) " +
            "FROM cliente c " +
            "WHERE c.id_empresa = ? AND c.activo = true";

    private static final String SQL_CONTAR_VEHICULOS_TALLER =
            "SELECT count(*) " +
            "FROM vehiculo v " +
            "INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "WHERE c.id_empresa = ? AND v.activo = true " +
            "  AND v.estado_taller IN ('en_espera','en_taller','listo')";

    private static final String SQL_CONTAR_SERVICIOS_HOY =
            "SELECT count(*) " +
            "FROM orden_trabajo ot " +
            "INNER JOIN vehiculo v ON v.id_vehiculo = ot.id_vehiculo " +
            "INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "WHERE c.id_empresa = ? AND ot.fecha_ingreso = CURRENT_DATE";

    private static final String SQL_SUMAR_INGRESOS_MES =
            "SELECT COALESCE(SUM(p.monto_a_pagar), 0) " +
            "FROM pago p " +
            "INNER JOIN orden_trabajo ot ON ot.id_orden_trabajo = p.id_orden_trabajo " +
            "INNER JOIN vehiculo v ON v.id_vehiculo = ot.id_vehiculo " +
            "INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "WHERE c.id_empresa = ? AND p.pagado = true " +
            "  AND p.fecha_pago >= date_trunc('month', CURRENT_DATE)::date " +
            "  AND p.fecha_pago <  (date_trunc('month', CURRENT_DATE) + INTERVAL '1 month')::date";

    private static final String SQL_LISTAR_PROXIMAS_CITAS =
            "SELECT a.id_agenda, a.fecha_agenda, a.hora_agenda, a.id_vehiculo, " +
            "       c.nombre AS nombre_cliente, v.patente, e.nombre_estado " +
            "FROM agenda a " +
            "INNER JOIN vehiculo v ON v.id_vehiculo = a.id_vehiculo " +
            "INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "INNER JOIN estado e ON e.id_estado = a.id_estado " +
            "WHERE c.id_empresa = ? AND a.fecha_agenda >= CURRENT_DATE " +
            "ORDER BY a.fecha_agenda, a.hora_agenda " +
            "LIMIT ?";

    public long contarClientesActivos(long idEmpresa) {
        return contar(SQL_CONTAR_CLIENTES_ACTIVOS, idEmpresa,
                "Error al contar los clientes activos");
    }

    public long contarVehiculosEnTaller(long idEmpresa) {
        return contar(SQL_CONTAR_VEHICULOS_TALLER, idEmpresa,
                "Error al contar los vehículos en taller");
    }

    public long contarServiciosHoy(long idEmpresa) {
        return contar(SQL_CONTAR_SERVICIOS_HOY, idEmpresa,
                "Error al contar los servicios del día");
    }

    public BigDecimal sumarIngresosMes(long idEmpresa) {
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_SUMAR_INGRESOS_MES)) {

            ps.setLong(1, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al sumar los ingresos del mes", e);
        }
    }

    public List<Agenda> listarProximasCitas(long idEmpresa, int limite) {
        validarIdEmpresa(idEmpresa);
        if (limite <= 0) {
            throw new IllegalArgumentException("El límite debe ser mayor que cero.");
        }

        List<Agenda> citas = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_PROXIMAS_CITAS)) {

            ps.setLong(1, idEmpresa);
            ps.setInt(2, limite);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    citas.add(mapearCita(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar las próximas citas", e);
        }

        return citas;
    }

    private long contar(String sql, long idEmpresa, String mensajeError) {
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setLong(1, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }

        } catch (SQLException e) {
            throw new RuntimeException(mensajeError, e);
        }
    }

    private Agenda mapearCita(ResultSet rs) throws SQLException {
        Agenda cita = new Agenda();
        cita.setIdAgenda(rs.getLong("id_agenda"));
        cita.setFechaAgenda(rs.getDate("fecha_agenda").toLocalDate());
        cita.setHoraAgenda(rs.getObject("hora_agenda", java.time.OffsetDateTime.class));
        cita.setIdVehiculo(rs.getLong("id_vehiculo"));
        cita.setNombreCliente(rs.getString("nombre_cliente"));
        cita.setPatenteVehiculo(rs.getString("patente"));

        EstadoAgenda estado = new EstadoAgenda();
        estado.setNombreEstado(rs.getString("nombre_estado"));
        cita.setEstado(estado);

        return cita;
    }

    private void validarIdEmpresa(long idEmpresa) {
        if (idEmpresa <= 0) {
            throw new IllegalArgumentException("El id_empresa debe ser mayor que cero.");
        }
    }
}
