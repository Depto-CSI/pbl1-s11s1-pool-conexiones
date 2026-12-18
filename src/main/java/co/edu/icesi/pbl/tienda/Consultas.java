package co.edu.icesi.pbl.tienda;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.sql.DataSource;

/** Dos consultas de la tienda que usa la carga. Una de ellas tiene una fuga. */
public class Consultas {

    private final DataSource dataSource;

    public Consultas(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** Nombre del cliente con ese documento. */
    public String nombreDe(String documento) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT nombre FROM cliente WHERE documento = ?")) {
            ps.setString(1, documento);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("No se pudo consultar al cliente " + documento, e);
        }
    }

    /** Unidades en stock del producto. Falla si el producto no existe. */
    public int stockDe(long productoId) {
        try {
            Connection con = dataSource.getConnection();
            PreparedStatement ps = con.prepareStatement("SELECT stock FROM producto WHERE id = ?");
            ps.setLong(1, productoId);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                throw new DataAccessException("No existe el producto " + productoId);
            }
            int stock = rs.getInt(1);
            con.close();
            return stock;
        } catch (SQLException e) {
            throw new DataAccessException("No se pudo consultar el producto " + productoId, e);
        }
    }
}
