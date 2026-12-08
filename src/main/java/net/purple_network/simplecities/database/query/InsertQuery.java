package net.purple_network.simplecities.database.query;

import net.purple_network.simplecities.database.ConnectionPool;
import net.purple_network.simplecities.database.DatabaseException;
import net.purple_network.simplecities.database.SqlIdentifier;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

/**
 * Constructeur d'INSERT, supporte INSERT ... ON DUPLICATE KEY UPDATE (upsert).
 */
public final class InsertQuery {
    private final ConnectionPool pool;
    private final String table;
    private final LinkedHashMap<String, Object> values = new LinkedHashMap<>();
    private final LinkedHashMap<String, Object> onDuplicate = new LinkedHashMap<>();
    private boolean ignore;

    public InsertQuery(ConnectionPool pool, String table) {
        this.pool = pool;
        this.table = SqlIdentifier.validate(table);
    }

    public InsertQuery set(String column, Object value) {
        values.put(SqlIdentifier.validate(column), value);
        return this;
    }

    public InsertQuery setAll(Map<String, Object> map) {
        for (var e : map.entrySet()) set(e.getKey(), e.getValue());
        return this;
    }

    public InsertQuery ignore() { this.ignore = true; return this; }

    /** Active "ON DUPLICATE KEY UPDATE" — sans argument, met à jour toutes les colonnes set. */
    public InsertQuery onDuplicateKeyUpdate() {
        onDuplicate.putAll(values);
        return this;
    }

    public InsertQuery onDuplicateKeyUpdate(String column, Object value) {
        onDuplicate.put(SqlIdentifier.validate(column), value);
        return this;
    }

    public String toSql() {
        if (values.isEmpty()) throw new DatabaseException("INSERT requires at least one .set(column, value)");
        StringBuilder sb = new StringBuilder("INSERT ");
        if (ignore) sb.append("IGNORE ");
        sb.append("INTO ").append(SqlIdentifier.quote(table)).append(" (");
        boolean first = true;
        for (String col : values.keySet()) {
            if (!first) sb.append(", ");
            sb.append(SqlIdentifier.quote(col));
            first = false;
        }
        sb.append(") VALUES (");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append('?');
        }
        sb.append(')');
        if (!onDuplicate.isEmpty()) {
            sb.append(" ON DUPLICATE KEY UPDATE ");
            int i = 0;
            for (String col : onDuplicate.keySet()) {
                if (i++ > 0) sb.append(", ");
                sb.append(SqlIdentifier.quote(col)).append(" = ?");
            }
        }
        return sb.toString();
    }

    public List<Object> params() {
        List<Object> p = new ArrayList<>(values.size() + onDuplicate.size());
        p.addAll(values.values());
        p.addAll(onDuplicate.values());
        return p;
    }

    /** Exécute et renvoie le nombre de lignes affectées. */
    public int execute() {
        String sql = toSql();
        try (Connection c = pool.getConnection();
             PreparedStatement ps = PreparedSql.prepare(c, sql, params())) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw PreparedSql.wrap(sql, e);
        }
    }

    /** Exécute et renvoie la clé générée si la colonne PK est AUTO_INCREMENT. */
    public OptionalLong executeReturningId() {
        String sql = toSql();
        try (Connection c = pool.getConnection();
             PreparedStatement ps = PreparedSql.prepareReturningKeys(c, sql, params())) {
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return OptionalLong.of(keys.getLong(1));
                return OptionalLong.empty();
            }
        } catch (SQLException e) {
            throw PreparedSql.wrap(sql, e);
        }
    }
}
