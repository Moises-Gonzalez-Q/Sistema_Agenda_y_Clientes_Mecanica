package dao;

import config.ConexionBD;
import model.mainmodels.Marca;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de solo lectura del catálogo de marcas.
 */
public class MarcaJdbcDAO {

    private static final String SQL_LISTAR_POR_TIPO =
            "SELECT id_marca, nombre_marca, descripcion, id_tipo_marca " +
            "FROM marca WHERE id_tipo_marca IN (?, ?) ORDER BY nombre_marca";

    public List<Marca> listarPorTipo(long idTipoMarca, long idTipoAmbos) {
        if (idTipoMarca <= 0 || idTipoAmbos <= 0) {
            throw new IllegalArgumentException(
                    "Los tipos de marca deben ser mayores que cero.");
        }

        List<Marca> marcas = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR_POR_TIPO)) {

            ps.setLong(1, idTipoMarca);
            ps.setLong(2, idTipoAmbos);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    marcas.add(mapear(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar las marcas", e);
        }

        return marcas;
    }

    private Marca mapear(ResultSet rs) throws SQLException {
        Marca marca = new Marca();
        marca.setIdMarca(rs.getLong("id_marca"));
        marca.setNombreMarca(rs.getString("nombre_marca"));
        marca.setDescripcion(rs.getString("descripcion"));
        marca.setIdTipoMarca(rs.getLong("id_tipo_marca"));
        return marca;
    }
}
