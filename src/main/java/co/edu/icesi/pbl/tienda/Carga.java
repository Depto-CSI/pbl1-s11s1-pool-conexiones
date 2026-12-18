package co.edu.icesi.pbl.tienda;

import com.zaxxer.hikari.HikariDataSource;
import java.sql.SQLException;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.sql.DataSource;

/**
 * Lanza muchas consultas desde varios hilos y mide el tiempo, los errores y las conexiones
 * que ve PostgreSQL.
 *
 * Argumentos: modo (directo, pool o hikari), hilos, peticiones, tamaño del pool y, si se
 * agrega "fuga", una de cada 50 peticiones llama a stockDe(99), que deja su conexión abierta.
 */
public class Carga {

    public static void main(String[] args) throws Exception {
        String modo = args.length > 0 ? args[0] : "directo";
        int hilos = numero(args, 1, 8);
        int peticiones = numero(args, 2, 2000);
        int tamano = numero(args, 3, 10);
        boolean fuga = args.length > 4 && args[4].equals("fuga");

        DataSource dataSource;
        PoolSimple pool = null;
        HikariDataSource hikari = null;
        switch (modo) {
            case "directo" -> dataSource = Conexiones.directas("tienda");
            case "pool" -> dataSource = pool = new PoolSimple(Conexiones.directas("tienda"), tamano, Duration.ofSeconds(2));
            case "hikari" -> dataSource = hikari = Conexiones.hikari("tienda", tamano, 2000);
            default -> throw new IllegalArgumentException("El modo es directo, pool o hikari");
        }
        System.out.println("Modo: " + (modo.equals("directo") ? "sin pool" : modo + " de " + tamano)
                + " · " + hilos + " hilos · " + peticiones + " peticiones" + (fuga ? " · con fuga" : ""));

        Consultas consultas = new Consultas(dataSource);
        AtomicInteger hechas = new AtomicInteger();
        AtomicInteger errores = new AtomicInteger();
        AtomicInteger maximo = new AtomicInteger();
        AtomicBoolean detenida = new AtomicBoolean();
        AtomicReference<String> primerError = new AtomicReference<>();

        try (MonitorPostgres monitor = new MonitorPostgres("tienda")) {
            ScheduledExecutorService muestreo = Executors.newSingleThreadScheduledExecutor();
            muestreo.scheduleAtFixedRate(() -> {
                try {
                    maximo.accumulateAndGet(monitor.conexionesDeLaTienda(), Math::max);
                } catch (SQLException e) {
                    System.out.println("El monitor no pudo leer pg_stat_activity: " + e.getMessage());
                }
            }, 0, 20, TimeUnit.MILLISECONDS);

            ExecutorService trabajadores = Executors.newFixedThreadPool(hilos);
            long inicio = System.nanoTime();
            for (int i = 0; i < peticiones; i++) {
                boolean conFuga = fuga && i % 50 == 49;
                trabajadores.submit(() -> {
                    if (detenida.get()) {
                        return;
                    }
                    try {
                        if (conFuga) {
                            try {
                                consultas.stockDe(99);
                            } catch (DataAccessException productoQueNoExiste) {
                                // la carga sigue, como haría un servidor que atrapa el error
                            }
                        } else {
                            consultas.nombreDe("1001");
                        }
                        hechas.incrementAndGet();
                    } catch (RuntimeException e) {
                        primerError.compareAndSet(null, causa(e));
                        if (errores.incrementAndGet() >= 20) {
                            detenida.set(true);
                        }
                    }
                });
            }
            trabajadores.shutdown();
            trabajadores.awaitTermination(10, TimeUnit.MINUTES);
            long ms = (System.nanoTime() - inicio) / 1_000_000;
            muestreo.shutdownNow();
            muestreo.awaitTermination(1, TimeUnit.SECONDS);

            System.out.println("Tiempo: " + ms + " ms (" + (hechas.get() * 1000L / Math.max(ms, 1)) + " peticiones/s)");
            System.out.println("Hechas: " + hechas.get() + " · Errores: " + errores.get()
                    + (detenida.get() ? " (se detuvo en 20 errores)" : ""));
            if (primerError.get() != null) {
                System.out.println("Primer error: " + primerError.get());
            }
            System.out.println("Conexiones de la tienda en PostgreSQL: máximo " + maximo.get()
                    + " durante la carga, " + monitor.conexionesDeLaTienda() + " al terminar");
            if (pool != null) {
                informe(pool);
            }
        } finally {
            if (pool != null) {
                pool.close();
            }
            if (hikari != null) {
                hikari.close();
            }
        }
    }

    private static void informe(PoolSimple pool) {
        try {
            System.out.println("Pool: " + pool.enUso() + " en uso, " + pool.libres() + " libres, "
                    + pool.esperando() + " hilos esperando");
            for (String prestamo : pool.prestamosDeMasDe(Duration.ofSeconds(1))) {
                System.out.println("  Sin devolver: " + prestamo);
            }
        } catch (UnsupportedOperationException e) {
            System.out.println("Pool: " + e.getMessage());
        }
    }

    private static String causa(Throwable e) {
        Throwable raiz = e;
        while (raiz.getCause() != null) {
            raiz = raiz.getCause();
        }
        return raiz.getMessage();
    }

    private static int numero(String[] args, int i, int porDefecto) {
        return args.length > i ? Integer.parseInt(args[i]) : porDefecto;
    }
}
