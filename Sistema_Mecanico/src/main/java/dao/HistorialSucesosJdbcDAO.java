package dao;

import config.ConexionBD;
import model.mainmodels.EventoHistorial;
import model.mainmodels.NivelEvento;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * DAO de la vista de Historial de Sucesos y Auditoría.
 *
 * <p>La tabla {@code evento_historial} es de solo lectura: los sucesos los
 * insertan los DAOs de cada módulo dentro de sus transacciones, no esta vista.
 * Por eso este DAO solo expone consultas y filtros.</p>
 *
 * <p>La tabla no tiene columna de nivel ni de IP, User-Agent o metadatos. El
 * nivel se deduce del nombre de la acción ({@link NivelEvento}) y se filtra en
 * memoria; los otros tres campos quedan en {@code null} hasta que se agreguen
 * al esquema.</p>
 */
public class HistorialSucesosJdbcDAO {

    private static final String SQL_SELECT_EVENTO =
            "SELECT e.id_evento_historial, e.id_empresa, e.id_usuario, e.id_accion, " +
            "e.entidad, e.id_entidad, e.detalle, e.fecha_hora, " +
            "u.nombre_usuario, a.nombre_accion " +
            "FROM evento_historial e " +
            "INNER JOIN usuario u ON u.id_usuario = e.id_usuario " +
            "LEFT JOIN accion a ON a.id_accion = e.id_accion";

    private static final String SQL_BUSCAR_EVENTO =
            SQL_SELECT_EVENTO +
            " WHERE e.id_evento_historial = ? AND e.id_empresa = ?";

    // ---------------------------------------------------------------------
    // Consultas
    // ---------------------------------------------------------------------

    public List<EventoHistorial> listarEventos(long idEmpresa) {
        return buscarEventos(idEmpresa, null, null, null, null, null);
    }

    public List<EventoHistorial> listarEventosPorRango(long idEmpresa,
                                                        OffsetDateTime desde,
                                                        OffsetDateTime hasta) {
        if (desde == null || hasta == null) {
            throw new IllegalArgumentException(
                    "Las fechas de inicio y fin del rango son obligatorias.");
        }
        return buscarEventos(idEmpresa, null, desde, hasta, null, null);
    }

    /**
     * Consulta los sucesos de una empresa aplicando los filtros de la vista.
     *
     * @param texto     búsqueda libre sobre detalle, entidad, usuario o acción;
     *                  {@code null}/vacío no filtra
     * @param desde     inicio del rango; {@code null} no filtra por inicio
     * @param hasta     fin del rango; {@code null} no filtra por fin
     * @param nivel     INFO, ADVERTENCIA, ERROR, EXITO o TODOS; {@code null} no filtra
     * @param entidades entidades a incluir (CLIENTE, VEHICULO, PAGO, etc.);
     *                  {@code null}/vacío no filtra
     */
    public List<EventoHistorial> buscarEventos(long idEmpresa,
                                               String texto,
                                               OffsetDateTime desde,
                                               OffsetDateTime hasta,
                                               String nivel,
                                               List<String> entidades) {
        validarIdEmpresa(idEmpresa);
        if (!NivelEvento.esValido(nivel)) {
            throw new IllegalArgumentException("El nivel del historial no es válido: " + nivel);
        }
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw new IllegalArgumentException(
                    "La fecha de fin del rango no puede ser anterior a la de inicio.");
        }

        String nivelFiltro = NivelEvento.normalizar(nivel);
        String textoFiltro = (texto == null || texto.isBlank())
                ? null
                : "%" + texto.trim() + "%";
        List<String> entidadesFiltro = limpiarEntidades(entidades);

        StringBuilder sql = new StringBuilder(SQL_SELECT_EVENTO)
                .append(" WHERE e.id_empresa = ?");
        List<Object> parametros = new ArrayList<>();
        parametros.add(idEmpresa);

        if (textoFiltro != null) {
            sql.append(" AND (e.detalle ILIKE ? OR e.entidad ILIKE ? ")
               .append("OR u.nombre_usuario ILIKE ? ")
               .append("OR COALESCE(a.nombre_accion, '') ILIKE ?)");
            parametros.add(textoFiltro);
            parametros.add(textoFiltro);
            parametros.add(textoFiltro);
            parametros.add(textoFiltro);
        }

