package net.purple_network.simplecities.database.query;

import net.purple_network.simplecities.database.ConnectionPool;
import net.purple_network.simplecities.database.DatabaseException;
import net.purple_network.simplecities.database.SqlIdentifier;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public final class DeleteQuery {
    private final ConnectionPool pool;
    private final String table;
    private Where where = Where.empty();
    private Integer limit;
    private boolean allowEmptyWhere;

    public DeleteQuery(ConnectionPool pool, String table) {
        this.pool = pool;
        this.table = SqlIdentifier.validate(table);
    }

    public DeleteQuery where(Where clause) { this.where = this.where.and(clause); return this; }
    public DeleteQuery limit(int limit) { this.limit = limit; return this; }

    /** Sécurité: par défaut un DELETE sans WHERE est refusé. */
    public DeleteQuery allowEmptyWhere() { this.allowEmptyWhere = true; return this; }

    public String toSql() {
        if (where.isEmpty() && !allowEmptyWhere) {
            throw new DatabaseException(
                "Refusing DELETE without WHERE — call .allowEmptyWhere() if intentional");
        }
        StringBuilder sb = new StringBuilder("DELETE FROM ").append(SqlIdentifier.quote(table));
        if (!where.isEmpty()) sb.append(" WHERE ").append(where.sql());
        if (limit != null) sb.append(" LIMIT ").append(limit);
        return sb.toString();
    }

    public int execute() {
        String sql = toSql();
        try (Connection c = pool.getConnection();
             PreparedStatement ps = PreparedSql.prepare(c, sql, where.params())) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw PreparedSql.wrap(sql, e);
        }
    }
}
