package co.edu.icesi.pbl.tienda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

/** Pruebas del paso 6: estadísticas del pool y detección de fugas. */
class MonitoreoTest {

    static final DataSource ORIGEN = Conexiones.directas("tienda_test");

    @Test
    void cuentaLasConexionesEnUsoYLibres() throws SQLException {
        try (PoolSimple pool = new PoolSimple(ORIGEN, 3, Duration.ofMillis(300))) {
            Connection a = pool.getConnection();
            Connection b = pool.getConnection();
            assertEquals(2, pool.enUso());
            assertEquals(1, pool.libres());
            a.close();
            assertEquals(1, pool.enUso());
            assertEquals(2, pool.libres());
            b.close();
        }
    }

    @Test
    void cuentaLosHilosQueEsperan() throws Exception {
        try (PoolSimple pool = new PoolSimple(ORIGEN, 1, Duration.ofSeconds(3))) {
            Connection ocupada = pool.getConnection();
            Thread otro = new Thread(() -> {
                try (Connection con = pool.getConnection()) {
                    con.isValid(1);
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            });
            otro.start();
            Thread.sleep(200);
            assertEquals(1, pool.esperando(), "El otro hilo está esperando una conexión");
            ocupada.close();
            otro.join(3000);
            assertEquals(0, pool.esperando());
        }
    }

    /** Pide una conexión y nunca la devuelve: una fuga a propósito. */
    static void olvidarUna(PoolSimple pool) throws SQLException {
        pool.getConnection();
    }

    @Test
    void reportaUnPrestamoQueNuncaVuelve() throws Exception {
        try (PoolSimple pool = new PoolSimple(ORIGEN, 2, Duration.ofMillis(300))) {
            olvidarUna(pool);
            Thread.sleep(300);
            List<String> viejos = pool.prestamosDeMasDe(Duration.ofMillis(200));
            assertEquals(1, viejos.size(), "olvidarUna se quedó con una conexión");
            assertTrue(viejos.get(0).contains("MonitoreoTest.olvidarUna"),
                    "El informe dice dónde se pidió la conexión: " + viejos.get(0));
            assertEquals(1, pool.enUso());
        }
    }
}