        if (desde != null) {
            sql.append(" AND e.fecha_hora >= ?");
            parametros.add(desde);
        }
        if (hasta != null) {
            sql.append(" AND e.fecha_hora <= ?");
            parametros.add(hasta);
        }

        if (!entidadesFiltro.isEmpty()) {
            sql.append(" AND e.entidad IN (");
            for (int i = 0; i < entidadesFiltro.size(); i++) {
                if (i > 0) {
                    sql.append(", ");
                }
                sql.append("?");
                parametros.add(entidadesFiltro.get(i));
            }
            sql.append(")");
        }

        sql.append(" ORDER BY e.fecha_hora DESC, e.id_evento_historial DESC");

        List<EventoHistorial> eventos = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(sql.toString())) {

            for (int i = 0; i < parametros.size(); i++) {
                ps.setObject(i + 1, parametros.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    EventoHistorial evento = mapearEvento(rs);
                    if (nivelFiltro == null || nivelFiltro.equals(evento.getNivel())) {
                        eventos.add(evento);
                    }
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar el historial de sucesos", e);
        }

        return eventos;
    }

    public EventoHistorial buscarEventoPorId(long idEvento, long idEmpresa) {
        if (idEvento <= 0) {
            throw new IllegalArgumentException(
                    "El id_evento_historial debe ser mayor que cero.");
        }
        validarIdEmpresa(idEmpresa);

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_EVENTO)) {

            ps.setLong(1, idEvento);
            ps.setLong(2, idEmpresa);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapearEvento(rs) : null;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar el suceso", e);
        }
    }

    // ---------------------------------------------------------------------
    // Mapeo y utilidades
    // ---------------------------------------------------------------------

    private EventoHistorial mapearEvento(ResultSet rs) throws SQLException {
        EventoHistorial evento = new EventoHistorial();
        evento.setIdEventoHistorial(rs.getLong("id_evento_historial"));
        evento.setIdEmpresa(rs.getLong("id_empresa"));
        evento.setIdUsuario(rs.getLong("id_usuario"));
        evento.setIdAccion(rs.getLong("id_accion"));
        evento.setEntidad(rs.getString("entidad"));
        evento.setIdEntidad(rs.getLong("id_entidad"));
        evento.setDetalle(rs.getString("detalle"));
        evento.setFechaHora(rs.getObject("fecha_hora", OffsetDateTime.class));

        evento.setNombreUsuario(rs.getString("nombre_usuario"));
        evento.setNombreAccion(rs.getString("nombre_accion"));
        evento.setNivel(calcularNivel(evento.getNombreAccion()));
        return evento;
    }

    /**
     * Deduce el nivel mientras la tabla no tenga una columna propia. Cuando se
     * agregue {@code nivel}, este método se reemplaza por el valor de la BD.
     */
    private String calcularNivel(String nombreAccion) {
        if (nombreAccion == null || nombreAccion.isBlank()) {
            return NivelEvento.INFO;
        }

        String accion = nombreAccion.toLowerCase(Locale.ROOT);
        if (accion.contains("error") || accion.contains("fallo")) {
            return NivelEvento.ERROR;
        }
        if (accion.contains("fallido") || accion.contains("eliminar")
                || accion.contains("anular") || accion.contains("cancelar")) {
            return NivelEvento.ADVERTENCIA;
        }
        if (accion.contains("crear") || accion.contains("registrar")
                || accion.contains("pago") || accion.contains("login")) {
            return NivelEvento.EXITO;
        }
        return NivelEvento.INFO;
    }

    private List<String> limpiarEntidades(List<String> entidades) {
        List<String> limpias = new ArrayList<>();
        if (entidades == null) {
            return limpias;
        }

        for (String entidad : entidades) {
            if (entidad != null && !entidad.isBlank()) {
                limpias.add(entidad.trim());
            }
        }
        return limpias;
    }

    private void validarIdEmpresa(long idEmpresa) {
        if (idEmpresa <= 0) {
            throw new IllegalArgumentException("El id_empresa debe ser mayor que cero.");
        }
    }
}
