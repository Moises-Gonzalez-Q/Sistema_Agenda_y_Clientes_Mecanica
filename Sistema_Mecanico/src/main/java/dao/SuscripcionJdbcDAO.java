package dao;

import config.ConexionBD;
import model.login.SesionUsuario;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public class SuscripcionJdbcDAO {

    // Marca la empresa como activa y registra el último pago.
    public boolean registrarPagoSuscripcion(long idEmpresa, LocalDate fechaPago, OffsetDateTime horaPago) {
        String sql = "UPDATE empresa " +
                "SET estado_empresa = ?, " +
                "    fecha_ultimo_pago = ?, " +
                "    hora_ultimo_pago = ? " +
                "WHERE id_empresa = ?";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setLong(1, SesionUsuario.ESTADO_ACTIVO);
            ps.setDate(2, Date.valueOf(fechaPago));
            ps.setObject(3, horaPago);
            ps.setLong(4, idEmpresa);

            int filasAfectadas = ps.executeUpdate();
            return filasAfectadas > 0;

        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar el pago de la suscripción", e);
        }
    }
}
