package net.purple_network.simplecities.database.query;

import net.purple_network.simplecities.database.DatabaseException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/**
 * Outils internes pour binder les paramètres et exécuter en sécurité.
 */
final class PreparedSql {
    private PreparedSql() {}

    static PreparedStatement prepare(Connection conn, String sql, List<Object> params) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(sql);
        bind(ps, params);
        return ps;
    }

    static PreparedStatement prepareReturningKeys(Connection conn, String sql, List<Object> params) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        bind(ps, params);
        return ps;
    }

    static void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object v = params.get(i);
            if (v instanceof java.util.UUID u) {
                ps.setString(i + 1, u.toString());
            } else if (v instanceof java.time.Instant ins) {
                ps.setTimestamp(i + 1, java.sql.Timestamp.from(ins));
            } else if (v instanceof java.time.LocalDateTime ldt) {
                ps.setTimestamp(i + 1, java.sql.Timestamp.valueOf(ldt));
            } else if (v instanceof java.time.LocalDate ld) {
                ps.setDate(i + 1, java.sql.Date.valueOf(ld));
            } else if (v instanceof Enum<?> e) {
                ps.setString(i + 1, e.name());
            } else {
                ps.setObject(i + 1, v);
            }
        }
    }

    static DatabaseException wrap(String sql, SQLException e) {
        return new DatabaseException("SQL error executing: " + sql + " — " + e.getMessage(), e);
    }
}
