package co.edu.icesi.pbl.tienda;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.postgresql.ds.PGSimpleDataSource;

/** Mira desde PostgreSQL cuántas conexiones tiene abiertas la tienda (pg_stat_activity). */
public final class MonitorPostgres implements AutoCloseable {

    private final Connection conexion;

    public MonitorPostgres(String base) throws SQLException {
        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setURL(Conexiones.url(base));
        dataSource.setUser("pbl");
        dataSource.setPassword("pbl");
        dataSource.setApplicationName("monitor");
        conexion = dataSource.getConnection();
    }

    /** Conexiones abiertas con el nombre de la tienda, sin contar la del monitor. */
    public synchronized int conexionesDeLaTienda() throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(
                "SELECT count(*) FROM pg_stat_activity WHERE application_name = ? AND datname = current_database()")) {
            ps.setString(1, Conexiones.APLICACION);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Cierra a la fuerza una conexión, como si se cayera la red o se reiniciara el servidor. */
    public synchronized void terminar(int pid) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement("SELECT pg_terminate_backend(?)")) {
            ps.setInt(1, pid);
            ps.execute();
        }
    }

    @Override
    public synchronized void close() throws SQLException {
        conexion.close();
    }
}
