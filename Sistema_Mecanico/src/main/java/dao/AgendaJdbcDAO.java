package dao;

import config.ConexionBD;
import model.mainmodels.Agenda;
import model.mainmodels.EstadoAgenda;
import model.mainmodels.Motivo;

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
 * DAO de la agenda de citas (tabla {@code agenda}).
 *
 * La tabla no guarda {@code id_empresa}: el aislamiento se resuelve con el
 * JOIN {@code agenda -> vehiculo -> cliente}. La cita puede enlazarse de forma
 * opcional con una orden de trabajo; cuando se enlaza, el DAO mantiene también
 * la referencia inversa {@code orden_trabajo.id_agenda} para conservar la
 * relación 1:1 que definen los índices únicos del esquema.
 *
 * Los catálogos {@code estado} y {@code motivo} son globales y se consultan
 * desde este mismo DAO para poblar los combos de la vista.
 */
public class AgendaJdbcDAO {

    private final AuditoriaJdbcDAO auditoria = new AuditoriaJdbcDAO();

    private static final String SQL_SELECT_CITA =
            "SELECT a.id_agenda, a.fecha_agenda, a.hora_agenda, a.id_vehiculo, " +
            "a.id_estado, a.id_motivo, a.id_orden_trabajo, a.hora_fin, " +
            "v.patente, ma.nombre_marca, mo.nombre_modelo, " +
            "c.id_cliente, c.rut, c.nombre AS nombre_cliente, " +
            "c.numero_telefono, c.correo, " +
            "s.nombre AS nombre_servicio, s.duracion_estimada_min, " +
            "e.nombre_estado, e.descripcion AS estado_descripcion, " +
            "m.nombre_motivo, m.descripcion AS motivo_descripcion " +
            "FROM agenda a " +
            "INNER JOIN vehiculo v ON v.id_vehiculo = a.id_vehiculo " +
            "INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "INNER JOIN estado e ON e.id_estado = a.id_estado " +
            "INNER JOIN motivo m ON m.id_motivo = a.id_motivo " +
            "LEFT JOIN marca ma ON ma.id_marca = v.id_marca " +
            "LEFT JOIN modelo mo ON mo.id_modelo = v.id_modelo " +
            "LEFT JOIN orden_trabajo ot ON ot.id_orden_trabajo = a.id_orden_trabajo " +
            "LEFT JOIN servicio s ON s.id_servicio = ot.id_servicio";

    private static final String SQL_LISTAR_CITAS =
            SQL_SELECT_CITA +
            " WHERE c.id_empresa = ? " +
            "ORDER BY a.fecha_agenda, a.hora_agenda, a.id_agenda";

    private static final String SQL_LISTAR_CITAS_RANGO =
            SQL_SELECT_CITA +
            " WHERE c.id_empresa = ? AND a.fecha_agenda BETWEEN ? AND ? " +
            "ORDER BY a.fecha_agenda, a.hora_agenda, a.id_agenda";

    private static final String SQL_BUSCAR_CITA =
            SQL_SELECT_CITA + " WHERE a.id_agenda = ? AND c.id_empresa = ?";

    private static final String SQL_INSERTAR_CITA =
            "INSERT INTO agenda(fecha_agenda, hora_agenda, id_vehiculo, id_estado, " +
            "id_motivo, id_orden_trabajo, hora_fin) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR_CITA =
            "UPDATE agenda SET fecha_agenda = ?, hora_agenda = ?, id_vehiculo = ?, " +
            "id_estado = ?, id_motivo = ?, id_orden_trabajo = ?, hora_fin = ? " +
            "WHERE id_agenda = ? AND EXISTS ( " +
            "  SELECT 1 FROM vehiculo v " +
            "  INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "  WHERE v.id_vehiculo = agenda.id_vehiculo AND c.id_empresa = ?" +
            ")";

    private static final String SQL_ACTUALIZAR_ESTADO_CITA =
            "UPDATE agenda SET id_estado = ? " +
            "WHERE id_agenda = ? AND EXISTS ( " +
            "  SELECT 1 FROM vehiculo v " +
            "  INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "  WHERE v.id_vehiculo = agenda.id_vehiculo AND c.id_empresa = ?" +
            ")";

    private static final String SQL_ELIMINAR_CITA =
            "DELETE FROM agenda " +
            "WHERE id_agenda = ? AND EXISTS ( " +
            "  SELECT 1 FROM vehiculo v " +
            "  INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "  WHERE v.id_vehiculo = agenda.id_vehiculo AND c.id_empresa = ?" +
            ")";

