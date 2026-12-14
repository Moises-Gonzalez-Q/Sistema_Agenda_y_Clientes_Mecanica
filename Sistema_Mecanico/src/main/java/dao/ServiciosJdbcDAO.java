package dao;

import config.ConexionBD;
import model.mainmodels.EstadoOrden;
import model.mainmodels.OrdenTrabajo;
import model.mainmodels.PrioridadOrden;
import model.mainmodels.Servicio;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de la vista de Servicios.
 *
 * Coordina las tablas {@code servicio} (catálogo por empresa) y
 * {@code orden_trabajo} (órdenes del taller). El detalle multilínea de una
 * orden vive en {@code servicios_orden} y queda fuera de este DAO: la orden
 * referencia un servicio principal mediante {@code orden_trabajo.id_servicio}.
 *
 * Toda consulta de órdenes se filtra por empresa a través del JOIN
 * {@code orden_trabajo -> vehiculo -> cliente}; nunca se confía en un
 * {@code id_empresa} que venga de la vista.
 */
public class ServiciosJdbcDAO {

    private final AuditoriaJdbcDAO auditoria = new AuditoriaJdbcDAO();

    private static final String SQL_SELECT_SERVICIO =
            "SELECT id_servicio, id_empresa, nombre, descripcion, tipo_mantenimiento, " +
            "duracion_estimada_min, precio_mano_obra, incluye_repuestos, activo, creado_en " +
            "FROM servicio";

    private static final String SQL_LISTAR_SERVICIOS =
            SQL_SELECT_SERVICIO + " WHERE id_empresa = ? ORDER BY nombre";

    private static final String SQL_LISTAR_SERVICIOS_ACTIVOS =
            SQL_SELECT_SERVICIO + " WHERE id_empresa = ? AND activo = true ORDER BY nombre";

    private static final String SQL_BUSCAR_SERVICIO =
            SQL_SELECT_SERVICIO + " WHERE id_servicio = ? AND id_empresa = ?";

    private static final String SQL_INSERTAR_SERVICIO =
            "INSERT INTO servicio(id_empresa, nombre, descripcion, tipo_mantenimiento, " +
            "duracion_estimada_min, precio_mano_obra, incluye_repuestos, activo) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR_SERVICIO =
            "UPDATE servicio SET nombre = ?, descripcion = ?, tipo_mantenimiento = ?, " +
            "duracion_estimada_min = ?, precio_mano_obra = ?, incluye_repuestos = ?, " +
            "activo = ? WHERE id_servicio = ? AND id_empresa = ?";

    private static final String SQL_DESACTIVAR_SERVICIO =
            "UPDATE servicio SET activo = false " +
            "WHERE id_servicio = ? AND id_empresa = ? AND activo = true";

    private static final String SQL_SELECT_ORDEN =
            "SELECT ot.id_orden_trabajo, ot.fecha_ingreso, ot.fecha_entrega, ot.diagnostico, " +
            "ot.kilometraje_entrada, ot.id_vehiculo, ot.id_agenda, ot.id_empleado, " +
            "ot.id_servicio, ot.estado, ot.prioridad, ot.porcentaje_avance, " +
            "ot.costo_estimado, ot.fecha_creacion, " +
            "v.patente, ma.nombre_marca, mo.nombre_modelo, " +
            "c.nombre AS nombre_cliente, e.nombre_mecanico AS nombre_empleado, " +
            "s.nombre AS nombre_servicio " +
            "FROM orden_trabajo ot " +
            "INNER JOIN vehiculo v ON v.id_vehiculo = ot.id_vehiculo " +
            "INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "INNER JOIN empleado e ON e.id_empleado = ot.id_empleado " +
            "LEFT JOIN marca ma ON ma.id_marca = v.id_marca " +
            "LEFT JOIN modelo mo ON mo.id_modelo = v.id_modelo " +
            "LEFT JOIN servicio s ON s.id_servicio = ot.id_servicio";

    private static final String SQL_LISTAR_ORDENES =
            SQL_SELECT_ORDEN +
            " WHERE c.id_empresa = ? ORDER BY ot.fecha_ingreso DESC, ot.id_orden_trabajo DESC";

