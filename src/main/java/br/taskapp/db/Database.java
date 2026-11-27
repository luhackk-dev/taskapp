package br.taskapp.db;

import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/** Acesso ao pool JDBC definido em META-INF/context.xml (recurso jdbc/TaskDB). */
public final class Database {

    private static final String JNDI_NAME = "java:comp/env/jdbc/TaskDB";
    private static volatile DataSource dataSource;

    private Database() { }

    public static Connection getConnection() throws SQLException {
        DataSource ds = dataSource;
        if (ds == null) {
            synchronized (Database.class) {
                if (dataSource == null) {
                    try {
                        dataSource = (DataSource) new InitialContext().lookup(JNDI_NAME);
                    } catch (NamingException e) {
                        throw new SQLException("Recurso JDBC " + JNDI_NAME + " não encontrado", e);
                    }
                }
                ds = dataSource;
            }
        }
        return ds.getConnection();
    }
}
