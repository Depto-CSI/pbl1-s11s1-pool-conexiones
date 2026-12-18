package co.edu.icesi.pbl.tienda;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.postgresql.ds.PGSimpleDataSource;

/** De dónde salen las conexiones: directas a PostgreSQL o de HikariCP. */
public final class Conexiones {

    /** Nombre con el que la tienda aparece en pg_stat_activity. */
    public static final String APLICACION = "tienda-pool";

    private Conexiones() {
    }

    /** Servidor de PostgreSQL. Se cambia con -Dtienda.servidor=host:puerto. */
    static String url(String base) {
        return "jdbc:postgresql://" + System.getProperty("tienda.servidor", "localhost:5432") + "/" + base;
    }

    /** Cada getConnection() abre una conexión física nueva y close() la destruye. */
    public static DataSource directas(String base) {
        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setURL(url(base));
        dataSource.setUser("pbl");
        dataSource.setPassword("pbl");
        dataSource.setApplicationName(APLICACION);
        return dataSource;
    }

    /** Un pool de producción con el mismo tamaño y la misma espera que el tuyo. */
    public static HikariDataSource hikari(String base, int tamano, long esperaMs) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url(base));
        config.setUsername("pbl");
        config.setPassword("pbl");
        config.addDataSourceProperty("ApplicationName", APLICACION);
        config.setMaximumPoolSize(tamano);
        config.setMinimumIdle(tamano);
        config.setConnectionTimeout(esperaMs);
        config.setLeakDetectionThreshold(2000);
        config.setPoolName("hikari-tienda");
        return new HikariDataSource(config);
    }
}
