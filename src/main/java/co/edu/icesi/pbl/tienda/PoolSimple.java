package co.edu.icesi.pbl.tienda;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import javax.sql.DataSource;

/** Un pool de conexiones simple. Lo escribes tú, paso a paso, en el taller. */
public class PoolSimple extends DataSourceBase implements AutoCloseable {

    public PoolSimple(DataSource origen, int tamano, Duration espera) throws SQLException {
        // Paso 2: abre `tamano` conexiones físicas con origen y guárdalas como libres.
    }

    @Override
    public Connection getConnection() throws SQLException {
        throw new UnsupportedOperationException("Paso 3: presta una conexión libre");
    }

    /** Conexiones prestadas que no han vuelto. */
    public int enUso() {
        throw new UnsupportedOperationException("Paso 6: estadísticas del pool");
    }

    /** Conexiones abiertas y disponibles. */
    public int libres() {
        throw new UnsupportedOperationException("Paso 6: estadísticas del pool");
    }

    /** Hilos que están esperando una conexión. */
    public int esperando() {
        throw new UnsupportedOperationException("Paso 6: estadísticas del pool");
    }

    /** Préstamos que llevan más de ese tiempo sin volver, con el hilo y el lugar donde se pidieron. */
    public List<String> prestamosDeMasDe(Duration tiempo) {
        throw new UnsupportedOperationException("Paso 6: detección de fugas");
    }

    @Override
    public void close() throws SQLException {
        // Paso 2: cierra todas las conexiones físicas.
    }
}
