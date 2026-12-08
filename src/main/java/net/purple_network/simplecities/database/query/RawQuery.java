package net.purple_network.simplecities.database.query;

import net.purple_network.simplecities.database.ConnectionPool;
import net.purple_network.simplecities.database.Row;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Exécution d'un SQL brut paramétré. À utiliser quand le builder ne suffit pas
 * (procédures stockées, requêtes complexes...). Les valeurs DOIVENT toujours
 * être passées via {@code ?} et l'argument {@code params}, jamais concaténées.
 *
 * <pre>{@code
 * List<Row> rows = db.raw("SELECT * FROM players WHERE xp BETWEEN ? AND ?", 100, 500).fetchAll();
 * }</pre>
 */
public final class RawQuery {
    private final ConnectionPool pool;
    private final String sql;
    private final List<Object> params;

    public RawQuery(ConnectionPool pool, String sql, Object... params) {
        this.pool = pool;
        this.sql = sql;
        this.params = new ArrayList<>(Arrays.asList(params));
    }

    public List<Row> fetchAll() {
        try (Connection c = pool.getConnection();
             PreparedStatement ps = PreparedSql.prepare(c, sql, params);
             ResultSet rs = ps.executeQuery()) {
            List<Row> out = new ArrayList<>();
            while (rs.next()) out.add(Row.from(rs));
            return out;
        } catch (SQLException e) {
            throw PreparedSql.wrap(sql, e);
        }
    }

    public Optional<Row> fetchOne() {
        List<Row> all = fetchAll();
        return all.isEmpty() ? Optional.empty() : Optional.of(all.get(0));
    }

    public int executeUpdate() {
        try (Connection c = pool.getConnection();
             PreparedStatement ps = PreparedSql.prepare(c, sql, params)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw PreparedSql.wrap(sql, e);
        }
    }
}
