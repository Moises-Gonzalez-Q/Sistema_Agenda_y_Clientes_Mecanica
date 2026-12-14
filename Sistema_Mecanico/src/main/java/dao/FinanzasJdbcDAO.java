package dao;

import config.ConexionBD;
import model.mainmodels.CategoriaGasto;
import model.mainmodels.Gasto;
import model.mainmodels.MetodoPago;
import model.mainmodels.Pago;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de la vista de Finanzas.
 *
 * Coordina las tablas {@code pago} (ingresos/facturas), {@code gasto},
 * {@code categoria_gasto} y {@code metodo_de_pago}. El aislamiento de los
 * pagos se hace a través de {@code pago -> orden_trabajo -> vehiculo -> cliente};
 * el gasto tiene {@code id_empresa} directo.
 *
 * <p>El {@code codigo_pago} no tiene secuencia en la base de datos: si el pago
 * llega con código 0, el DAO genera el siguiente por empresa con
 * {@code MAX(codigo_pago) + 1} dentro de la transacción. Es suficiente para el
 * uso actual de escritorio; si se requiere concurrencia alta, conviene una
 * secuencia o un índice único por empresa.</p>
 */
public class FinanzasJdbcDAO {

    private final AuditoriaJdbcDAO auditoria = new AuditoriaJdbcDAO();

    private static final String SQL_SELECT_PAGO =
            "SELECT p.id_pago, p.codigo_pago, p.id_orden_trabajo, p.pagado, " +
            "p.monto_a_pagar, p.fecha_pago, p.id_empresa, " +
            "m.id_metodo_pago, m.nombre_metodo, m.descripcion AS metodo_descripcion, " +
            "c.id_cliente, c.nombre AS nombre_cliente, v.patente, " +
            "s.nombre AS nombre_servicio, s.tipo_mantenimiento " +
            "FROM pago p " +
            "INNER JOIN orden_trabajo ot ON ot.id_orden_trabajo = p.id_orden_trabajo " +
            "INNER JOIN vehiculo v ON v.id_vehiculo = ot.id_vehiculo " +
            "INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "INNER JOIN metodo_de_pago m ON m.id_metodo_pago = p.id_metodo_pago " +
            "LEFT JOIN servicio s ON s.id_servicio = ot.id_servicio";

    private static final String SQL_LISTAR_PAGOS =
            SQL_SELECT_PAGO + " WHERE c.id_empresa = ? " +
            "ORDER BY p.fecha_pago DESC, p.id_pago DESC";

    private static final String SQL_LISTAR_PAGOS_RANGO =
            SQL_SELECT_PAGO + " WHERE c.id_empresa = ? " +
            "AND p.fecha_pago BETWEEN ? AND ? " +
            "ORDER BY p.fecha_pago DESC, p.id_pago DESC";

    private static final String SQL_BUSCAR_PAGO =
            SQL_SELECT_PAGO + " WHERE p.id_pago = ? AND c.id_empresa = ?";

    private static final String SQL_INSERTAR_PAGO =
            "INSERT INTO pago(codigo_pago, id_orden_trabajo, pagado, id_metodo_pago, " +
            "monto_a_pagar, fecha_pago, id_empresa) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR_PAGO =
            "UPDATE pago SET pagado = ?, id_metodo_pago = ?, monto_a_pagar = ?, " +
            "fecha_pago = ?, id_empresa = ? " +
            "WHERE id_pago = ? AND EXISTS ( " +
            "  SELECT 1 FROM orden_trabajo ot " +
            "  INNER JOIN vehiculo v ON v.id_vehiculo = ot.id_vehiculo " +
            "  INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "  WHERE ot.id_orden_trabajo = pago.id_orden_trabajo " +
            "    AND c.id_empresa = ?" +
            ")";

    private static final String SQL_ACTUALIZAR_ESTADO_PAGO =
            "UPDATE pago SET pagado = ? " +
            "WHERE id_pago = ? AND EXISTS ( " +
            "  SELECT 1 FROM orden_trabajo ot " +
            "  INNER JOIN vehiculo v ON v.id_vehiculo = ot.id_vehiculo " +
            "  INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "  WHERE ot.id_orden_trabajo = pago.id_orden_trabajo " +
            "    AND c.id_empresa = ?" +
            ")";

