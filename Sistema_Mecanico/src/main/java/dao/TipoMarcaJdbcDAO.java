package dao;

import config.ConexionBD;
import model.mainmodels.TipoMarca;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO de solo lectura del catálogo tipo_marca.
 */
public class TipoMarcaJdbcDAO {

    private static final String SQL_LISTAR =
            "SELECT id_tipo_marca, codigo, nombre_tipo, descripcion " +
            "FROM tipo_marca ORDER BY id_tipo_marca";

    private static final String SQL_BUSCAR_POR_CODIGO =
            "SELECT id_tipo_marca, codigo, nombre_tipo, descripcion " +
            "FROM tipo_marca WHERE codigo = ?";

    public List<TipoMarca> listarTodos() {
        List<TipoMarca> tipos = new ArrayList<>();

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                tipos.add(mapear(rs));
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar el catálogo de tipos de marca", e);
        }

        return tipos;
    }

    public TipoMarca buscarPorCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código del tipo de marca es obligatorio.");
        }

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(SQL_BUSCAR_POR_CODIGO)) {

            ps.setString(1, codigo.trim());

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }

        } catch (SQLException e) {
            throw new RuntimeException("Error al consultar el tipo de marca", e);
        }
    }

    private TipoMarca mapear(ResultSet rs) throws SQLException {
        TipoMarca tipo = new TipoMarca();
        tipo.setIdTipoMarca(rs.getLong("id_tipo_marca"));
        tipo.setCodigo(rs.getString("codigo"));
        tipo.setNombreTipo(rs.getString("nombre_tipo"));
        tipo.setDescripcion(rs.getString("descripcion"));
        return tipo;
    }
}
