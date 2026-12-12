package dao;

import config.ConexionBD;
import model.mainmodels.Modelo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de solo lectura del catálogo de modelos.
 */
public class ModeloJdbcDAO {

    private static final String SQL_LISTAR_POR_MARCA =
            "SELECT id_modelo, nombre_modelo, descripcion, id_marca, es_automovil " +
            "FROM modelo WHERE id_marca = ? AND es_automovil = ? ORDER BY nombre_modelo";

    public List<Modelo> listarPorMarca(long idMarca, boolean esAutomovil) {
        if (idMarca <= 0) {
            throw new IllegalArgumentException("El id_marca debe ser mayor que cero.");
        }

        List<Modelo> modelos = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_POR_MARCA)) {

            ps.setLong(1, idMarca);
            ps.setBoolean(2, esAutomovil);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    modelos.add(mapear(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar los modelos", e);
        }

        return modelos;
    }

    private Modelo mapear(ResultSet rs) throws SQLException {
        Modelo modelo = new Modelo();
        modelo.setIdModelo(rs.getLong("id_modelo"));
        modelo.setNombreModelo(rs.getString("nombre_modelo"));
        modelo.setDescripcion(rs.getString("descripcion"));
        modelo.setIdMarca(rs.getLong("id_marca"));
        modelo.setEsAutomovil(rs.getBoolean("es_automovil"));
        return modelo;
    }
}
