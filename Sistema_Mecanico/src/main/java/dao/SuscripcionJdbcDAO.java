package dao;

import config.ConexionBD;
import model.login.EstadoEmpresaSesion;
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
import java.math.BigDecimal;
import java.time.LocalDate;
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

    private final AuditoriaJdbcDAO auditoria = new AuditoriaJdbcDAO();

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

    private static final String SQL_BUSCAR_ULTIMA_POR_EMPRESA =
            SQL_SELECT_SUSCRIPCION +
            " WHERE s.id_empresa = ? " +
            "ORDER BY s.creado_en DESC, s.id_suscripcion DESC LIMIT 1";

    private static final String SQL_BUSCAR_POR_ID =
            SQL_SELECT_SUSCRIPCION + " WHERE s.id_suscripcion = ?";

    private static final String SQL_SELECT_PAGOS =
            "SELECT p.id_pago_suscripcion, p.id_suscripcion, p.monto, " +
            "p.fecha_pago, p.hora_pago, p.referencia, " +
            "m.id_metodo_pago, m.nombre_metodo, m.descripcion AS metodo_descripcion, " +
            "pl.nombre_plan " +
            "FROM pago_suscripcion p " +
            "INNER JOIN metodo_de_pago m ON m.id_metodo_pago = p.id_metodo_pago " +
            "INNER JOIN suscripcion s ON s.id_suscripcion = p.id_suscripcion " +
            "INNER JOIN plan_suscripcion pl ON pl.id_plan = s.id_plan";

    private static final String SQL_LISTAR_PAGOS =
            SQL_SELECT_PAGOS + " WHERE p.id_suscripcion = ? " +
            "ORDER BY p.fecha_pago DESC, p.hora_pago DESC";

    private static final String SQL_LISTAR_PAGOS_POR_EMPRESA =
            SQL_SELECT_PAGOS + " WHERE s.id_empresa = ? " +
            "ORDER BY p.fecha_pago DESC, p.hora_pago DESC";

    private static final String SQL_MARCAR_VENCIDAS_EMPRESA =
            "UPDATE suscripcion SET id_estado = ? " +
            "WHERE id_empresa = ? AND id_estado = ? " +
            "AND creado_en + (? * INTERVAL '1 minute') <= now()";

    private static final String SQL_MARCAR_EMPRESA_IMPAGA =
            "UPDATE empresa e SET estado_empresa = ? " +
            "WHERE e.id_empresa = ? AND e.estado_empresa = ? " +
            "AND NOT EXISTS ( " +
            "  SELECT 1 FROM suscripcion s " +
            "  WHERE s.id_empresa = e.id_empresa " +
            "    AND s.id_estado = ? " +
            "    AND s.creado_en + (? * INTERVAL '1 minute') > now() " +
            ")";

    private static final String SQL_SELECT_ESTADO_EMPRESA =
            "SELECT id_empresa, estado_empresa, fecha_ultimo_pago, hora_ultimo_pago " +
            "FROM empresa WHERE id_empresa = ?";

    private static final String PLAN_PRUEBA = "Plan Prueba 30 minutos";
    private static final BigDecimal PRECIO_PRUEBA = new BigDecimal("9990.00");
    private static final long ESTADO_SUSCRIPCION_ACTIVA_ID = 2L;
    private static final long ESTADO_SUSCRIPCION_VENCIDA_ID = 3L;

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
        Suscripcion ultima = buscarUltimaPorEmpresa(idEmpresa);
        return ultima != null && ultima.estaVigente() ? ultima : null;
    }

    public Suscripcion buscarUltimaPorEmpresa(long idEmpresa) {
        if (idEmpresa <= 0) {
            throw new IllegalArgumentException("El id_empresa debe ser mayor que cero.");
        }
        return buscarUno(SQL_BUSCAR_ULTIMA_POR_EMPRESA, idEmpresa);
    }

    public Suscripcion buscarPorId(long idSuscripcion) {
        if (idSuscripcion <= 0) {
            throw new IllegalArgumentException("El id_suscripcion debe ser mayor que cero.");
        }
        return buscarUno(SQL_BUSCAR_POR_ID, idSuscripcion);
    }

    public List<PagoSuscripcion> listarPagosPorEmpresa(long idEmpresa) {
        if (idEmpresa <= 0) {
            throw new IllegalArgumentException("El id_empresa debe ser mayor que cero.");
        }

        List<PagoSuscripcion> pagos = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_PAGOS_POR_EMPRESA)) {

            ps.setLong(1, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pagos.add(mapearPago(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar las facturas de suscripción", e);
        }

        return pagos;
    }

    /**
     * Sincroniza el estado de la suscripción de UNA sola empresa con la base de datos:
     * marca como vencidas las suscripciones activas cuyo período de prueba expiró y
     * deja la empresa en estado impago si se quedó sin una suscripción vigente.
     *
     * @return estado real de la empresa después de la sincronización
     */
    public EstadoEmpresaSesion sincronizarEstadoEmpresa(long idEmpresa) {
        if (idEmpresa <= 0) {
            throw new IllegalArgumentException("El id_empresa debe ser mayor que cero.");
        }

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int vencidas = marcarVencidasDeEmpresa(conexion, idEmpresa);
                int impagas = marcarEmpresaImpagaSiCorresponde(conexion, idEmpresa);

                if (vencidas > 0 || impagas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ACTUALIZAR,
                            AuditoriaJdbcDAO.ENTIDAD_EMPRESA, idEmpresa,
                            "Sincronización automática del estado de la suscripción");
                }

                EstadoEmpresaSesion estado = leerEstadoEmpresa(conexion, idEmpresa);

                conexion.commit();
                return estado;

            } catch (SQLException e) {
                try {
                    conexion.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw new RuntimeException("Error al sincronizar el estado de la empresa", e);

            } catch (RuntimeException e) {
                try {
                    conexion.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw e;

            } finally {
                try {
                    conexion.setAutoCommit(autoCommitOriginal);
                } catch (SQLException ignored) {
                    // La conexión se cierra igualmente.
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al sincronizar el estado de la empresa", e);
        }
    }

    private int marcarVencidasDeEmpresa(Connection conexion, long idEmpresa)
            throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(SQL_MARCAR_VENCIDAS_EMPRESA)) {
            ps.setLong(1, ESTADO_SUSCRIPCION_VENCIDA_ID);
            ps.setLong(2, idEmpresa);
            ps.setLong(3, ESTADO_SUSCRIPCION_ACTIVA_ID);
            ps.setInt(4, Suscripcion.DURACION_PRUEBA_MINUTOS);
            return ps.executeUpdate();
        }
    }

    private int marcarEmpresaImpagaSiCorresponde(Connection conexion, long idEmpresa)
            throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(SQL_MARCAR_EMPRESA_IMPAGA)) {
            ps.setLong(1, SesionUsuario.ESTADO_IMPAGO);
            ps.setLong(2, idEmpresa);
            ps.setLong(3, SesionUsuario.ESTADO_ACTIVO);
            ps.setLong(4, ESTADO_SUSCRIPCION_ACTIVA_ID);
            ps.setInt(5, Suscripcion.DURACION_PRUEBA_MINUTOS);
            return ps.executeUpdate();
        }
    }

    private EstadoEmpresaSesion leerEstadoEmpresa(Connection conexion, long idEmpresa)
            throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(SQL_SELECT_ESTADO_EMPRESA)) {
            ps.setLong(1, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException(
                            "No existe una empresa con el id: " + idEmpresa);
                }

                LocalDate fechaUltimoPago = rs.getDate("fecha_ultimo_pago").toLocalDate();
                OffsetDateTime horaUltimoPago =
                        rs.getObject("hora_ultimo_pago", OffsetDateTime.class);

                return new EstadoEmpresaSesion(
                        rs.getLong("id_empresa"),
                        rs.getLong("estado_empresa"),
                        fechaUltimoPago,
                        horaUltimoPago);
            }
        }
    }

    /**
     * Pago ficticio para un usuario nuevo o para renovar una suscripción vencida.
     * Inserta plan/estado/método de prueba si no existen y guarda suscripción,
     * pago y actualización de empresa en una sola transacción.
     */
    public long pagarSuscripcionPrueba(long idEmpresa) {
        if (idEmpresa <= 0) {
            throw new IllegalArgumentException("El id_empresa debe ser mayor que cero.");
        }

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                long idPlan = obtenerOCrearPlanPrueba(conexion);
                long idEstado = obtenerOCrearEstadoActivo(conexion);
                long idEstadoVencida = obtenerOCrearEstadoVencida(conexion);
                long idMetodo = obtenerOCrearMetodoPrueba(conexion);

                // Libera el índice único de suscripción activa antes de crear una nueva.
                try (PreparedStatement ps = conexion.prepareStatement(
                        "UPDATE suscripcion SET id_estado = ? " +
                        "WHERE id_empresa = ? AND id_estado = ?")) {
                    ps.setLong(1, idEstadoVencida);
                    ps.setLong(2, idEmpresa);
                    ps.setLong(3, idEstado);
                    ps.executeUpdate();
                }

                PlanSuscripcion plan = new PlanSuscripcion();
                plan.setIdPlan(idPlan);
                plan.setPrecio(PRECIO_PRUEBA);
                plan.setMoneda("CLP");
                plan.setDuracionDias(1);

                EstadoSuscripcion estado = new EstadoSuscripcion();
                estado.setIdEstado(idEstado);
                estado.setNombreEstado("activa");

                Suscripcion suscripcion = new Suscripcion();
                suscripcion.setIdEmpresa(idEmpresa);
                suscripcion.setPlan(plan);
                suscripcion.setEstado(estado);
                suscripcion.setFechaInicio(LocalDate.now());
                suscripcion.setFechaFin(LocalDate.now().plusDays(1));
                suscripcion.setMontoPactado(PRECIO_PRUEBA);
                suscripcion.setRenovacionAutomatica(false);

                long idSuscripcion = insertarSuscripcion(conexion, suscripcion);

                MetodoPago metodo = new MetodoPago();
                metodo.setIdMetodoPago(idMetodo);
                metodo.setNombreMetodo("Pago Ficticio");

                PagoSuscripcion pago = new PagoSuscripcion();
                pago.setIdSuscripcion(idSuscripcion);
                pago.setMetodoPago(metodo);
                pago.setMonto(PRECIO_PRUEBA);
                pago.setFechaPago(LocalDate.now());
                pago.setHoraPago(OffsetDateTime.now());
                pago.setReferencia("PAGO-PRUEBA-" + System.currentTimeMillis());

                insertarPago(conexion, pago);
                actualizarEmpresaPago(conexion, pago);

                auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_PAGO,
                        AuditoriaJdbcDAO.ENTIDAD_PAGO, pago.getIdPagoSuscripcion(),
                        "Pago de suscripción registrado: " + pago.getReferencia());

                conexion.commit();
                return idSuscripcion;

            } catch (SQLException e) {
                try { conexion.rollback(); } catch (SQLException ex) { e.addSuppressed(ex); }
                throw new RuntimeException("Error al registrar el pago ficticio", e);
            } catch (RuntimeException e) {
                try { conexion.rollback(); } catch (SQLException ex) { e.addSuppressed(ex); }
                throw e;
            } finally {
                try { conexion.setAutoCommit(autoCommitOriginal); } catch (SQLException ignored) { }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar el pago ficticio", e);
        }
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

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                long id;
                try (PreparedStatement ps = conexion.prepareStatement(
                        SQL_INSERTAR_SUSCRIPCION, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setLong(1, suscripcion.getIdEmpresa());
                    ps.setLong(2, suscripcion.getPlan().getIdPlan());
                    ps.setLong(3, suscripcion.getEstado().getIdEstado());
                    ps.setDate(4, Date.valueOf(suscripcion.getFechaInicio()));
                    ps.setDate(5, Date.valueOf(suscripcion.getFechaFin()));
                    ps.setBigDecimal(6, suscripcion.getMontoPactado());
                    ps.setBoolean(7, suscripcion.isRenovacionAutomatica());

                    ps.executeUpdate();
                    id = obtenerIdGenerado(ps, "suscripción");
                }

                auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CREAR,
                        AuditoriaJdbcDAO.ENTIDAD_SUSCRIPCION, id,
                        "Suscripción registrada");

                conexion.commit();
                suscripcion.setIdSuscripcion(id);
                return id;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw new RuntimeException("Error al registrar la suscripción", e);
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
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

                auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_PAGO,
                        AuditoriaJdbcDAO.ENTIDAD_PAGO, idPago,
                        "Pago de suscripción registrado");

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
            } catch (RuntimeException e) {
                try {
                    conexion.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw e;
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

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ACTUALIZAR_SUSCRIPCION)) {

                    ps.setLong(1, suscripcion.getPlan().getIdPlan());
                    ps.setLong(2, suscripcion.getEstado().getIdEstado());
                    ps.setDate(3, Date.valueOf(suscripcion.getFechaInicio()));
                    ps.setDate(4, Date.valueOf(suscripcion.getFechaFin()));
                    ps.setBigDecimal(5, suscripcion.getMontoPactado());
                    ps.setBoolean(6, suscripcion.isRenovacionAutomatica());
                    ps.setLong(7, suscripcion.getIdSuscripcion());

                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ACTUALIZAR,
                            AuditoriaJdbcDAO.ENTIDAD_SUSCRIPCION,
                            suscripcion.getIdSuscripcion(), "Suscripción actualizada");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw new RuntimeException("Error al actualizar la suscripción", e);
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al actualizar la suscripción", e);
        }
    }

    public boolean actualizarEstado(long idSuscripcion, long idEstado) {
        if (idSuscripcion <= 0 || idEstado <= 0) {
            throw new IllegalArgumentException("Los IDs de suscripción y estado deben ser mayores que cero.");
        }

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ACTUALIZAR_ESTADO)) {
                    ps.setLong(1, idEstado);
                    ps.setLong(2, idSuscripcion);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CAMBIAR_ESTADO,
                            AuditoriaJdbcDAO.ENTIDAD_SUSCRIPCION, idSuscripcion,
                            "Estado de suscripción actualizado");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw new RuntimeException(
                        "Error al actualizar el estado de la suscripción", e);
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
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
        pago.setNombrePlan(rs.getString("nombre_plan"));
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


    private long insertarSuscripcion(Connection conexion, Suscripcion suscripcion)
            throws SQLException {
        suscripcion.validar();

        try (PreparedStatement ps = conexion.prepareStatement(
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
        }
    }

    private void insertarPago(Connection conexion, PagoSuscripcion pago)
            throws SQLException {
        pago.validar();

        try (PreparedStatement ps = conexion.prepareStatement(
                SQL_INSERTAR_PAGO, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, pago.getIdSuscripcion());
            ps.setLong(2, pago.getMetodoPago().getIdMetodoPago());
            ps.setBigDecimal(3, pago.getMonto());
            ps.setDate(4, Date.valueOf(pago.getFechaPago()));
            ps.setObject(5, pago.getHoraPago());
            ps.setString(6, pago.getReferencia());

            ps.executeUpdate();
            pago.setIdPagoSuscripcion(obtenerIdGenerado(ps, "pago de suscripción"));
        }
    }

    private void actualizarEmpresaPago(Connection conexion, PagoSuscripcion pago)
            throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(SQL_ACTUALIZAR_EMPRESA_PAGO)) {
            ps.setLong(1, SesionUsuario.ESTADO_ACTIVO);
            ps.setDate(2, Date.valueOf(pago.getFechaPago()));
            ps.setObject(3, pago.getHoraPago());
            ps.setLong(4, pago.getIdSuscripcion());
            ps.executeUpdate();
        }
    }

    private long obtenerOCrearPlanPrueba(Connection conexion) throws SQLException {
        String sql = "INSERT INTO plan_suscripcion(nombre_plan, descripcion, precio, moneda, " +
                "duracion_dias, activo) VALUES (?, ?, ?, 'CLP', 1, true) " +
                "ON CONFLICT (nombre_plan) DO UPDATE SET descripcion = EXCLUDED.descripcion, " +
                "precio = EXCLUDED.precio, duracion_dias = EXCLUDED.duracion_dias, activo = true " +
                "RETURNING id_plan";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setString(1, PLAN_PRUEBA);
            ps.setString(2, "Plan de prueba con duración configurable de 30 minutos.");
            ps.setBigDecimal(3, PRECIO_PRUEBA);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong("id_plan");
            }
        }
    }

    private long obtenerOCrearEstadoActivo(Connection conexion) throws SQLException {
        String sql = "INSERT INTO estado_suscripcion(id_estado, nombre_estado, descripcion) " +
                "VALUES (?, 'activa', 'Suscripción vigente') " +
                "ON CONFLICT (id_estado) DO UPDATE SET nombre_estado = EXCLUDED.nombre_estado, " +
                "descripcion = EXCLUDED.descripcion RETURNING id_estado";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setLong(1, ESTADO_SUSCRIPCION_ACTIVA_ID);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong("id_estado");
            }
        }
    }

    private long obtenerOCrearEstadoVencida(Connection conexion) throws SQLException {
        String sql = "INSERT INTO estado_suscripcion(id_estado, nombre_estado, descripcion) " +
                "VALUES (?, 'vencida', 'Suscripción vencida') " +
                "ON CONFLICT (id_estado) DO UPDATE SET nombre_estado = EXCLUDED.nombre_estado, " +
                "descripcion = EXCLUDED.descripcion RETURNING id_estado";

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setLong(1, ESTADO_SUSCRIPCION_VENCIDA_ID);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong("id_estado");
            }
        }
    }

    private long obtenerOCrearMetodoPrueba(Connection conexion) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(
                "SELECT id_metodo_pago FROM metodo_de_pago " +
                "WHERE LOWER(nombre_metodo) = LOWER(?) ORDER BY id_metodo_pago LIMIT 1")) {
            ps.setString(1, "Pago Ficticio");
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong("id_metodo_pago");
            }
        }

        try (PreparedStatement ps = conexion.prepareStatement(
                "INSERT INTO metodo_de_pago(nombre_metodo, descripcion) " +
                "VALUES (?, ?) RETURNING id_metodo_pago")) {
            ps.setString(1, "Pago Ficticio");
            ps.setString(2, "Método usado para el pago de prueba.");
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong("id_metodo_pago");
            }
        }
    }

}
