package dao;

import config.ConexionBD;
import model.login.SesionUsuario;
import model.mainmodels.EstadoSuscripcion;
import model.mainmodels.MetodoPago;
import model.mainmodels.PagoSuscripcion;
import model.mainmodels.PlanSuscripcion;
import model.mainmodels.Suscripcion;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de suscripciones.
 *
 * Trabaja con las tablas suscripcion, plan_suscripcion, estado_suscripcion,
 * pago_suscripcion y metodo_de_pago, y devuelve toda la información en
 * objetos del paquete model.mainmodels.
 */
public class SuscripcionJdbcDAO {

    private static final String SQL_SELECT_SUSCRIPCION =
            "SELECT s.id_suscripcion, s.id_empresa, s.fecha_inicio, s.fecha_fin, " +
            "s.monto_pactado, s.renovacion_automatica, s.creado_en, " +
            "p.id_plan, p.nombre_plan, p.descripcion AS plan_descripcion, " +
            "p.precio, p.moneda, p.duracion_dias, p.activo, " +
            "p.creado_en AS plan_creado_en, " +
            "e.id_estado, e.nombre_estado, e.descripcion AS estado_descripcion " +
            "FROM suscripcion s " +
            "INNER JOIN plan_suscripcion p ON p.id_plan = s.id_plan " +
            "INNER JOIN estado_suscripcion e ON e.id_estado = s.id_estado";

    private static final String SQL_BUSCAR_POR_EMPRESA =
            SQL_SELECT_SUSCRIPCION +
            " WHERE s.id_empresa = ? " +
            "AND LOWER(e.nombre_estado) = 'activa' " +
            "AND CURRENT_DATE >= s.fecha_inicio " +
            "AND CURRENT_DATE < s.fecha_fin " +
            "ORDER BY s.fecha_inicio DESC, s.id_suscripcion DESC LIMIT 1";

    private static final String SQL_BUSCAR_POR_ID =
            SQL_SELECT_SUSCRIPCION + " WHERE s.id_suscripcion = ?";

    private static final String SQL_LISTAR_PAGOS =
            "SELECT p.id_pago_suscripcion, p.id_suscripcion, p.monto, " +
            "p.fecha_pago, p.hora_pago, p.referencia, " +
            "m.id_metodo_pago, m.nombre_metodo, m.descripcion AS metodo_descripcion " +
            "FROM pago_suscripcion p " +
            "INNER JOIN metodo_de_pago m ON m.id_metodo_pago = p.id_metodo_pago " +
            "WHERE p.id_suscripcion = ? " +
            "ORDER BY p.fecha_pago DESC, p.hora_pago DESC";

    private static final String SQL_LISTAR_PLANES =
            "SELECT id_plan, nombre_plan, descripcion AS plan_descripcion, precio, moneda, " +
            "duracion_dias, activo, creado_en AS plan_creado_en " +
            "FROM plan_suscripcion ORDER BY precio, id_plan";

    private static final String SQL_LISTAR_ESTADOS =
            "SELECT id_estado, nombre_estado, descripcion AS estado_descripcion " +
            "FROM estado_suscripcion ORDER BY id_estado";

    private static final String SQL_LISTAR_METODOS =
            "SELECT id_metodo_pago, nombre_metodo, descripcion AS metodo_descripcion " +
            "FROM metodo_de_pago ORDER BY nombre_metodo";

    private static final String SQL_INSERTAR_SUSCRIPCION =
            "INSERT INTO suscripcion(id_empresa, id_plan, id_estado, fecha_inicio, " +
            "fecha_fin, monto_pactado, renovacion_automatica) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR_SUSCRIPCION =
            "UPDATE suscripcion SET id_plan = ?, id_estado = ?, fecha_inicio = ?, " +
            "fecha_fin = ?, monto_pactado = ?, renovacion_automatica = ? " +
            "WHERE id_suscripcion = ?";

    private static final String SQL_ACTUALIZAR_ESTADO =
            "UPDATE suscripcion SET id_estado = ? WHERE id_suscripcion = ?";

    private static final String SQL_INSERTAR_PAGO =
            "INSERT INTO pago_suscripcion(id_suscripcion, id_metodo_pago, monto, " +
            "fecha_pago, hora_pago, referencia) VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR_EMPRESA_PAGO =
            "UPDATE empresa e SET estado_empresa = ?, fecha_ultimo_pago = ?, " +
            "hora_ultimo_pago = ? FROM suscripcion s " +
            "WHERE s.id_suscripcion = ? AND s.id_empresa = e.id_empresa";

    // ---------------------------------------------------------------------
    // Consultas
    // ---------------------------------------------------------------------

