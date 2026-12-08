package net.purple_network.simplecities.database.schema;

import net.purple_network.simplecities.database.ConnectionPool;
import net.purple_network.simplecities.database.DatabaseException;
import net.purple_network.simplecities.database.SqlIdentifier;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * CREATE TABLE fluide.
 *
 * <pre>{@code
 * db.schema().createTable("players")
 *     .ifNotExists()
 *     .column(Column.uuid("uuid").primaryKey())
 *     .column(Column.varchar("name", 32).notNull())
 *     .column(Column.intCol("xp").notNull().defaultValue(0))
 *     .column(Column.timestamp("last_seen").defaultCurrentTimestamp())
 *     .index("idx_name", "name")
 *     .execute();
 * }</pre>
 */
public final class TableBuilder {
    private final ConnectionPool pool;
    private final String table;
    private boolean ifNotExists;
    private final List<Column> columns = new ArrayList<>();
    private final List<String> primaryKeys = new ArrayList<>();
    private final List<String> indexes = new ArrayList<>();
    private final List<String> foreignKeys = new ArrayList<>();
    private String engine = "InnoDB";
    private String charset = "utf8mb4";
    private String collation = "utf8mb4_unicode_ci";

    public TableBuilder(ConnectionPool pool, String table) {
        this.pool = pool;
        this.table = SqlIdentifier.validate(table);
    }

    public TableBuilder ifNotExists() { this.ifNotExists = true; return this; }
    public TableBuilder engine(String engine) { this.engine = engine; return this; }
    public TableBuilder charset(String charset) { this.charset = charset; return this; }
    public TableBuilder collation(String collation) { this.collation = collation; return this; }

    public TableBuilder column(Column col) {
        columns.add(col);
        return this;
    }

    public TableBuilder primaryKey(String... cols) {
        for (String c : cols) primaryKeys.add(SqlIdentifier.quote(c));
        return this;
    }

    public TableBuilder index(String name, String... cols) {
        StringBuilder sb = new StringBuilder("INDEX ").append(SqlIdentifier.quote(name)).append(" (");
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(SqlIdentifier.quote(cols[i]));
        }
        sb.append(')');
        indexes.add(sb.toString());
        return this;
    }

    public TableBuilder uniqueIndex(String name, String... cols) {
        StringBuilder sb = new StringBuilder("UNIQUE INDEX ").append(SqlIdentifier.quote(name)).append(" (");
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(SqlIdentifier.quote(cols[i]));
        }
        sb.append(')');
        indexes.add(sb.toString());
        return this;
    }

    public TableBuilder foreignKey(String column, String referencedTable, String referencedColumn) {
        return foreignKey(column, referencedTable, referencedColumn, null, null);
    }

    public TableBuilder foreignKey(String column, String referencedTable, String referencedColumn,
                                   String onDelete, String onUpdate) {
        StringBuilder sb = new StringBuilder("FOREIGN KEY (")
                .append(SqlIdentifier.quote(column)).append(") REFERENCES ")
                .append(SqlIdentifier.quote(referencedTable))
                .append('(').append(SqlIdentifier.quote(referencedColumn)).append(')');
        if (onDelete != null) sb.append(" ON DELETE ").append(onDelete);
        if (onUpdate != null) sb.append(" ON UPDATE ").append(onUpdate);
        foreignKeys.add(sb.toString());
        return this;
    }

    public String toSql() {
        if (columns.isEmpty()) throw new DatabaseException("CREATE TABLE requires at least one column");
        StringBuilder sb = new StringBuilder("CREATE TABLE ");
        if (ifNotExists) sb.append("IF NOT EXISTS ");
        sb.append(SqlIdentifier.quote(table)).append(" (\n");
        boolean first = true;
        List<String> autoPk = new ArrayList<>();
        for (Column c : columns) {
            if (!first) sb.append(",\n");
            sb.append("  ").append(c.toSql());
            if (c.isPrimaryKey()) autoPk.add(SqlIdentifier.quote(c.name()));
            first = false;
        }
        if (!autoPk.isEmpty() || !primaryKeys.isEmpty()) {
            List<String> all = new ArrayList<>(autoPk);
            all.addAll(primaryKeys);
            sb.append(",\n  PRIMARY KEY (").append(String.join(", ", all)).append(')');
        }
        for (Column c : columns) {
            if (c.isUnique()) {
                sb.append(",\n  UNIQUE (").append(SqlIdentifier.quote(c.name())).append(')');
            }
        }
        for (String idx : indexes) sb.append(",\n  ").append(idx);
        for (String fk : foreignKeys) sb.append(",\n  ").append(fk);
        sb.append("\n) ENGINE=").append(engine);
        sb.append(" DEFAULT CHARSET=").append(charset);
        sb.append(" COLLATE=").append(collation);
        return sb.toString();
    }

    public void execute() {
        String sql = toSql();
        try (Connection c = pool.getConnection();
             Statement st = c.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to create table " + table + ": " + e.getMessage(), e);
        }
    }
}
