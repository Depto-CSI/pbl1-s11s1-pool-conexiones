package co.edu.icesi.pbl.tienda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Pruebas de los pasos 2 a 5. Corre las de un paso con -Dtest='PoolSimpleTest#paso3*'. */
class PoolSimpleTest {

    static final DataSource ORIGEN = Conexiones.directas("tienda_test");
    static final Duration ESPERA = Duration.ofMillis(300);
    static MonitorPostgres monitor;

    @BeforeAll
    static void abrirMonitor() throws SQLException {
        monitor = new MonitorPostgres("tienda_test");
    }

    @AfterAll
    static void cerrarMonitor() throws SQLException {
        monitor.close();
    }

    static int pid(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT pg_backend_pid()");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Test
    void paso2_abreTodasLasConexionesAlCrearseYLasCierraAlFinal() throws SQLException {
        PoolSimple pool = new PoolSimple(ORIGEN, 3, ESPERA);
        assertEquals(3, monitor.conexionesDeLaTienda(), "El pool abre sus 3 conexiones al crearse");
        pool.close();
        assertEquals(0, monitor.conexionesDeLaTienda(), "close() del pool cierra las conexiones físicas");
    }

    @Test
    void paso3_prestaYRecibeLaMismaConexionFisica() throws SQLException {
        try (PoolSimple pool = new PoolSimple(ORIGEN, 1, ESPERA)) {
            int primera;
            try (Connection con = pool.getConnection()) {
                primera = pid(con);
            }
            for (int i = 0; i < 5; i++) {
                try (Connection con = pool.getConnection()) {
                    assertEquals(primera, pid(con), "Con un pool de 1, siempre es la misma conexión física");
                }
            }
            assertEquals(1, monitor.conexionesDeLaTienda(), "close() devuelve la conexión: no la cierra");
        }
    }

    @Test
    void paso3_esperaYFallaSiNoHayConexionesLibres() throws SQLException {
        try (PoolSimple pool = new PoolSimple(ORIGEN, 1, ESPERA);
             Connection ocupada = pool.getConnection()) {
            assertNotNull(ocupada);
            long inicio = System.nanoTime();
            assertThrows(SQLException.class, pool::getConnection, "Sin conexiones libres, getConnection() falla");
            long ms = (System.nanoTime() - inicio) / 1_000_000;
            assertTrue(ms >= 250, "Antes de fallar espera unos 300 ms, y esperó " + ms);
        }
    }

    @Test
    void paso3_unaConexionDevueltaYaNoSePuedeUsar() throws SQLException {
        try (PoolSimple pool = new PoolSimple(ORIGEN, 1, ESPERA)) {
            Connection con = pool.getConnection();
            con.close();
            assertTrue(con.isClosed(), "Para quien la devolvió, la conexión está cerrada");
            assertThrows(SQLException.class, () -> con.prepareStatement("SELECT 1"),
                    "Usar una conexión devuelta es un error: ya puede tenerla otro");
        }
    }

    @Test
    void paso3_cerrarDosVecesNoLaDevuelveDosVeces() throws SQLException {
        try (PoolSimple pool = new PoolSimple(ORIGEN, 2, ESPERA)) {
            Connection con = pool.getConnection();
            con.close();
            con.close();
            try (Connection a = pool.getConnection(); Connection b = pool.getConnection()) {
                assertThrows(SQLException.class, pool::getConnection,
                        "Con 2 prestadas no queda ninguna: el segundo close() no puede crear una tercera");
            }
        }
    }

    @Test
    void paso4_devuelveLaConexionSinTransaccionPendiente() throws SQLException {
        try (PoolSimple pool = new PoolSimple(ORIGEN, 1, ESPERA)) {
            try (Connection con = pool.getConnection()) {
                con.setAutoCommit(false);
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO cliente (documento, nombre) VALUES ('9001', 'A medias')")) {
                    ps.executeUpdate();
                }
            }
            try (Connection con = pool.getConnection();
                 PreparedStatement ps = con.prepareStatement("SELECT count(*) FROM cliente WHERE documento = '9001'");
                 ResultSet rs = ps.executeQuery()) {
                assertTrue(con.getAutoCommit(), "La conexión vuelve con autocommit");
                rs.next();
                assertEquals(0, rs.getInt(1), "Lo que quedó sin commit se deshace al devolverla");
            }
        }
    }

    @Test
    void paso5_muchosHilosNuncaAbrenMasConexionesQueElTamano() throws Exception {
        try (PoolSimple pool = new PoolSimple(ORIGEN, 4, Duration.ofSeconds(2))) {
            Consultas consultas = new Consultas(pool);
            ExecutorService hilos = Executors.newFixedThreadPool(16);
            List<Future<String>> resultados = new ArrayList<>();
            for (int i = 0; i < 400; i++) {
                resultados.add(hilos.submit(() -> consultas.nombreDe("1001")));
            }
            for (Future<String> resultado : resultados) {
                assertEquals("Ana", resultado.get());
            }
            hilos.shutdown();
            assertEquals(4, monitor.conexionesDeLaTienda(), "16 hilos comparten 4 conexiones");
        }
    }
}