    public Suscripcion buscarPorEmpresa(long idEmpresa) {
        if (idEmpresa <= 0) {
            throw new IllegalArgumentException("El id_empresa debe ser mayor que cero.");
        }
        return buscarUno(SQL_BUSCAR_POR_EMPRESA, idEmpresa);
    }

    public Suscripcion buscarPorId(long idSuscripcion) {
        if (idSuscripcion <= 0) {
            throw new IllegalArgumentException("El id_suscripcion debe ser mayor que cero.");
        }
        return buscarUno(SQL_BUSCAR_POR_ID, idSuscripcion);
    }

    public List<PagoSuscripcion> listarPagos(long idSuscripcion) {
        if (idSuscripcion <= 0) {
            throw new IllegalArgumentException("El id_suscripcion debe ser mayor que cero.");
        }

        List<PagoSuscripcion> pagos = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_PAGOS)) {

            ps.setLong(1, idSuscripcion);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pagos.add(mapearPago(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar los pagos de la suscripción", e);
        }

        return pagos;
    }

    public List<PlanSuscripcion> listarPlanes() {
        List<PlanSuscripcion> planes = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_PLANES);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                planes.add(mapearPlan(rs));
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar los planes de suscripción", e);
        }

        return planes;
    }

    public List<EstadoSuscripcion> listarEstados() {
        List<EstadoSuscripcion> estados = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_ESTADOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                estados.add(mapearEstado(rs));
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar los estados de suscripción", e);
        }

        return estados;
    }

    public List<MetodoPago> listarMetodosPago() {
        List<MetodoPago> metodos = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_METODOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                metodos.add(mapearMetodo(rs));
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar los métodos de pago", e);
        }

        return metodos;
    }

    // ---------------------------------------------------------------------
    // Altas y actualizaciones
    // ---------------------------------------------------------------------

    public long registrarSuscripcion(Suscripcion suscripcion) {
        if (suscripcion == null) {
            throw new IllegalArgumentException("La suscripción no puede ser nula.");
        }
        suscripcion.validar();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(
                     SQL_INSERTAR_SUSCRIPCION, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, suscripcion.getIdEmpresa());
            ps.setLong(2, suscripcion.getPlan().getIdPlan());
            ps.setLong(3, suscripcion.getEstado().getIdEstado());
            ps.setDate(4, Date.valueOf(suscripcion.getFechaInicio()));
            ps.setDate(5, Date.valueOf(suscripcion.getFechaFin()));
            ps.setBigDecimal(6, suscripcion.getMontoPactado());
            ps.setBoolean(7, suscripcion.isRenovacionAutomatica());

            ps.executeUpdate();
            long id = obtenerIdGenerado(ps, "suscripción");
            suscripcion.setIdSuscripcion(id);
            return id;

        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar la suscripción", e);
        }
    }

    public long registrarPago(PagoSuscripcion pago) {
        if (pago == null) {
            throw new IllegalArgumentException("El pago no puede ser nulo.");
        }
        pago.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                long idPago;

                try (PreparedStatement ps = conexion.prepareStatement(
                        SQL_INSERTAR_PAGO, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setLong(1, pago.getIdSuscripcion());
                    ps.setLong(2, pago.getMetodoPago().getIdMetodoPago());
                    ps.setBigDecimal(3, pago.getMonto());
                    ps.setDate(4, Date.valueOf(pago.getFechaPago()));
                    ps.setObject(5, pago.getHoraPago());
                    ps.setString(6, pago.getReferencia());

                    ps.executeUpdate();
                    idPago = obtenerIdGenerado(ps, "pago de suscripción");
                }

                try (PreparedStatement ps = conexion.prepareStatement(
                        SQL_ACTUALIZAR_EMPRESA_PAGO)) {

                    ps.setLong(1, SesionUsuario.ESTADO_ACTIVO);
                    ps.setDate(2, Date.valueOf(pago.getFechaPago()));
                    ps.setObject(3, pago.getHoraPago());
                    ps.setLong(4, pago.getIdSuscripcion());
                    ps.executeUpdate();
                }

                conexion.commit();
                pago.setIdPagoSuscripcion(idPago);
                return idPago;

            } catch (SQLException e) {
                try {
                    conexion.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw new RuntimeException("Error al registrar el pago de la suscripción", e);
            } finally {
                try {
                    conexion.setAutoCommit(autoCommitOriginal);
                } catch (SQLException ignored) {
                    // La conexión se cierra igualmente.
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar el pago de la suscripción", e);
        }
    }

    public boolean actualizarSuscripcion(Suscripcion suscripcion) {
        if (suscripcion == null) {
            throw new IllegalArgumentException("La suscripción no puede ser nula.");
        }
        if (suscripcion.getIdSuscripcion() <= 0) {
            throw new IllegalArgumentException("El id_suscripcion debe ser mayor que cero.");
        }
        suscripcion.validar();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_ACTUALIZAR_SUSCRIPCION)) {

            ps.setLong(1, suscripcion.getPlan().getIdPlan());
            ps.setLong(2, suscripcion.getEstado().getIdEstado());
            ps.setDate(3, Date.valueOf(suscripcion.getFechaInicio()));
            ps.setDate(4, Date.valueOf(suscripcion.getFechaFin()));
            ps.setBigDecimal(5, suscripcion.getMontoPactado());
            ps.setBoolean(6, suscripcion.isRenovacionAutomatica());
            ps.setLong(7, suscripcion.getIdSuscripcion());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new RuntimeException("Error al actualizar la suscripción", e);
        }
    }

    public boolean actualizarEstado(long idSuscripcion, long idEstado) {
        if (idSuscripcion <= 0 || idEstado <= 0) {
            throw new IllegalArgumentException("Los IDs de suscripción y estado deben ser mayores que cero.");
        }

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_ACTUALIZAR_ESTADO)) {

            ps.setLong(1, idEstado);
            ps.setLong(2, idSuscripcion);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new RuntimeException("Error al actualizar el estado de la suscripción", e);
        }
    }

    // ---------------------------------------------------------------------
    // Mapeo de objetos
    // ---------------------------------------------------------------------

    private Suscripcion buscarUno(String sql, long parametro) {
        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setLong(1, parametro);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                Suscripcion suscripcion = mapearSuscripcion(rs);
                suscripcion.setPagos(listarPagos(suscripcion.getIdSuscripcion()));
                return suscripcion;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar la suscripción", e);
        }
    }

    private Suscripcion mapearSuscripcion(ResultSet rs) throws SQLException {
        Suscripcion suscripcion = new Suscripcion();
        suscripcion.setIdSuscripcion(rs.getLong("id_suscripcion"));
        suscripcion.setIdEmpresa(rs.getLong("id_empresa"));
        suscripcion.setFechaInicio(rs.getDate("fecha_inicio").toLocalDate());
        suscripcion.setFechaFin(rs.getDate("fecha_fin").toLocalDate());
        suscripcion.setMontoPactado(rs.getBigDecimal("monto_pactado"));
        suscripcion.setRenovacionAutomatica(rs.getBoolean("renovacion_automatica"));
        suscripcion.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
        suscripcion.setPlan(mapearPlan(rs));
        suscripcion.setEstado(mapearEstado(rs));
        return suscripcion;
    }

    private PlanSuscripcion mapearPlan(ResultSet rs) throws SQLException {
        PlanSuscripcion plan = new PlanSuscripcion();
        plan.setIdPlan(rs.getLong("id_plan"));
        plan.setNombrePlan(rs.getString("nombre_plan"));
        plan.setDescripcion(rs.getString("plan_descripcion"));
        plan.setPrecio(rs.getBigDecimal("precio"));
        plan.setMoneda(rs.getString("moneda"));
        plan.setDuracionDias(rs.getInt("duracion_dias"));
        plan.setActivo(rs.getBoolean("activo"));
        plan.setCreadoEn(rs.getObject("plan_creado_en", OffsetDateTime.class));
        return plan;
    }

    private EstadoSuscripcion mapearEstado(ResultSet rs) throws SQLException {
        EstadoSuscripcion estado = new EstadoSuscripcion();
        estado.setIdEstado(rs.getLong("id_estado"));
        estado.setNombreEstado(rs.getString("nombre_estado"));
        estado.setDescripcion(rs.getString("estado_descripcion"));
        return estado;
    }

    private MetodoPago mapearMetodo(ResultSet rs) throws SQLException {
        MetodoPago metodo = new MetodoPago();
        metodo.setIdMetodoPago(rs.getLong("id_metodo_pago"));
        metodo.setNombreMetodo(rs.getString("nombre_metodo"));
        metodo.setDescripcion(rs.getString("metodo_descripcion"));
        return metodo;
    }

    private PagoSuscripcion mapearPago(ResultSet rs) throws SQLException {
        PagoSuscripcion pago = new PagoSuscripcion();
        pago.setIdPagoSuscripcion(rs.getLong("id_pago_suscripcion"));
        pago.setIdSuscripcion(rs.getLong("id_suscripcion"));
        pago.setMetodoPago(mapearMetodo(rs));
        pago.setMonto(rs.getBigDecimal("monto"));
        pago.setFechaPago(rs.getDate("fecha_pago").toLocalDate());
        pago.setHoraPago(rs.getObject("hora_pago", OffsetDateTime.class));
        pago.setReferencia(rs.getString("referencia"));
        return pago;
    }

    private long obtenerIdGenerado(PreparedStatement ps, String entidad) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new SQLException("No se pudo obtener el ID generado de " + entidad + ".");
            }
            return keys.getLong(1);
        }
    }


}
