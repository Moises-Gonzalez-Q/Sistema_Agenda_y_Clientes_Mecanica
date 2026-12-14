package dao;

import config.ConexionBD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * DAO del catálogo {@code estado_empresa}.
 *
 * <p>Evita hardcodear los IDs 1/2/3 en el código: los estados se resuelven
 * contra la base por su nombre. El catálogo es global.</p>
 */
public class EstadoEmpresaJdbcDAO {

    private static final String SQL_BUSCAR_ID_POR_NOMBRE =
            "SELECT id_estado FROM estado_empresa " +
            "WHERE lower(trim(nombre_estado)) = lower(trim(?)) " +
            "ORDER BY id_estado LIMIT 1";

    /**
     * Devuelve el id del estado de empresa indicado.
     *
     * @param nombre estado de negocio (nuevo, activo, impago)
     * @throws IllegalArgumentException si el catálogo no tiene ese estado
     */
    public long buscarIdPorNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del estado de empresa es obligatorio.");
        }

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_ID_POR_NOMBRE)) {

            ps.setString(1, nombre);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException(
                            "El catálogo estado_empresa no tiene configurado el estado: " + nombre);
                }
                return rs.getLong("id_estado");
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar el catálogo estado_empresa", e);
        }
    }
}
