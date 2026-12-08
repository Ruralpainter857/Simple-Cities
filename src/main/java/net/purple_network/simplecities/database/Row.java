package net.purple_network.simplecities.database;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Représente une ligne lue depuis un ResultSet sous forme immuable.
 * Toutes les colonnes sont en mémoire — utile pour fermer la connexion
 * immédiatement après la requête.
 */
public final class Row {
    private final Map<String, Object> values;

    Row(Map<String, Object> values) {
        this.values = values;
    }

    public static Row from(ResultSet rs) throws SQLException {
        ResultSetMetaData md = rs.getMetaData();
        int n = md.getColumnCount();
        Map<String, Object> map = new LinkedHashMap<>(n);
        for (int i = 1; i <= n; i++) {
            String name = md.getColumnLabel(i);
            map.put(name, rs.getObject(i));
        }
        return new Row(map);
    }

    public Map<String, Object> asMap() { return Collections.unmodifiableMap(values); }

    public boolean has(String column) { return values.containsKey(column); }

    public Object get(String column) {
        if (!values.containsKey(column)) {
            throw new DatabaseException("No column named '" + column + "' in result");
        }
        return values.get(column);
    }

    public Optional<Object> opt(String column) { return Optional.ofNullable(values.get(column)); }

    public String getString(String column) {
        Object v = get(column);
        return v == null ? null : v.toString();
    }

    public Integer getInt(String column) {
        Object v = get(column);
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        return Integer.parseInt(v.toString());
    }

    public Long getLong(String column) {
        Object v = get(column);
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        return Long.parseLong(v.toString());
    }

    public Double getDouble(String column) {
        Object v = get(column);
        if (v == null) return null;
        if (v instanceof Number n) return n.doubleValue();
        return Double.parseDouble(v.toString());
    }

    public Float getFloat(String column) {
        Object v = get(column);
        if (v == null) return null;
        if (v instanceof Number n) return n.floatValue();
        return Float.parseFloat(v.toString());
    }

    public Boolean getBool(String column) {
        Object v = get(column);
        if (v == null) return null;
        if (v instanceof Boolean b) return b;
        if (v instanceof Number n) return n.intValue() != 0;
        return Boolean.parseBoolean(v.toString());
    }

    public byte[] getBytes(String column) {
        Object v = get(column);
        if (v == null) return null;
        if (v instanceof byte[] b) return b;
        return v.toString().getBytes();
    }

    public UUID getUUID(String column) {
        String s = getString(column);
        return s == null ? null : UUID.fromString(s);
    }

    public Instant getInstant(String column) {
        Object v = get(column);
        if (v == null) return null;
        if (v instanceof Timestamp t) return t.toInstant();
        if (v instanceof java.util.Date d) return d.toInstant();
        return Instant.parse(v.toString());
    }

    public LocalDateTime getDateTime(String column) {
        Object v = get(column);
        if (v == null) return null;
        if (v instanceof Timestamp t) return t.toLocalDateTime();
        if (v instanceof LocalDateTime ldt) return ldt;
        return LocalDateTime.parse(v.toString());
    }

    public LocalDate getDate(String column) {
        Object v = get(column);
        if (v == null) return null;
        if (v instanceof java.sql.Date d) return d.toLocalDate();
        if (v instanceof LocalDate ld) return ld;
        return LocalDate.parse(v.toString());
    }

    @Override
    public String toString() {
        return "Row" + values;
    }
}