    private static final String SQL_EXISTE_VEHICULO_EMPRESA =
            "SELECT 1 FROM vehiculo v " +
            "INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "WHERE v.id_vehiculo = ? AND c.id_empresa = ?";

    private static final String SQL_EXISTE_ESTADO =
            "SELECT 1 FROM estado WHERE id_estado = ?";

    private static final String SQL_EXISTE_MOTIVO =
            "SELECT 1 FROM motivo WHERE id_motivo = ?";

    private static final String SQL_BUSCAR_ORDEN_CITA =
            "SELECT ot.id_vehiculo, ot.id_agenda " +
            "FROM orden_trabajo ot " +
            "INNER JOIN vehiculo v ON v.id_vehiculo = ot.id_vehiculo " +
            "INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "WHERE ot.id_orden_trabajo = ? AND c.id_empresa = ?";

    private static final String SQL_EXISTE_AGENDA_PARA_ORDEN =
            "SELECT 1 FROM agenda WHERE id_orden_trabajo = ? AND id_agenda <> ? LIMIT 1";

    private static final String SQL_BUSCAR_ORDEN_DE_CITA =
            "SELECT a.id_orden_trabajo " +
            "FROM agenda a " +
            "INNER JOIN vehiculo v ON v.id_vehiculo = a.id_vehiculo " +
            "INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "WHERE a.id_agenda = ? AND c.id_empresa = ?";

    private static final String SQL_VINCULAR_ORDEN =
            "UPDATE orden_trabajo SET id_agenda = ? " +
            "WHERE id_orden_trabajo = ? AND (id_agenda IS NULL OR id_agenda = ?)";

    private static final String SQL_DESVINCULAR_ORDEN =
            "UPDATE orden_trabajo SET id_agenda = NULL " +
            "WHERE id_agenda = ? AND EXISTS ( " +
            "  SELECT 1 FROM vehiculo v " +
            "  INNER JOIN cliente c ON c.id_cliente = v.id_cliente " +
            "  WHERE v.id_vehiculo = orden_trabajo.id_vehiculo AND c.id_empresa = ?" +
            ")";

    private static final String SQL_LISTAR_ESTADOS =
            "SELECT id_estado, nombre_estado, descripcion FROM estado ORDER BY id_estado";

    private static final String SQL_LISTAR_MOTIVOS =
            "SELECT id_motivo, nombre_motivo, descripcion FROM motivo ORDER BY id_motivo";

    // ---------------------------------------------------------------------
    // CRUD de citas
    // ---------------------------------------------------------------------

    /**
     * Crea una cita con todos los datos persistibles de la tabla {@code agenda},
     * salvo la PK. Si la cita trae {@code idOrdenTrabajo}, valida que la orden
     * sea de la misma empresa y del mismo vehículo, y mantiene la relación 1:1.
     */
    public long registrarCita(Agenda cita, long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        if (cita == null) {
            throw new IllegalArgumentException("La cita no puede ser nula.");
        }
        cita.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                validarVehiculoDeEmpresa(conexion, cita.getIdVehiculo(), idEmpresa);
                validarEstado(conexion, cita.getEstado().getIdEstado());
                validarMotivo(conexion, cita.getMotivo().getIdMotivo());

                if (cita.getIdOrdenTrabajo() != null) {
                    validarOrdenParaCita(conexion, cita.getIdOrdenTrabajo(),
                            cita.getIdVehiculo(), idEmpresa, 0);
                    validarOrdenSinOtraCita(conexion, cita.getIdOrdenTrabajo(), 0);
                }

                long idCita = insertarCita(conexion, cita);

                if (cita.getIdOrdenTrabajo() != null) {
                    vincularOrdenACita(conexion, cita.getIdOrdenTrabajo(), idCita);
                }

                auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CREAR,
                        AuditoriaJdbcDAO.ENTIDAD_AGENDA, idCita,
                        "Cita creada para el " + cita.getFechaAgenda());

