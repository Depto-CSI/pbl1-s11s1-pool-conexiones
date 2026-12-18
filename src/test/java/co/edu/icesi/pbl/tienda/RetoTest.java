package co.edu.icesi.pbl.tienda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

/** Pruebas del reto. Fallan hasta que tu pool cuide la salud y la configuración de sus conexiones. */
class RetoTest {

    static final DataSource ORIGEN = Conexiones.directas("tienda_test");

    @Test
    void reemplazaUnaConexionQueSeCayo() throws Exception {
        try (PoolSimple pool = new PoolSimple(ORIGEN, 1, Duration.ofMillis(500));
             MonitorPostgres monitor = new MonitorPostgres("tienda_test")) {
            int caida;
            try (Connection con = pool.getConnection()) {
                caida = PoolSimpleTest.pid(con);
            }
            monitor.terminar(caida);
            Thread.sleep(200);
            try (Connection con = pool.getConnection()) {
                assertTrue(con.isValid(1), "El pool no presta una conexión muerta");
                assertNotEquals(caida, PoolSimpleTest.pid(con), "Es una conexión física nueva");
            }
            assertEquals(1, monitor.conexionesDeLaTienda());
        }
    }

    @Test
    void restauraElNivelDeAislamiento() throws SQLException {
        try (PoolSimple pool = new PoolSimple(ORIGEN, 1, Duration.ofMillis(300))) {
            try (Connection con = pool.getConnection()) {
                con.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            }
            try (Connection con = pool.getConnection()) {
                assertEquals(Connection.TRANSACTION_READ_COMMITTED, con.getTransactionIsolation(),
                        "La siguiente transacción no debe heredar Serializable");
            }
        }
    }
}