    private static final String SQL_ELIMINAR_PAGO =
            "DELETE FROM pago " +
            "WHERE id_pago = ? AND EXISTS ( " +
            "  SELECT 1 FROM orden_trabajo ot " +
            "  INNER JOIN vehiculo v ON v.id_vehiculo = ot.id_vehiculo " +
            "  INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "  WHERE ot.id_orden_trabajo = pago.id_orden_trabajo " +
            "    AND c.id_empresa = ?" +
            ")";

    private static final String SQL_SELECT_GASTO =
            "SELECT g.id_gasto, g.id_empresa, g.id_categoria_gasto, g.concepto, " +
            "g.monto, g.fecha, g.descripcion, g.creado_en, " +
            "cg.nombre AS nombre_categoria " +
            "FROM gasto g " +
            "LEFT JOIN categoria_gasto cg " +
            "ON cg.id_categoria_gasto = g.id_categoria_gasto";

    private static final String SQL_LISTAR_GASTOS =
            SQL_SELECT_GASTO + " WHERE g.id_empresa = ? " +
            "ORDER BY g.fecha DESC, g.id_gasto DESC";

    private static final String SQL_LISTAR_GASTOS_RANGO =
            SQL_SELECT_GASTO + " WHERE g.id_empresa = ? " +
            "AND g.fecha BETWEEN ? AND ? " +
            "ORDER BY g.fecha DESC, g.id_gasto DESC";

    private static final String SQL_BUSCAR_GASTO =
            SQL_SELECT_GASTO + " WHERE g.id_gasto = ? AND g.id_empresa = ?";

    private static final String SQL_INSERTAR_GASTO =
            "INSERT INTO gasto(id_categoria_gasto, concepto, monto, fecha, descripcion, " +
            "id_empresa) VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR_GASTO =
            "UPDATE gasto SET id_categoria_gasto = ?, concepto = ?, monto = ?, " +
            "fecha = ?, descripcion = ? WHERE id_gasto = ? AND id_empresa = ?";

    private static final String SQL_ELIMINAR_GASTO =
            "DELETE FROM gasto WHERE id_gasto = ? AND id_empresa = ?";

    private static final String SQL_EXISTE_ORDEN_EMPRESA =
            "SELECT 1 FROM orden_trabajo ot " +
            "INNER JOIN vehiculo v ON v.id_vehiculo = ot.id_vehiculo " +
            "INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "WHERE ot.id_orden_trabajo = ? AND c.id_empresa = ?";

    private static final String SQL_EXISTE_METODO_PAGO =
            "SELECT 1 FROM metodo_de_pago WHERE id_metodo_pago = ?";

    private static final String SQL_EXISTE_CATEGORIA_GASTO =
            "SELECT 1 FROM categoria_gasto WHERE id_categoria_gasto = ?";

    private static final String SQL_SIGUIENTE_CODIGO_PAGO =
            "SELECT COALESCE(MAX(codigo_pago), 0) + 1 FROM pago WHERE id_empresa = ?";

    private static final String SQL_LISTAR_CATEGORIAS_GASTO =
            "SELECT id_categoria_gasto, nombre, descripcion " +
            "FROM categoria_gasto ORDER BY nombre";

    private static final String SQL_LISTAR_METODOS_PAGO =
            "SELECT id_metodo_pago, nombre_metodo, descripcion " +
            "FROM metodo_de_pago ORDER BY nombre_metodo";

    // ---------------------------------------------------------------------
    // Pago / factura
    // ---------------------------------------------------------------------

