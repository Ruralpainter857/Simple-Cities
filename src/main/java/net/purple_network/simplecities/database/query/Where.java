package net.purple_network.simplecities.database.query;

import net.purple_network.simplecities.database.SqlIdentifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * Constructeur de clause WHERE. Toutes les valeurs passent par des paramètres
 * préparés ; jamais par concaténation de chaînes.
 *
 * <pre>{@code
 * Where.eq("uuid", uuid).and(Where.gt("xp", 100));
 * }</pre>
 */
public final class Where {
    private final String sql;
    private final List<Object> params;

    private Where(String sql, List<Object> params) {
        this.sql = sql;
        this.params = params;
    }

    public String sql() { return sql; }
    public List<Object> params() { return params; }
    public boolean isEmpty() { return sql.isEmpty(); }

    public static Where empty() { return new Where("", new ArrayList<>()); }

    public static Where raw(String sql, Object... params) {
        return new Where(sql, new ArrayList<>(Arrays.asList(params)));
    }

    private static Where binary(String column, String op, Object value) {
        return raw(SqlIdentifier.quoteQualified(column) + " " + op + " ?", value);
    }

    public static Where eq(String column, Object value) {
        if (value == null) return isNull(column);
        return binary(column, "=", value);
    }

    public static Where neq(String column, Object value) {
        if (value == null) return isNotNull(column);
        return binary(column, "<>", value);
    }

    public static Where gt(String column, Object value) { return binary(column, ">", value); }
    public static Where gte(String column, Object value) { return binary(column, ">=", value); }
    public static Where lt(String column, Object value) { return binary(column, "<", value); }
    public static Where lte(String column, Object value) { return binary(column, "<=", value); }

    public static Where like(String column, String pattern) {
        return binary(column, "LIKE", pattern);
    }

    public static Where notLike(String column, String pattern) {
        return binary(column, "NOT LIKE", pattern);
    }

    public static Where between(String column, Object low, Object high) {
        return raw(SqlIdentifier.quoteQualified(column) + " BETWEEN ? AND ?", low, high);
    }

    public static Where in(String column, Collection<?> values) {
        if (values == null || values.isEmpty()) {
            return raw("1=0");
        }
        StringBuilder sb = new StringBuilder(SqlIdentifier.quoteQualified(column));
        sb.append(" IN (");
        boolean first = true;
        for (int i = 0; i < values.size(); i++) {
            if (!first) sb.append(", ");
            sb.append('?');
            first = false;
        }
        sb.append(')');
        return new Where(sb.toString(), new ArrayList<>(values));
    }

    public static Where notIn(String column, Collection<?> values) {
        if (values == null || values.isEmpty()) {
            return raw("1=1");
        }
        StringBuilder sb = new StringBuilder(SqlIdentifier.quoteQualified(column));
        sb.append(" NOT IN (");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append('?');
        }
        sb.append(')');
        return new Where(sb.toString(), new ArrayList<>(values));
    }

    public static Where isNull(String column) {
        return new Where(SqlIdentifier.quoteQualified(column) + " IS NULL", new ArrayList<>());
    }

    public static Where isNotNull(String column) {
        return new Where(SqlIdentifier.quoteQualified(column) + " IS NOT NULL", new ArrayList<>());
    }

    public Where and(Where other) { return combine("AND", other); }
    public Where or(Where other) { return combine("OR", other); }

    private Where combine(String op, Where other) {
        if (other == null || other.isEmpty()) return this;
        if (this.isEmpty()) return other;
        List<Object> merged = new ArrayList<>(this.params.size() + other.params.size());
        merged.addAll(this.params);
        merged.addAll(other.params);
        return new Where("(" + this.sql + ") " + op + " (" + other.sql + ")", merged);
    }

    public static Where allOf(Where... clauses) { return joinAll("AND", clauses); }
    public static Where anyOf(Where... clauses) { return joinAll("OR", clauses); }

    private static Where joinAll(String op, Where... clauses) {
        Where result = empty();
        for (Where w : clauses) {
            if (w == null || w.isEmpty()) continue;
            result = "AND".equals(op) ? result.and(w) : result.or(w);
        }
        return result;
    }

    public Where not() {
        if (isEmpty()) return this;
        return new Where("NOT (" + sql + ")", new ArrayList<>(params));
    }
}
