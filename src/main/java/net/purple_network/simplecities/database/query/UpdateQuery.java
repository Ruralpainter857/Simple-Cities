package net.purple_network.simplecities.database.query;

import net.purple_network.simplecities.database.ConnectionPool;
import net.purple_network.simplecities.database.DatabaseException;
import net.purple_network.simplecities.database.SqlIdentifier;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class UpdateQuery {
    private final ConnectionPool pool;
    private final String table;
    private final LinkedHashMap<String, Object> values = new LinkedHashMap<>();
    private final LinkedHashMap<String, String> rawAssignments = new LinkedHashMap<>();
    private final List<Object> rawParams = new ArrayList<>();
    private Where where = Where.empty();
    private boolean allowEmptyWhere;

    public UpdateQuery(ConnectionPool pool, String table) {
        this.pool = pool;
        this.table = SqlIdentifier.validate(table);
    }

    public UpdateQuery set(String column, Object value) {
        values.put(SqlIdentifier.validate(column), value);
        return this;
    }

    public UpdateQuery setAll(Map<String, Object> map) {
        for (var e : map.entrySet()) set(e.getKey(), e.getValue());
        return this;
    }

    /** Ex: increment("xp", 5) -> SET `xp` = `xp` + ? */
    public UpdateQuery increment(String column, Number amount) {
        SqlIdentifier.validate(column);
        rawAssignments.put(column, SqlIdentifier.quote(column) + " + ?");
        rawParams.add(amount);
        return this;
    }

    public UpdateQuery decrement(String column, Number amount) {
        SqlIdentifier.validate(column);
        rawAssignments.put(column, SqlIdentifier.quote(column) + " - ?");
        rawParams.add(amount);
        return this;
    }

    public UpdateQuery where(Where clause) { this.where = this.where.and(clause); return this; }

    /** Sécurité: par défaut un UPDATE sans WHERE est refusé. */
    public UpdateQuery allowEmptyWhere() { this.allowEmptyWhere = true; return this; }

    public String toSql() {
        if (values.isEmpty() && rawAssignments.isEmpty()) {
            throw new DatabaseException("UPDATE requires at least one .set() or .increment()");
        }
        if (where.isEmpty() && !allowEmptyWhere) {
            throw new DatabaseException(
                "Refusing UPDATE without WHERE — call .allowEmptyWhere() if intentional");
        }
        StringBuilder sb = new StringBuilder("UPDATE ").append(SqlIdentifier.quote(table)).append(" SET ");
        boolean first = true;
        for (String col : values.keySet()) {
            if (!first) sb.append(", ");
            sb.append(SqlIdentifier.quote(col)).append(" = ?");
            first = false;
        }
        for (var e : rawAssignments.entrySet()) {
            if (!first) sb.append(", ");
            sb.append(SqlIdentifier.quote(e.getKey())).append(" = ").append(e.getValue());
            first = false;
        }
        if (!where.isEmpty()) sb.append(" WHERE ").append(where.sql());
        return sb.toString();
    }

    public List<Object> params() {
        List<Object> p = new ArrayList<>(values.size() + rawParams.size() + where.params().size());
        p.addAll(values.values());
        p.addAll(rawParams);
        p.addAll(where.params());
        return p;
    }

    public int execute() {
        String sql = toSql();
        try (Connection c = pool.getConnection();
             PreparedStatement ps = PreparedSql.prepare(c, sql, params())) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw PreparedSql.wrap(sql, e);
        }
    }
}