    private static final String SQL_BUSCAR_ORDEN =
            SQL_SELECT_ORDEN + " WHERE ot.id_orden_trabajo = ? AND c.id_empresa = ?";

    private static final String SQL_INSERTAR_ORDEN =
            "INSERT INTO orden_trabajo(fecha_ingreso, fecha_entrega, diagnostico, " +
            "kilometraje_entrada, id_vehiculo, id_agenda, id_empleado, id_servicio, " +
            "estado, prioridad, porcentaje_avance, costo_estimado) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR_ORDEN =
            "UPDATE orden_trabajo SET fecha_ingreso = ?, fecha_entrega = ?, " +
            "diagnostico = ?, kilometraje_entrada = ?, id_vehiculo = ?, id_agenda = ?, " +
            "id_empleado = ?, id_servicio = ?, estado = ?, prioridad = ?, " +
            "porcentaje_avance = ?, costo_estimado = ? " +
            "WHERE id_orden_trabajo = ? AND EXISTS ( " +
            "  SELECT 1 FROM vehiculo v " +
            "  INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "  WHERE v.id_vehiculo = orden_trabajo.id_vehiculo " +
            "    AND c.id_empresa = ?" +
            ")";

    private static final String SQL_ELIMINAR_ORDEN =
            "DELETE FROM orden_trabajo " +
            "WHERE id_orden_trabajo = ? AND EXISTS ( " +
            "  SELECT 1 FROM vehiculo v " +
            "  INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "  WHERE v.id_vehiculo = orden_trabajo.id_vehiculo " +
            "    AND c.id_empresa = ?" +
            ")";

    private static final String SQL_EXISTE_VEHICULO_EMPRESA =
            "SELECT 1 FROM vehiculo v " +
            "INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "WHERE v.id_vehiculo = ? AND c.id_empresa = ?";

    private static final String SQL_EXISTE_EMPLEADO_EMPRESA =
            "SELECT 1 FROM empleado WHERE id_empleado = ? AND id_empresa = ?";

    private static final String SQL_EXISTE_SERVICIO_EMPRESA =
            "SELECT 1 FROM servicio WHERE id_servicio = ? AND id_empresa = ?";

    private static final String SQL_EXISTE_AGENDA_EMPRESA =
            "SELECT 1 FROM agenda a " +
            "INNER JOIN vehiculo v ON v.id_vehiculo = a.id_vehiculo " +
            "INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "WHERE a.id_agenda = ? AND c.id_empresa = ?";

    // ---------------------------------------------------------------------
    // Servicio: alta, consulta, actualización y baja lógica
    // ---------------------------------------------------------------------

    /**
     * Crea un servicio con todos los datos persistibles de la tabla
     * {@code servicio}, salvo la PK y {@code creado_en} (los genera la BD).
     */
    public long registrarServicio(Servicio servicio, long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        if (servicio == null) {
            throw new IllegalArgumentException("El servicio no puede ser nulo.");
        }
        servicio.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                long idServicio = insertarServicio(conexion, servicio, idEmpresa);

                auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CREAR,
                        AuditoriaJdbcDAO.ENTIDAD_SERVICIO, idServicio,
                        "Servicio creado: " + servicio.getNombre());