                conexion.commit();
                return idCita;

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
            throw new RuntimeException("Error al registrar la cita", e);
        }
    }

    public List<Agenda> listarCitas(long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        return consultarCitas(SQL_LISTAR_CITAS, idEmpresa, null, null);
    }

    public List<Agenda> listarCitasPorRango(long idEmpresa, LocalDate desde, LocalDate hasta) {
        validarIdEmpresa(idEmpresa);
        if (desde == null || hasta == null) {
            throw new IllegalArgumentException(
                    "Las fechas de inicio y fin del rango son obligatorias.");
        }
        if (hasta.isBefore(desde)) {
            throw new IllegalArgumentException(
                    "La fecha de fin del rango no puede ser anterior a la de inicio.");
        }
        return consultarCitas(SQL_LISTAR_CITAS_RANGO, idEmpresa, desde, hasta);
    }

    public Agenda buscarCitaPorId(long idCita, long idEmpresa) {
        if (idCita <= 0) {
            throw new IllegalArgumentException("El id_agenda debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_CITA)) {

            ps.setLong(1, idCita);
            ps.setLong(2, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapearCita(rs) : null;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar la cita", e);
        }
    }

    public boolean actualizarCita(Agenda cita, long idEmpresa) {
        validarIdEmpresa(idEmpresa);
        if (cita == null) {
            throw new IllegalArgumentException("La cita no puede ser nula.");
        }
        if (cita.getIdAgenda() <= 0) {
            throw new IllegalArgumentException("El id_agenda debe ser mayor que cero.");
        }
        cita.validar();

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                Long idOrdenAnterior =
                        buscarIdOrdenDeCita(conexion, cita.getIdAgenda(), idEmpresa);

                validarVehiculoDeEmpresa(conexion, cita.getIdVehiculo(), idEmpresa);
                validarEstado(conexion, cita.getEstado().getIdEstado());
                validarMotivo(conexion, cita.getMotivo().getIdMotivo());

                if (cita.getIdOrdenTrabajo() != null) {
                    validarOrdenParaCita(conexion, cita.getIdOrdenTrabajo(),
                            cita.getIdVehiculo(), idEmpresa, cita.getIdAgenda());
                    validarOrdenSinOtraCita(conexion, cita.getIdOrdenTrabajo(),
                            cita.getIdAgenda());
                }

                if (idOrdenAnterior != null
                        && !idOrdenAnterior.equals(cita.getIdOrdenTrabajo())) {
                    desvincularOrdenDeCita(conexion, cita.getIdAgenda(), idEmpresa);
                }

                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ACTUALIZAR_CITA)) {
                    setDatosCita(ps, cita);
                    ps.setLong(8, cita.getIdAgenda());
                    ps.setLong(9, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0 && cita.getIdOrdenTrabajo() != null) {
                    vincularOrdenACita(conexion, cita.getIdOrdenTrabajo(),
                            cita.getIdAgenda());
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ACTUALIZAR,
                            AuditoriaJdbcDAO.ENTIDAD_AGENDA, cita.getIdAgenda(),
                            "Cita actualizada para el " + cita.getFechaAgenda());
                }

                conexion.commit();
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
            throw new RuntimeException("Error al actualizar la cita", e);
        }
    }

    /** Cambia solo el estado de la cita (confirmar, cancelar, etc.). */
    public boolean cambiarEstadoCita(long idCita, long idEstado, long idEmpresa) {
        if (idCita <= 0) {
            throw new IllegalArgumentException("El id_agenda debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                validarEstado(conexion, idEstado);

                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ACTUALIZAR_ESTADO_CITA)) {
                    ps.setLong(1, idEstado);
                    ps.setLong(2, idCita);
                    ps.setLong(3, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_CAMBIAR_ESTADO,
                            AuditoriaJdbcDAO.ENTIDAD_AGENDA, idCita,
                            "Estado de la cita actualizado");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw traducirError(e, "cambiar el estado de");
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al cambiar el estado de la cita", e);
        }
    }

    /**
     * Baja física de la cita. Antes de borrar se desvincula la orden de trabajo
     * que la apunte en {@code orden_trabajo.id_agenda}, para no dejar una
     * referencia rota ni chocar con la FK inversa.
     */
    public boolean eliminarCita(long idCita, long idEmpresa) {
        if (idCita <= 0) {
            throw new IllegalArgumentException("El id_agenda debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion()) {
            boolean autoCommitOriginal = conexion.getAutoCommit();
            conexion.setAutoCommit(false);

            try {
                buscarIdOrdenDeCita(conexion, idCita, idEmpresa);
                desvincularOrdenDeCita(conexion, idCita, idEmpresa);

                int filas;
                try (PreparedStatement ps =
                             conexion.prepareStatement(SQL_ELIMINAR_CITA)) {
                    ps.setLong(1, idCita);
                    ps.setLong(2, idEmpresa);
                    filas = ps.executeUpdate();
                }

                if (filas > 0) {
                    auditoria.registrar(conexion, AuditoriaJdbcDAO.ACCION_ELIMINAR,
                            AuditoriaJdbcDAO.ENTIDAD_AGENDA, idCita,
                            "Cita eliminada");
                }

                conexion.commit();
                return filas > 0;

            } catch (SQLException e) {
                rollback(conexion, e);
                throw traducirError(e, "eliminar");
            } catch (RuntimeException e) {
                rollback(conexion, e);
                throw e;
            } finally {
                restaurarAutoCommit(conexion, autoCommitOriginal);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al eliminar la cita", e);
        }
    }

    // ---------------------------------------------------------------------
    // Catálogos de la vista
    // ---------------------------------------------------------------------

    public List<EstadoAgenda> listarEstadosCita() {
        List<EstadoAgenda> estados = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_ESTADOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                estados.add(new EstadoAgenda(
                        rs.getLong("id_estado"),
                        rs.getString("nombre_estado"),
                        rs.getString("descripcion")));
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar los estados de la cita", e);
        }

        return estados;
    }

    public List<Motivo> listarMotivosCita() {
        List<Motivo> motivos = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_MOTIVOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                motivos.add(new Motivo(
                        rs.getLong("id_motivo"),
                        rs.getString("nombre_motivo"),
                        rs.getString("descripcion")));
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al listar los motivos de la cita", e);
        }

        return motivos;
    }

    // ---------------------------------------------------------------------
    // Inserción y helpers de escritura
    // ---------------------------------------------------------------------

    private long insertarCita(Connection conexion, Agenda cita) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(
                SQL_INSERTAR_CITA, Statement.RETURN_GENERATED_KEYS)) {

            setDatosCita(ps, cita);
            ps.executeUpdate();

            long idCita = obtenerIdGenerado(ps, "cita");
            cita.setIdAgenda(idCita);
            return idCita;
        }
    }

    private void setDatosCita(PreparedStatement ps, Agenda cita) throws SQLException {
        ps.setDate(1, Date.valueOf(cita.getFechaAgenda()));
        ps.setObject(2, cita.getHoraAgenda());
        ps.setLong(3, cita.getIdVehiculo());
        ps.setLong(4, cita.getEstado().getIdEstado());
        ps.setLong(5, cita.getMotivo().getIdMotivo());

        if (cita.getIdOrdenTrabajo() != null) {
            ps.setLong(6, cita.getIdOrdenTrabajo());
        } else {
            ps.setNull(6, Types.BIGINT);
        }

        if (cita.getHoraFin() != null) {
            ps.setObject(7, cita.getHoraFin());
        } else {
            ps.setNull(7, Types.TIMESTAMP_WITH_TIMEZONE);
        }
    }

    private void vincularOrdenACita(Connection conexion, long idOrden, long idCita)
            throws SQLException {

        try (PreparedStatement ps = conexion.prepareStatement(SQL_VINCULAR_ORDEN)) {
            ps.setLong(1, idCita);
            ps.setLong(2, idOrden);
            ps.setLong(3, idCita);
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException(
                        "La orden de trabajo ya está asociada a otra cita.");
            }
        }
    }

    private void desvincularOrdenDeCita(Connection conexion, long idCita, long idEmpresa)
            throws SQLException {

        try (PreparedStatement ps = conexion.prepareStatement(SQL_DESVINCULAR_ORDEN)) {
            ps.setLong(1, idCita);
            ps.setLong(2, idEmpresa);
            ps.executeUpdate();
        }
    }

    // ---------------------------------------------------------------------
    // Validaciones contra la BD
    // ---------------------------------------------------------------------

    private void validarVehiculoDeEmpresa(Connection conexion, long idVehiculo,
                                          long idEmpresa) throws SQLException {
        if (!existe(conexion, SQL_EXISTE_VEHICULO_EMPRESA, idVehiculo, idEmpresa)) {
            throw new IllegalArgumentException(
                    "El vehículo seleccionado no existe o no pertenece a la empresa.");
        }
    }

    private void validarEstado(Connection conexion, long idEstado) throws SQLException {
        if (!existe(conexion, SQL_EXISTE_ESTADO, idEstado)) {
            throw new IllegalArgumentException("El estado de la cita no existe.");
        }
    }

    private void validarMotivo(Connection conexion, long idMotivo) throws SQLException {
        if (!existe(conexion, SQL_EXISTE_MOTIVO, idMotivo)) {
            throw new IllegalArgumentException("El motivo de la cita no existe.");
        }
    }

    private void validarOrdenParaCita(Connection conexion, long idOrden, long idVehiculo,
                                      long idEmpresa, long idCitaActual)
            throws SQLException {

        try (PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_ORDEN_CITA)) {
            ps.setLong(1, idOrden);
            ps.setLong(2, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException(
                            "La orden seleccionada no existe o no pertenece a la empresa.");
                }

                long idVehiculoOrden = rs.getLong("id_vehiculo");
                if (idVehiculoOrden != idVehiculo) {
                    throw new IllegalArgumentException(
                            "La orden de trabajo pertenece a otro vehículo.");
                }

                long idAgenda = rs.getLong("id_agenda");
                if (!rs.wasNull() && idAgenda != idCitaActual) {
                    throw new IllegalArgumentException(
                            "La orden de trabajo ya está asociada a otra cita.");
                }
            }
        }
    }

    private void validarOrdenSinOtraCita(Connection conexion, long idOrden, long idCitaActual)
            throws SQLException {

        try (PreparedStatement ps =
                     conexion.prepareStatement(SQL_EXISTE_AGENDA_PARA_ORDEN)) {
            ps.setLong(1, idOrden);
            ps.setLong(2, idCitaActual);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalArgumentException(
                            "La orden de trabajo ya está asociada a otra cita.");
                }
            }
        }
    }

    private Long buscarIdOrdenDeCita(Connection conexion, long idCita, long idEmpresa)
            throws SQLException {

        try (PreparedStatement ps =
                     conexion.prepareStatement(SQL_BUSCAR_ORDEN_DE_CITA)) {
            ps.setLong(1, idCita);
            ps.setLong(2, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException(
                            "La cita no existe o no pertenece a la empresa.");
                }

                long idOrden = rs.getLong("id_orden_trabajo");
                return rs.wasNull() ? null : idOrden;
            }
        }
    }

    private boolean existe(Connection conexion, String sql, long... parametros)
            throws SQLException {

        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setLong(i + 1, parametros[i]);
            }

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // ---------------------------------------------------------------------
    // Consulta y mapeo
    // ---------------------------------------------------------------------

    private List<Agenda> consultarCitas(String sql, long idEmpresa,
                                        LocalDate desde, LocalDate hasta) {
        List<Agenda> citas = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setLong(1, idEmpresa);
            if (desde != null && hasta != null) {
                ps.setDate(2, Date.valueOf(desde));
                ps.setDate(3, Date.valueOf(hasta));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    citas.add(mapearCita(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar las citas", e);
        }

        return citas;
    }

    private Agenda mapearCita(ResultSet rs) throws SQLException {
        Agenda cita = new Agenda();
        cita.setIdAgenda(rs.getLong("id_agenda"));
        cita.setFechaAgenda(rs.getDate("fecha_agenda").toLocalDate());
        cita.setHoraAgenda(rs.getObject("hora_agenda", OffsetDateTime.class));
        cita.setIdVehiculo(rs.getLong("id_vehiculo"));

        cita.setEstado(new EstadoAgenda(
                rs.getLong("id_estado"),
                rs.getString("nombre_estado"),
                rs.getString("estado_descripcion")));

        cita.setMotivo(new Motivo(
                rs.getLong("id_motivo"),
                rs.getString("nombre_motivo"),
                rs.getString("motivo_descripcion")));

        long idOrden = rs.getLong("id_orden_trabajo");
        cita.setIdOrdenTrabajo(rs.wasNull() ? null : idOrden);
        cita.setHoraFin(rs.getObject("hora_fin", OffsetDateTime.class));

        cita.setPatenteVehiculo(rs.getString("patente"));
        cita.setNombreMarca(rs.getString("nombre_marca"));
        cita.setNombreModelo(rs.getString("nombre_modelo"));

        cita.setIdCliente(rs.getLong("id_cliente"));
        cita.setRutCliente(rs.getString("rut"));
        cita.setNombreCliente(rs.getString("nombre_cliente"));

        int telefono = rs.getInt("numero_telefono");
        cita.setTelefonoCliente(rs.wasNull() ? null : telefono);

        cita.setCorreoCliente(rs.getString("correo"));
        cita.setNombreServicio(rs.getString("nombre_servicio"));

        int duracion = rs.getInt("duracion_estimada_min");
        cita.setDuracionEstimadaMin(rs.wasNull() ? null : duracion);

        return cita;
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
                    "El vehículo, estado, motivo u orden asociado a la cita no existe.", e);
        }
        if ("23505".equals(e.getSQLState())) {
            return new IllegalArgumentException(
                    "La cita o la orden de trabajo ya están asociadas entre sí.", e);
        }
        if ("23514".equals(e.getSQLState())) {
            return new IllegalArgumentException(
                    "Los datos de la cita no cumplen una restricción de la base de datos.", e);
        }
        return new RuntimeException("Error al " + accion + " la cita", e);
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
