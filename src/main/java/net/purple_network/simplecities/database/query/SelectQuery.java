package net.purple_network.simplecities.database.query;

import net.purple_network.simplecities.database.ConnectionPool;
import net.purple_network.simplecities.database.DatabaseException;
import net.purple_network.simplecities.database.Row;
import net.purple_network.simplecities.database.SqlIdentifier;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Constructeur fluide de SELECT. Toutes les valeurs passent en paramètres préparés.
 *
 * <pre>{@code
 * List<Row> top = db.select("uuid", "xp")
 *     .from("players")
 *     .where(Where.gt("xp", 0))
 *     .orderBy("xp", true)
 *     .limit(10)
 *     .fetchAll();
 * }</pre>
 */
public final class SelectQuery {
    private final ConnectionPool pool;
    private final List<String> columns = new ArrayList<>();
    private String table;
    private String tableAlias;
    private final List<String> joins = new ArrayList<>();
    private final List<Object> joinParams = new ArrayList<>();
    private Where where = Where.empty();
    private final List<String> groupBy = new ArrayList<>();
    private Where having = Where.empty();
    private final List<String> orderBy = new ArrayList<>();
    private Integer limit;
    private Integer offset;
    private boolean distinct;
    private boolean forUpdate;

    public SelectQuery(ConnectionPool pool, String... cols) {
        this.pool = pool;
        if (cols == null || cols.length == 0) {
            this.columns.add("*");
        } else {
            this.columns.addAll(Arrays.asList(cols));
        }
    }

    public SelectQuery distinct() { this.distinct = true; return this; }

    public SelectQuery from(String table) {
        this.table = SqlIdentifier.validate(table);
        return this;
    }

    public SelectQuery from(String table, String alias) {
        this.table = SqlIdentifier.validate(table);
        this.tableAlias = SqlIdentifier.validate(alias);
        return this;
    }

    public SelectQuery innerJoin(String table, String onCondition, Object... params) {
        return join("INNER JOIN", table, null, onCondition, params);
    }

    public SelectQuery leftJoin(String table, String onCondition, Object... params) {
        return join("LEFT JOIN", table, null, onCondition, params);
    }

    public SelectQuery rightJoin(String table, String onCondition, Object... params) {
        return join("RIGHT JOIN", table, null, onCondition, params);
    }

    private SelectQuery join(String type, String table, String alias, String onCondition, Object... params) {
        SqlIdentifier.validate(table);
        StringBuilder sb = new StringBuilder(type).append(' ').append(SqlIdentifier.quote(table));
        if (alias != null) sb.append(' ').append(SqlIdentifier.quote(alias));
        sb.append(" ON ").append(onCondition);
        joins.add(sb.toString());
        if (params != null) joinParams.addAll(Arrays.asList(params));
        return this;
    }

    public SelectQuery where(Where clause) {
        this.where = this.where.and(clause);
        return this;
    }

    public SelectQuery andWhere(Where clause) { return where(clause); }

    public SelectQuery groupBy(String... columns) {
        for (String c : columns) groupBy.add(SqlIdentifier.quoteQualified(c));
        return this;
    }

    public SelectQuery having(Where clause) {
        this.having = this.having.and(clause);
        return this;
    }

    public SelectQuery orderBy(String column, boolean descending) {
        orderBy.add(SqlIdentifier.quoteQualified(column) + (descending ? " DESC" : " ASC"));
        return this;
    }

    public SelectQuery orderBy(String column) { return orderBy(column, false); }

    public SelectQuery limit(int limit) { this.limit = limit; return this; }
    public SelectQuery offset(int offset) { this.offset = offset; return this; }
    public SelectQuery forUpdate() { this.forUpdate = true; return this; }

    public String toSql() {
        if (table == null) throw new DatabaseException("SELECT requires .from(table)");
        StringBuilder sb = new StringBuilder("SELECT ");
        if (distinct) sb.append("DISTINCT ");
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) sb.append(", ");
            String col = columns.get(i);
            if ("*".equals(col) || col.contains("(") || col.contains(" ")) {
                sb.append(col);
            } else {
                sb.append(SqlIdentifier.quoteQualified(col));
            }
        }
        sb.append(" FROM ").append(SqlIdentifier.quote(table));
        if (tableAlias != null) sb.append(' ').append(SqlIdentifier.quote(tableAlias));
        for (String j : joins) sb.append(' ').append(j);
        if (!where.isEmpty()) sb.append(" WHERE ").append(where.sql());
        if (!groupBy.isEmpty()) {
            sb.append(" GROUP BY ");
            for (int i = 0; i < groupBy.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(groupBy.get(i));
            }
        }
        if (!having.isEmpty()) sb.append(" HAVING ").append(having.sql());
        if (!orderBy.isEmpty()) {
            sb.append(" ORDER BY ");
            for (int i = 0; i < orderBy.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(orderBy.get(i));
            }
        }
        if (limit != null) sb.append(" LIMIT ").append(limit);
        if (offset != null) sb.append(" OFFSET ").append(offset);
        if (forUpdate) sb.append(" FOR UPDATE");
        return sb.toString();
    }

    public List<Object> params() {
        List<Object> all = new ArrayList<>(joinParams.size() + where.params().size() + having.params().size());
        all.addAll(joinParams);
        all.addAll(where.params());
        all.addAll(having.params());
        return all;
    }

    public List<Row> fetchAll() {
        String sql = toSql();
        List<Object> p = params();
        try (Connection c = pool.getConnection();
             PreparedStatement ps = PreparedSql.prepare(c, sql, p);
             ResultSet rs = ps.executeQuery()) {
            List<Row> out = new ArrayList<>();
            while (rs.next()) out.add(Row.from(rs));
            return out;
        } catch (SQLException e) {
            throw PreparedSql.wrap(sql, e);
        }
    }

    public <T> List<T> fetchAll(Function<Row, T> mapper) {
        List<Row> rows = fetchAll();
        List<T> out = new ArrayList<>(rows.size());
        for (Row r : rows) out.add(mapper.apply(r));
        return out;
    }

    public Optional<Row> fetchOne() {
        limit(1);
        List<Row> rows = fetchAll();
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public <T> Optional<T> fetchOne(Function<Row, T> mapper) {
        return fetchOne().map(mapper);
    }

    /** Renvoie la 1ère colonne de la 1ère ligne ou null. */
    @SuppressWarnings("unchecked")
    public <T> T fetchScalar() {
        Optional<Row> r = fetchOne();
        if (r.isEmpty()) return null;
        var map = r.get().asMap();
        if (map.isEmpty()) return null;
        return (T) map.values().iterator().next();
    }

    public long count() {
        String sql = "SELECT COUNT(*) AS c FROM " + SqlIdentifier.quote(table)
                + (where.isEmpty() ? "" : " WHERE " + where.sql());
        try (Connection c = pool.getConnection();
             PreparedStatement ps = PreparedSql.prepare(c, sql, where.params());
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            throw PreparedSql.wrap(sql, e);
        }
    }

    public boolean exists() { return count() > 0L; }
}