    /**
     * Registra un pago. Si el pago llega con {@code codigoPago <= 0}, el DAO
     * genera el siguiente código de la empresa. El {@code idEmpresa} se toma
     * de la sesión y se guarda también en {@code pago.id_empresa}.
     */
    public long registrarPago(Pago pago, long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        if (pago == null) {
            throw new IllegalArgumentException("El pago no puede ser nulo.");
        }
        pago.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                validarOrdenDeEmpresa(conexion, pago.getIdOrdenTrabajo(), idEmpresa);
                validarMetodoPago(conexion, pago.getMetodoPago().getIdMetodoPago());

                long codigo = pago.getCodigoPago() > 0
                        ? pago.getCodigoPago()
                        : generarCodigoPago(conexion, idEmpresa);

                long idPago = insertarPago(conexion, pago, codigo, idEmpresa);
                pago.setCodigoPago(codigo);
                pago.setIdEmpresa(idEmpresa);

                auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_PAGO,
                        AuditoriaJdbcDAO.ENTIDAD_PAGO, idPago,
                        "Pago registrado con código " + codigo);

                conexion.commit();
                return idPago;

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
            throw new RuntimeException("Error al registrar el pago", e);
        }
    }

    public List<Pago> listarPagos(long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        return consultarPagos(SQL_LISTAR_PAGOS, idEmpresa, null, null);
    }

    public List<Pago> listarPagosPorRango(long idEmpresa, LocalDate desde, LocalDate hasta) {
        validarIdEmpresa(idEmpresa);
        validarRango(desde, hasta);
        return consultarPagos(SQL_LISTAR_PAGOS_RANGO, idEmpresa, desde, hasta);
    }

    public Pago buscarPagoPorId(long idPago, long idEmpresa) {
        if (idPago <= 0) {
            throw new IllegalArgumentException("El id_pago debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_PAGO)) {

            ps.setLong(1, idPago);
            ps.setLong(2, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapearPago(rs) : null;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar el pago", e);
        }
    }

    /**
     * Actualiza los datos editables de un pago: estado, método, monto y fecha.
     * El {@code codigo_pago} y la orden de trabajo no cambian.
     */
    public boolean actualizarPago(Pago pago, long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        if (pago == null) {
            throw new IllegalArgumentException("El pago no puede ser nulo.");
        }
        if (pago.getIdPago() <= 0) {
            throw new IllegalArgumentException("El id_pago debe ser mayor que cero.");
        }
        pago.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                validarMetodoPago(conexion, pago.getMetodoPago().getIdMetodoPago());

                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ACTUALIZAR_PAGO)) {
                    ps.setBoolean(1, pago.isPagado());
                    ps.setLong(2, pago.getMetodoPago().getIdMetodoPago());
                    ps.setBigDecimal(3, pago.getMontoAPagar());
                    ps.setDate(4, Date.valueOf(pago.getFechaPago()));
                    ps.setLong(5, idEmpresa);
                    ps.setLong(6, pago.getIdPago());
                    ps.setLong(7, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ACTUALIZAR,
                            AuditoriaJdbcDAO.ENTIDAD_PAGO, pago.getIdPago(),
                            "Pago actualizado");
                }

                conexion.commit();
                if (filas > 0) {
                    pago.setIdEmpresa(idEmpresa);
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
            throw new RuntimeException("Error al actualizar el pago", e);
        }
    }

    /** Marca el pago como pagado o pendiente sin tocar los demás datos. */
    public boolean cambiarEstadoPago(long idPago, boolean pagado, long idEmpresa) {
        if (idPago <= 0) {
            throw new IllegalArgumentException("El id_pago debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ACTUALIZAR_ESTADO_PAGO)) {
                    ps.setBoolean(1, pagado);
                    ps.setLong(2, idPago);
                    ps.setLong(3, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CAMBIAR_ESTADO,
                            AuditoriaJdbcDAO.ENTIDAD_PAGO, idPago,
                            "Estado del pago actualizado");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw new RuntimeException("Error al cambiar el estado del pago", e);
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al cambiar el estado del pago", e);
        }
    }

    /**
     * Baja física del pago. La tabla no tiene borrado lógico; si el pago tiene
     * historial asociado, la FK lo impide y se informa el motivo.
     */
    public boolean eliminarPago(long idPago, long idEmpresa) {
        if (idPago <= 0) {
            throw new IllegalArgumentException("El id_pago debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ELIMINAR_PAGO)) {
                    ps.setLong(1, idPago);
                    ps.setLong(2, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ELIMINAR,
                            AuditoriaJdbcDAO.ENTIDAD_PAGO, idPago,
                            "Pago eliminado");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                if ("23503".equals(e.getSQLState())) {
                    throw new IllegalArgumentException(
                            "No se puede eliminar el pago porque tiene historial asociado.", e);
                }
                throw new RuntimeException("Error al eliminar el pago", e);
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al eliminar el pago", e);
        }
    }

    // ---------------------------------------------------------------------
    // Gasto
    // ---------------------------------------------------------------------

    public long registrarGasto(Gasto gasto, long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        if (gasto == null) {
            throw new IllegalArgumentException("El gasto no puede ser nulo.");
        }
        gasto.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                if (gasto.getIdCategoriaGasto() != null) {
                    validarCategoriaGasto(conexion, gasto.getIdCategoriaGasto());
                }

                long idGasto = insertarGasto(conexion, gasto, idEmpresa);
                gasto.setIdEmpresa(idEmpresa);

                auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CREAR,
                        AuditoriaJdbcDAO.ENTIDAD_GASTO, idGasto,
                        "Gasto registrado: " + gasto.getConcepto());

                conexion.commit();
                return idGasto;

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
            throw new RuntimeException("Error al registrar el gasto", e);
        }
    }

    public List<Gasto> listarGastos(long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        return consultarGastos(SQL_LISTAR_GASTOS, idEmpresa, null, null);
    }

    public List<Gasto> listarGastosPorRango(long idEmpresa, LocalDate desde, LocalDate hasta) {
        validarIdEmpresa(idEmpresa);
        validarRango(desde, hasta);
        return consultarGastos(SQL_LISTAR_GASTOS_RANGO, idEmpresa, desde, hasta);
    }

    public Gasto buscarGastoPorId(long idGasto, long idEmpresa) {
        if (idGasto <= 0) {
            throw new IllegalArgumentException("El id_gasto debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_GASTO)) {

            ps.setLong(1, idGasto);
            ps.setLong(2, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapearGasto(rs) : null;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar el gasto", e);
        }
    }

    public boolean actualizarGasto(Gasto gasto, long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        if (gasto == null) {
            throw new IllegalArgumentException("El gasto no puede ser nulo.");
        }
        if (gasto.getIdGasto() <= 0) {
            throw new IllegalArgumentException("El id_gasto debe ser mayor que cero.");
        }
        gasto.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                if (gasto.getIdCategoriaGasto() != null) {
                    validarCategoriaGasto(conexion, gasto.getIdCategoriaGasto());
                }

                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ACTUALIZAR_GASTO)) {
                    setDatosGasto(ps, gasto);
                    ps.setLong(6, gasto.getIdGasto());
                    ps.setLong(7, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ACTUALIZAR,
                            AuditoriaJdbcDAO.ENTIDAD_GASTO, gasto.getIdGasto(),
                            "Gasto actualizado: " + gasto.getConcepto());
                }

                conexion.commit();
                if (filas > 0) {
                    gasto.setIdEmpresa(idEmpresa);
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
            throw new RuntimeException("Error al actualizar el gasto", e);
        }
    }

    public boolean eliminarGasto(long idGasto, long idEmpresa) {
        if (idGasto <= 0) {
            throw new IllegalArgumentException("El id_gasto debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ELIMINAR_GASTO)) {
                    ps.setLong(1, idGasto);
                    ps.setLong(2, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ELIMINAR,
                            AuditoriaJdbcDAO.ENTIDAD_GASTO, idGasto,
                            "Gasto eliminado");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw new RuntimeException("Error al eliminar el gasto", e);
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al eliminar el gasto", e);
        }
    }

    // ---------------------------------------------------------------------
    // Catálogos
    // ---------------------------------------------------------------------

    public List<CategoriaGasto> listarCategoriasGasto() {
        List<CategoriaGasto> categorias = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps =
                     conexion.prepareStatement(SQL_LISTAR_CATEGORIAS_GASTO);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                categorias.add(new CategoriaGasto(
                        rs.getLong("id_categoria_gasto"),
                        rs.getString("nombre"),
                        rs.getString("descripcion")));
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar las categorías de gasto", e);
        }

        return categorias;
    }

    public List<MetodoPago> listarMetodosPago() {
        List<MetodoPago> metodos = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_METODOS_PAGO);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                MetodoPago metodo = new MetodoPago();
                metodo.setIdMetodoPago(rs.getLong("id_metodo_pago"));
                metodo.setNombreMetodo(rs.getString("nombre_metodo"));
                metodo.setDescripcion(rs.getString("descripcion"));
                metodos.add(metodo);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar los métodos de pago", e);
        }

        return metodos;
    }

    // ---------------------------------------------------------------------
    // Inserción y helpers de escritura
    // ---------------------------------------------------------------------

    private long insertarPago(Connection conexion, Pago pago, long codigo, long idEmpresa)
            throws SQLException {

        try (PreparedStatement ps = conexion.prepareStatement(
                SQL_INSERTAR_PAGO, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, codigo);
            ps.setLong(2, pago.getIdOrdenTrabajo());
            ps.setBoolean(3, pago.isPagado());
            ps.setLong(4, pago.getMetodoPago().getIdMetodoPago());
            ps.setBigDecimal(5, pago.getMontoAPagar());
            ps.setDate(6, Date.valueOf(pago.getFechaPago()));
            ps.setLong(7, idEmpresa);
            ps.executeUpdate();

            long idPago = obtenerIdGenerado(ps, "pago");
            pago.setIdPago(idPago);
            return idPago;
        }
    }

    private long insertarGasto(Connection conexion, Gasto gasto, long idEmpresa)
            throws SQLException {

        try (PreparedStatement ps = conexion.prepareStatement(
                SQL_INSERTAR_GASTO, Statement.RETURN_GENERATED_KEYS)) {

            setDatosGasto(ps, gasto);
            ps.setLong(6, idEmpresa);
            ps.executeUpdate();

            long idGasto = obtenerIdGenerado(ps, "gasto");
            gasto.setIdGasto(idGasto);
            return idGasto;
        }
    }

    /**
     * Deja los parámetros 1 a 5 listos para el INSERT y el UPDATE de gasto:
     * categoría, concepto, monto, fecha y descripción.
     */
    private void setDatosGasto(PreparedStatement ps, Gasto gasto) throws SQLException {
        if (gasto.getIdCategoriaGasto() != null) {
            ps.setLong(1, gasto.getIdCategoriaGasto());
        } else {
            ps.setNull(1, Types.BIGINT);
        }

        ps.setString(2, gasto.getConcepto().trim());
        ps.setBigDecimal(3, gasto.getMonto());
        ps.setDate(4, Date.valueOf(gasto.getFecha()));

        if (gasto.getDescripcion() != null) {
            ps.setString(5, gasto.getDescripcion());
        } else {
            ps.setNull(5, Types.VARCHAR);
        }
    }

    private long generarCodigoPago(Connection conexion, long idEmpresa) throws SQLException {
        try (PreparedStatement ps =
                     conexion.prepareStatement(SQL_SIGUIENTE_CODIGO_PAGO)) {
            ps.setLong(1, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("No se pudo generar el código del pago.");
                }
                return rs.getLong(1);
            }
        }
    }

    // ---------------------------------------------------------------------
    // Validaciones contra la BD
    // ---------------------------------------------------------------------

    private void validarOrdenDeEmpresa(Connection conexion, long idOrden, long idEmpresa)
            throws SQLException {

        try (PreparedStatement ps =
                     conexion.prepareStatement(SQL_EXISTE_ORDEN_EMPRESA)) {
            ps.setLong(1, idOrden);
            ps.setLong(2, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException(
                            "La orden de trabajo no existe o no pertenece a la empresa.");
                }
            }
        }
    }

    private void validarMetodoPago(Connection conexion, long idMetodo) throws SQLException {
        try (PreparedStatement ps =
                     conexion.prepareStatement(SQL_EXISTE_METODO_PAGO)) {
            ps.setLong(1, idMetodo);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException(
                            "El método de pago seleccionado no existe.");
                }
            }
        }
    }

    private void validarCategoriaGasto(Connection conexion, long idCategoria)
            throws SQLException {

        try (PreparedStatement ps =
                     conexion.prepareStatement(SQL_EXISTE_CATEGORIA_GASTO)) {
            ps.setLong(1, idCategoria);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException(
                            "La categoría de gasto seleccionada no existe.");
                }
            }
        }
    }

    private void validarRango(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) {
            throw new IllegalArgumentException(
                    "Las fechas de inicio y fin del rango son obligatorias.");
        }
        if (hasta.isBefore(desde)) {
            throw new IllegalArgumentException(
                    "La fecha de fin del rango no puede ser anterior a la de inicio.");
        }
    }

    // ---------------------------------------------------------------------
    // Consulta y mapeo
    // ---------------------------------------------------------------------

    private List<Pago> consultarPagos(String sql, long idEmpresa,
                                      LocalDate desde, LocalDate hasta) {
        List<Pago> pagos = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setLong(1, idEmpresa);
            if (desde != null && hasta != null) {
                ps.setDate(2, Date.valueOf(desde));
                ps.setDate(3, Date.valueOf(hasta));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pagos.add(mapearPago(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar los pagos", e);
        }

        return pagos;
    }

    private List<Gasto> consultarGastos(String sql, long idEmpresa,
                                        LocalDate desde, LocalDate hasta) {
        List<Gasto> gastos = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setLong(1, idEmpresa);
            if (desde != null && hasta != null) {
                ps.setDate(2, Date.valueOf(desde));
                ps.setDate(3, Date.valueOf(hasta));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    gastos.add(mapearGasto(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar los gastos", e);
        }

        return gastos;
    }

    private Pago mapearPago(ResultSet rs) throws SQLException {
        Pago pago = new Pago();
        pago.setIdPago(rs.getLong("id_pago"));
        pago.setCodigoPago(rs.getLong("codigo_pago"));
        pago.setIdOrdenTrabajo(rs.getLong("id_orden_trabajo"));
        pago.setPagado(rs.getBoolean("pagado"));
        pago.setMontoAPagar(rs.getBigDecimal("monto_a_pagar"));
        pago.setFechaPago(rs.getDate("fecha_pago").toLocalDate());

        long idEmpresa = rs.getLong("id_empresa");
        pago.setIdEmpresa(rs.wasNull() ? null : idEmpresa);

        MetodoPago metodo = new MetodoPago();
        metodo.setIdMetodoPago(rs.getLong("id_metodo_pago"));
        metodo.setNombreMetodo(rs.getString("nombre_metodo"));
        metodo.setDescripcion(rs.getString("metodo_descripcion"));
        pago.setMetodoPago(metodo);

        pago.setIdCliente(rs.getLong("id_cliente"));
        pago.setNombreCliente(rs.getString("nombre_cliente"));
        pago.setPatente(rs.getString("patente"));
        pago.setNombreServicio(rs.getString("nombre_servicio"));
        pago.setTipoMantenimiento(rs.getString("tipo_mantenimiento"));
        return pago;
    }

    private Gasto mapearGasto(ResultSet rs) throws SQLException {
        Gasto gasto = new Gasto();
        gasto.setIdGasto(rs.getLong("id_gasto"));
        gasto.setIdEmpresa(rs.getLong("id_empresa"));

        long idCategoria = rs.getLong("id_categoria_gasto");
        gasto.setIdCategoriaGasto(rs.wasNull() ? null : idCategoria);

        gasto.setNombreCategoria(rs.getString("nombre_categoria"));
        gasto.setConcepto(rs.getString("concepto"));
        gasto.setMonto(rs.getBigDecimal("monto"));
        gasto.setFecha(rs.getDate("fecha").toLocalDate());
        gasto.setDescripcion(rs.getString("descripcion"));
        gasto.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
        return gasto;
    }

    // ---------------------------------------------------------------------
    // Utilidades
    // ---------------------------------------------------------------------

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
                    "La orden, el método de pago o la categoría asociada no existe.", e);
        }
        if ("23505".equals(e.getSQLState())) {
            return new IllegalArgumentException(
                    "El movimiento financiero entra en conflicto con otro registro.", e);
        }
        if ("22001".equals(e.getSQLState())) {
            return new IllegalArgumentException(
                    "Uno de los textos supera el largo permitido por la base de datos.", e);
        }
        return new RuntimeException("Error al " + accion + " el movimiento financiero", e);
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
