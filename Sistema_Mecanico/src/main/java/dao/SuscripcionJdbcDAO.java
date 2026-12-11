package dao;

import config.ConexionBD;
import model.login.SesionUsuario;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;

public class SuscripcionJdbcDAO {

    /**
     * Actualiza el estado de la empresa a ACTIVO y registra la fecha de pago y vencimiento.
     * Retorna true si se actualizó correctamente.
     */
    public boolean registrarPagoSuscripcion(long idEmpresa, LocalDate fechaPago, LocalDate fechaVencimiento) {
        String sql = "UPDATE empresa " +
                "SET estado_empresa = ?, " +
                "    fecha_ultimo_pago = ?, " +
                "    fecha_vencimiento = ? " +
                "WHERE id_empresa = ?";

        try (Connection conexion = ConexionBD.obtenerConexion();
             PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setLong(1, SesionUsuario.ESTADO_ACTIVO);
            ps.setDate(2, Date.valueOf(fechaPago));
            ps.setDate(3, Date.valueOf(fechaVencimiento));
            ps.setLong(4, idEmpresa);

            int filasAfectadas = ps.executeUpdate();
            return filasAfectadas > 0;

        } catch (SQLException e) {
            throw new RuntimeException("Error al registrar el pago de la suscripción", e);
        }
    }
}