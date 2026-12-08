package net.purple_network.simplecities.database.schema;

import net.purple_network.simplecities.database.ConnectionPool;
import net.purple_network.simplecities.database.DatabaseException;
import net.purple_network.simplecities.database.SqlIdentifier;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * API DDL: création/suppression/altération de tables, listing.
 */
public final class Schema {
    private final ConnectionPool pool;

    public Schema(ConnectionPool pool) { this.pool = pool; }

    public TableBuilder createTable(String table) {
        return new TableBuilder(pool, table);
    }

    public void dropTable(String table) {
        executeRaw("DROP TABLE " + SqlIdentifier.quote(table));
    }

    public void dropTableIfExists(String table) {
        executeRaw("DROP TABLE IF EXISTS " + SqlIdentifier.quote(table));
    }

    public void truncate(String table) {
        executeRaw("TRUNCATE TABLE " + SqlIdentifier.quote(table));
    }

    public void renameTable(String from, String to) {
        executeRaw("RENAME TABLE " + SqlIdentifier.quote(from) + " TO " + SqlIdentifier.quote(to));
    }

    public void addColumn(String table, Column col) {
        executeRaw("ALTER TABLE " + SqlIdentifier.quote(table) + " ADD COLUMN " + col.toSql());
    }

    public void dropColumn(String table, String column) {
        SqlIdentifier.validate(column);
        executeRaw("ALTER TABLE " + SqlIdentifier.quote(table) + " DROP COLUMN " + SqlIdentifier.quote(column));
    }

    public void modifyColumn(String table, Column col) {
        executeRaw("ALTER TABLE " + SqlIdentifier.quote(table) + " MODIFY COLUMN " + col.toSql());
    }

    public void addIndex(String table, String name, String... columns) {
        StringBuilder sb = new StringBuilder("CREATE INDEX ").append(SqlIdentifier.quote(name))
                .append(" ON ").append(SqlIdentifier.quote(table)).append(" (");
        for (int i = 0; i < columns.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(SqlIdentifier.quote(columns[i]));
        }
        sb.append(')');
        executeRaw(sb.toString());
    }

    public void dropIndex(String table, String name) {
        executeRaw("DROP INDEX " + SqlIdentifier.quote(name) + " ON " + SqlIdentifier.quote(table));
    }

    public boolean tableExists(String table) {
        SqlIdentifier.validate(table);
        try (Connection c = pool.getConnection()) {
            DatabaseMetaData md = c.getMetaData();
            try (ResultSet rs = md.getTables(c.getCatalog(), null, table, new String[]{"TABLE"})) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException("tableExists failed: " + e.getMessage(), e);
        }
    }

    public List<String> listTables() {
        try (Connection c = pool.getConnection()) {
            DatabaseMetaData md = c.getMetaData();
            try (ResultSet rs = md.getTables(c.getCatalog(), null, "%", new String[]{"TABLE"})) {
                List<String> out = new ArrayList<>();
                while (rs.next()) out.add(rs.getString("TABLE_NAME"));
                return out;
            }
        } catch (SQLException e) {
            throw new DatabaseException("listTables failed: " + e.getMessage(), e);
        }
    }

    public List<String> listColumns(String table) {
        SqlIdentifier.validate(table);
        try (Connection c = pool.getConnection()) {
            DatabaseMetaData md = c.getMetaData();
            try (ResultSet rs = md.getColumns(c.getCatalog(), null, table, "%")) {
                List<String> out = new ArrayList<>();
                while (rs.next()) out.add(rs.getString("COLUMN_NAME"));
                return out;
            }
        } catch (SQLException e) {
            throw new DatabaseException("listColumns failed: " + e.getMessage(), e);
        }
    }

    public void executeRaw(String sql) {
        try (Connection c = pool.getConnection();
             Statement st = c.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            throw new DatabaseException("DDL failed: " + sql + " — " + e.getMessage(), e);
        }
    }
}