                conexion.commit();
                return idServicio;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw traducirErrorServicio(e, "registrar");
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar el servicio", e);
        }
    }

    public List<Servicio> listarServicios(long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        return consultarServicios(SQL_LISTAR_SERVICIOS, idEmpresa);
    }

    public List<Servicio> listarServiciosActivos(long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        return consultarServicios(SQL_LISTAR_SERVICIOS_ACTIVOS, idEmpresa);
    }

    public Servicio buscarServicioPorId(long idServicio, long idEmpresa) {
        if (idServicio <= 0) {
            throw new IllegalArgumentException("El id_servicio debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_SERVICIO)) {

            ps.setLong(1, idServicio);
            ps.setLong(2, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapearServicio(rs) : null;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar el servicio", e);
        }
    }

    public boolean actualizarServicio(Servicio servicio, long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        if (servicio == null) {
            throw new IllegalArgumentException("El servicio no puede ser nulo.");
        }
        if (servicio.getIdServicio() <= 0) {
            throw new IllegalArgumentException("El id_servicio debe ser mayor que cero.");
        }
        servicio.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ACTUALIZAR_SERVICIO)) {

                    setDatosServicio(ps, servicio, idEmpresa, false);
                    ps.setLong(8, servicio.getIdServicio());
                    ps.setLong(9, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ACTUALIZAR,
                            AuditoriaJdbcDAO.ENTIDAD_SERVICIO, servicio.getIdServicio(),
                            "Servicio actualizado: " + servicio.getNombre());
                }

                conexion.commit();
                if (filas > 0) {
                    servicio.setIdEmpresa(idEmpresa);
                }
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw traducirErrorServicio(e, "actualizar");
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al actualizar el servicio", e);
        }
    }

    /** Baja lógica: {@code activo = false}. */
    public boolean eliminarServicio(long idServicio, long idEmpresa) {
        if (idServicio <= 0) {
            throw new IllegalArgumentException("El id_servicio debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_DESACTIVAR_SERVICIO)) {
                    ps.setLong(1, idServicio);
                    ps.setLong(2, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ELIMINAR,
                            AuditoriaJdbcDAO.ENTIDAD_SERVICIO, idServicio,
                            "Servicio dado de baja");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw new RuntimeException("Error al eliminar el servicio", e);
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al eliminar el servicio", e);
        }
    }

    // ---------------------------------------------------------------------
    // Orden de trabajo: alta, consulta, actualización y baja
    // ---------------------------------------------------------------------

    /**
     * Crea una orden de trabajo con todos los datos persistibles de la tabla
     * {@code orden_trabajo}, salvo la PK y {@code fecha_creacion} (los genera
     * la BD). El {@code id_empresa} se usa para validar que el vehículo, el
     * empleado, el servicio y la agenda pertenezcan a la empresa.
     */
    public long registrarOrdenTrabajo(OrdenTrabajo orden, long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        if (orden == null) {
            throw new IllegalArgumentException("La orden de trabajo no puede ser nula.");
        }
        normalizarDominios(orden);
        orden.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                validarReferenciasOrden(conexion, orden, idEmpresa);
                long idOrden = insertarOrdenTrabajo(conexion, orden);

                auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CREAR,
                        AuditoriaJdbcDAO.ENTIDAD_ORDEN_TRABAJO, idOrden,
                        "Orden de trabajo creada");

                conexion.commit();
                return idOrden;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw traducirErrorOrden(e, "registrar");
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar la orden de trabajo", e);
        }
    }

    public List<OrdenTrabajo> listarOrdenes(long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        List<OrdenTrabajo> ordenes = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_ORDENES)) {

            ps.setLong(1, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ordenes.add(mapearOrden(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar las órdenes de trabajo", e);
        }

        return ordenes;
    }

    public OrdenTrabajo buscarOrdenPorId(long idOrdenTrabajo, long idEmpresa) {
        if (idOrdenTrabajo <= 0) {
            throw new IllegalArgumentException("El id_orden_trabajo debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_ORDEN)) {

            ps.setLong(1, idOrdenTrabajo);
            ps.setLong(2, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapearOrden(rs) : null;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar la orden de trabajo", e);
        }
    }

    public boolean actualizarOrdenTrabajo(OrdenTrabajo orden, long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        if (orden == null) {
            throw new IllegalArgumentException("La orden de trabajo no puede ser nula.");
        }
        if (orden.getIdOrdenTrabajo() <= 0) {
            throw new IllegalArgumentException("El id_orden_trabajo debe ser mayor que cero.");
        }
        normalizarDominios(orden);
        orden.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                validarReferenciasOrden(conexion, orden, idEmpresa);

                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ACTUALIZAR_ORDEN)) {
                    setDatosOrden(ps, orden);
                    ps.setLong(13, orden.getIdOrdenTrabajo());
                    ps.setLong(14, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ACTUALIZAR,
                            AuditoriaJdbcDAO.ENTIDAD_ORDEN_TRABAJO,
                            orden.getIdOrdenTrabajo(), "Orden de trabajo actualizada");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw traducirErrorOrden(e, "actualizar");
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al actualizar la orden de trabajo", e);
        }
    }

    /**
     * Baja física de la orden. La tabla no tiene columna {@code activo}; si la
     * orden ya tiene pagos, repuestos, historial o una cita asociada, la FK
     * impide el borrado y se devuelve un error de negocio. En ese caso debe
     * usarse {@code estado = 'cancelado'} mediante {@link #actualizarOrdenTrabajo}.
     */
    public boolean eliminarOrdenTrabajo(long idOrdenTrabajo, long idEmpresa) {
        if (idOrdenTrabajo <= 0) {
            throw new IllegalArgumentException("El id_orden_trabajo debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ELIMINAR_ORDEN)) {
                    ps.setLong(1, idOrdenTrabajo);
                    ps.setLong(2, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ELIMINAR,
                            AuditoriaJdbcDAO.ENTIDAD_ORDEN_TRABAJO, idOrdenTrabajo,
                            "Orden de trabajo eliminada");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                if ("23503".equals(e.getSQLState())) {
                    throw new IllegalArgumentException(
                            "No se puede eliminar la orden de trabajo porque tiene pagos, " +
                            "repuestos, servicios de la orden, historial, estados o una cita " +
                            "asociada.", e);
                }
                throw new RuntimeException("Error al eliminar la orden de trabajo", e);
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al eliminar la orden de trabajo", e);
        }
    }

    // ---------------------------------------------------------------------
    // Inserción y helpers de escritura
    // ---------------------------------------------------------------------

    private long insertarServicio(Connection conexion, Servicio servicio, long idEmpresa)
            throws SQLException {

        try (PreparedStatement ps = conexion.prepareStatement(
                SQL_INSERTAR_SERVICIO, Statement.RETURN_GENERATED_KEYS)) {

            setDatosServicio(ps, servicio, idEmpresa, true);
            ps.executeUpdate();

            long idServicio = obtenerIdGenerado(ps, "servicio");
            servicio.setIdServicio(idServicio);
            servicio.setIdEmpresa(idEmpresa);
            return idServicio;
        }
    }

    private long insertarOrdenTrabajo(Connection conexion, OrdenTrabajo orden)
            throws SQLException {

        try (PreparedStatement ps = conexion.prepareStatement(
                SQL_INSERTAR_ORDEN, Statement.RETURN_GENERATED_KEYS)) {

            setDatosOrden(ps, orden);
            ps.executeUpdate();

            long idOrden = obtenerIdGenerado(ps, "orden de trabajo");
            orden.setIdOrdenTrabajo(idOrden);
            return idOrden;
        }
    }

    private void setDatosServicio(PreparedStatement ps, Servicio servicio,
                                  long idEmpresa, boolean incluirEmpresa)
            throws SQLException {
        int i = 1;

        if (incluirEmpresa) {
            ps.setLong(i++, idEmpresa);
        }

        ps.setString(i++, servicio.getNombre().trim());
        ps.setString(i++, servicio.getDescripcion());
        ps.setString(i++, servicio.getTipoMantenimiento());

        if (servicio.getDuracionEstimadaMin() != null) {
            ps.setInt(i++, servicio.getDuracionEstimadaMin());
        } else {
            ps.setNull(i++, Types.INTEGER);
        }

        ps.setBigDecimal(i++, servicio.getPrecioManoObra());
        ps.setBoolean(i++, servicio.isIncluyeRepuestos());
        ps.setBoolean(i, servicio.isActivo());
    }

    private void setDatosOrden(PreparedStatement ps, OrdenTrabajo orden)
            throws SQLException {
        int i = 1;

        ps.setDate(i++, Date.valueOf(orden.getFechaIngreso()));

        if (orden.getFechaEntrega() != null) {
            ps.setDate(i++, Date.valueOf(orden.getFechaEntrega()));
        } else {
            ps.setNull(i++, Types.DATE);
        }

        ps.setString(i++, orden.getDiagnostico().trim());
        ps.setInt(i++, orden.getKilometrajeEntrada());
        ps.setLong(i++, orden.getIdVehiculo());

        if (orden.getIdAgenda() != null) {
            ps.setLong(i++, orden.getIdAgenda());
        } else {
            ps.setNull(i++, Types.BIGINT);
        }

        ps.setLong(i++, orden.getIdEmpleado());

        if (orden.getIdServicio() != null) {
            ps.setLong(i++, orden.getIdServicio());
        } else {
            ps.setNull(i++, Types.BIGINT);
        }

        ps.setString(i++, orden.getEstado());

        if (orden.getPrioridad() != null) {
            ps.setString(i++, orden.getPrioridad());
        } else {
            ps.setNull(i++, Types.VARCHAR);
        }

        if (orden.getPorcentajeAvance() != null) {
            ps.setInt(i++, orden.getPorcentajeAvance());
        } else {
            ps.setNull(i++, Types.SMALLINT);
        }

        if (orden.getCostoEstimado() != null) {
            ps.setBigDecimal(i, orden.getCostoEstimado());
        } else {
            ps.setNull(i, Types.NUMERIC);
        }
    }

    // ---------------------------------------------------------------------
    // Validaciones contra la BD
    // ---------------------------------------------------------------------

    private void validarReferenciasOrden(Connection conexion, OrdenTrabajo orden,
                                         long idEmpresa) throws SQLException {

        if (!existe(conexion, SQL_EXISTE_VEHICULO_EMPRESA,
                orden.getIdVehiculo(), idEmpresa)) {
            throw new IllegalArgumentException(
                    "El vehículo seleccionado no existe o no pertenece a la empresa.");
        }
        if (!existe(conexion, SQL_EXISTE_EMPLEADO_EMPRESA,
                orden.getIdEmpleado(), idEmpresa)) {
            throw new IllegalArgumentException(
                    "El empleado seleccionado no existe o no pertenece a la empresa.");
        }
        if (orden.getIdServicio() != null
                && !existe(conexion, SQL_EXISTE_SERVICIO_EMPRESA,
                        orden.getIdServicio(), idEmpresa)) {
            throw new IllegalArgumentException(
                    "El servicio seleccionado no existe o no pertenece a la empresa.");
        }
        if (orden.getIdAgenda() != null
                && !existe(conexion, SQL_EXISTE_AGENDA_EMPRESA,
                        orden.getIdAgenda(), idEmpresa)) {
            throw new IllegalArgumentException(
                    "La cita seleccionada no existe o no pertenece a la empresa.");
        }
    }

    private boolean existe(Connection conexion, String sql, long id, long idEmpresa)
            throws SQLException {

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setLong(2, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // ---------------------------------------------------------------------
    // Consulta y mapeo
    // ---------------------------------------------------------------------

    private List<Servicio> consultarServicios(String sql, long idEmpresa) {
        List<Servicio> servicios = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setLong(1, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    servicios.add(mapearServicio(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar los servicios", e);
        }

        return servicios;
    }

    private Servicio mapearServicio(ResultSet rs) throws SQLException {
        Servicio servicio = new Servicio();
        servicio.setIdServicio(rs.getLong("id_servicio"));
        servicio.setIdEmpresa(rs.getLong("id_empresa"));
        servicio.setNombre(rs.getString("nombre"));
        servicio.setDescripcion(rs.getString("descripcion"));
        servicio.setTipoMantenimiento(rs.getString("tipo_mantenimiento"));

        int duracion = rs.getInt("duracion_estimada_min");
        servicio.setDuracionEstimadaMin(rs.wasNull() ? null : duracion);

        servicio.setPrecioManoObra(rs.getBigDecimal("precio_mano_obra"));
        servicio.setIncluyeRepuestos(rs.getBoolean("incluye_repuestos"));
        servicio.setActivo(rs.getBoolean("activo"));
        servicio.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
        return servicio;
    }

    private OrdenTrabajo mapearOrden(ResultSet rs) throws SQLException {
        OrdenTrabajo orden = new OrdenTrabajo();
        orden.setIdOrdenTrabajo(rs.getLong("id_orden_trabajo"));
        orden.setFechaIngreso(rs.getDate("fecha_ingreso").toLocalDate());

        Date fechaEntrega = rs.getDate("fecha_entrega");
        orden.setFechaEntrega(fechaEntrega == null ? null : fechaEntrega.toLocalDate());

        orden.setDiagnostico(rs.getString("diagnostico"));
        orden.setKilometrajeEntrada(rs.getInt("kilometraje_entrada"));
        orden.setIdVehiculo(rs.getLong("id_vehiculo"));

        long idAgenda = rs.getLong("id_agenda");
        orden.setIdAgenda(rs.wasNull() ? null : idAgenda);

        orden.setIdEmpleado(rs.getLong("id_empleado"));

        long idServicio = rs.getLong("id_servicio");
        orden.setIdServicio(rs.wasNull() ? null : idServicio);

        orden.setEstado(rs.getString("estado"));
        orden.setPrioridad(rs.getString("prioridad"));

        int porcentaje = rs.getInt("porcentaje_avance");
        orden.setPorcentajeAvance(rs.wasNull() ? null : porcentaje);

        orden.setCostoEstimado(rs.getBigDecimal("costo_estimado"));
        orden.setFechaCreacion(rs.getObject("fecha_creacion", OffsetDateTime.class));

        orden.setPatenteVehiculo(rs.getString("patente"));
        orden.setNombreMarca(rs.getString("nombre_marca"));
        orden.setNombreModelo(rs.getString("nombre_modelo"));
        orden.setNombreCliente(rs.getString("nombre_cliente"));
        orden.setNombreEmpleado(rs.getString("nombre_empleado"));
        orden.setNombreServicio(rs.getString("nombre_servicio"));
        return orden;
    }

    // ---------------------------------------------------------------------
    // Utilidades
    // ---------------------------------------------------------------------

    private void normalizarDominios(OrdenTrabajo orden) {
        orden.setEstado(normalizarEstado(orden.getEstado()));
        orden.setPrioridad(normalizarPrioridad(orden.getPrioridad()));
    }

    private String normalizarEstado(String estado) {
        if (estado == null || estado.isBlank()) {
            return EstadoOrden.PENDIENTE;
        }
        return estado.trim().toLowerCase();
    }

    private String normalizarPrioridad(String prioridad) {
        if (prioridad == null || prioridad.isBlank()) {
            return null;
        }
        return prioridad.trim().toLowerCase();
    }

    private long obtenerIdGenerado(PreparedStatement ps, String entidad) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new SQLException("No se pudo obtener el ID generado de " + entidad + ".");
            }
            return keys.getLong(1);
        }
    }

    private RuntimeException traducirErrorServicio(SQLException e, String accion) {
        if ("23503".equals(e.getSQLState())) {
            return new IllegalArgumentException(
                    "La empresa asociada al servicio no existe.", e);
        }
        if ("22001".equals(e.getSQLState())) {
            return new IllegalArgumentException(
                    "Uno de los textos del servicio supera el largo permitido por la base de datos.", e);
        }
        return new RuntimeException("Error al " + accion + " el servicio", e);
    }

    private RuntimeException traducirErrorOrden(SQLException e, String accion) {
        if ("23503".equals(e.getSQLState())) {
            return new IllegalArgumentException(
                    "El vehículo, empleado, servicio o cita indicado no existe o no " +
                    "pertenece a la empresa.", e);
        }
        if ("23505".equals(e.getSQLState())) {
            return new IllegalArgumentException(
                    "La orden de trabajo entra en conflicto con otro registro.", e);
        }
        if ("23514".equals(e.getSQLState())) {
            return new IllegalArgumentException(
                    "Los datos de la orden no cumplen una restricción de la base de datos.", e);
        }
        return new RuntimeException("Error al " + accion + " la orden de trabajo", e);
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
