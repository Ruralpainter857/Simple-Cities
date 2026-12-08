package net.purple_network.simplecities.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Pool de connexions reposant sur HikariCP. Crée à la demande, valide,
 * réutilise les connexions et les libère automatiquement.
 */
public final class ConnectionPool implements AutoCloseable {
    private final HikariDataSource dataSource;
    private final DatabaseConfig config;

    public ConnectionPool(DatabaseConfig config) {
        this.config = config;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new DatabaseException("MySQL driver not found on classpath", e);
        }

        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(config.jdbcUrl());
        hc.setUsername(config.user());
        hc.setPassword(config.password());
        hc.setMaximumPoolSize(config.maxPoolSize());
        hc.setMinimumIdle(config.minIdle());
        hc.setConnectionTimeout(config.connectionTimeoutMs());
        hc.setIdleTimeout(config.idleTimeoutMs());
        hc.setMaxLifetime(config.maxLifetimeMs());
        hc.setPoolName("YteriaLib-" + config.database());
        hc.addDataSourceProperty("cachePrepStmts", "true");
        hc.addDataSourceProperty("prepStmtCacheSize", "250");
        hc.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        hc.addDataSourceProperty("useServerPrepStmts", "true");
        hc.addDataSourceProperty("rewriteBatchedStatements", "true");

        try {
            this.dataSource = new HikariDataSource(hc);
        } catch (Exception e) {
            throw new DatabaseException("Failed to initialize connection pool: " + e.getMessage(), e);
        }
    }

    public Connection getConnection() {
        try {
            return dataSource.getConnection();
        } catch (SQLException e) {
            throw new DatabaseException("Could not acquire connection from pool", e);
        }
    }

    public DatabaseConfig config() { return config; }

    public boolean isClosed() { return dataSource.isClosed(); }

    @Override
    public void close() {
        if (!dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
