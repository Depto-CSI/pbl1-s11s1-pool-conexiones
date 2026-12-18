package co.edu.icesi.pbl.tienda;

import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.logging.Logger;
import javax.sql.DataSource;

/**
 * Lo que DataSource exige y un pool simple no necesita. Quien extiende esta clase solo
 * escribe getConnection().
 */
public abstract class DataSourceBase implements DataSource {

    @Override
    public Connection getConnection(String usuario, String clave) throws SQLException {
        throw new SQLFeatureNotSupportedException("Usa getConnection() sin usuario ni clave");
    }

    @Override
    public PrintWriter getLogWriter() {
        return null;
    }

    @Override
    public void setLogWriter(PrintWriter out) {
    }

    @Override
    public void setLoginTimeout(int segundos) {
    }

    @Override
    public int getLoginTimeout() {
        return 0;
    }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        throw new SQLFeatureNotSupportedException();
    }

    @Override
    public <T> T unwrap(Class<T> tipo) throws SQLException {
        if (tipo.isInstance(this)) {
            return tipo.cast(this);
        }
        throw new SQLException("Este DataSource no envuelve un " + tipo.getName());
    }

    @Override
    public boolean isWrapperFor(Class<?> tipo) {
        return tipo.isInstance(this);
    }
}
