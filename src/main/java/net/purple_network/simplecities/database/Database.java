package net.purple_network.simplecities.database;

import net.purple_network.simplecities.database.query.DeleteQuery;
import net.purple_network.simplecities.database.query.InsertQuery;
import net.purple_network.simplecities.database.query.RawQuery;
import net.purple_network.simplecities.database.query.SelectQuery;
import net.purple_network.simplecities.database.query.UpdateQuery;
import net.purple_network.simplecities.database.query.Where;
import net.purple_network.simplecities.database.schema.Schema;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Façade haut niveau: requêtes, schéma, transactions, async.
 * Une instance représente un pool de connexions vers une base MySQL.
 *
 * <pre>{@code
 * Database db = DatabaseManager.get().register("mymod", DatabaseConfig.builder()
 *     .host("localhost").database("mymod").credentials("root", "password").build());
 *
 * db.schema().createTable("users").ifNotExists()
 *     .column(Column.bigInt("id").primaryKey().autoIncrement())
 *     .column(Column.varchar("name", 32).notNull())
 *     .execute();
 *
 * long id = db.insertInto("users").set("name", "Yter").executeReturningId().orElseThrow();
 * Optional<Row> row = db.select().from("users").where(Where.eq("id", id)).fetchOne();
 * }</pre>
 */
public final class Database implements AutoCloseable {
    private final String name;
    private final ConnectionPool pool;
    private final Schema schema;
    private final ExecutorService asyncExecutor;

    Database(String name, DatabaseConfig config) {
        this.name = name;
        this.pool = new ConnectionPool(config);
        this.schema = new Schema(pool);
        this.asyncExecutor = Executors.newFixedThreadPool(
            Math.max(2, config.maxPoolSize()),
            r -> {
                Thread t = new Thread(r, "yterialib-db-" + name);
                t.setDaemon(true);
                return t;
            }
        );
    }

    public String name() { return name; }
    public ConnectionPool pool() { return pool; }
    public Schema schema() { return schema; }

    // ---------- Builders ----------

    public SelectQuery select(String... columns) { return new SelectQuery(pool, columns); }

    public InsertQuery insertInto(String table) { return new InsertQuery(pool, table); }

    public UpdateQuery update(String table) { return new UpdateQuery(pool, table); }

    public DeleteQuery deleteFrom(String table) { return new DeleteQuery(pool, table); }

    public RawQuery raw(String sql, Object... params) { return new RawQuery(pool, sql, params); }

    // ---------- CRUD raccourcis ----------

    public Optional<Row> findOne(String table, Where where) {
        return select().from(table).where(where).fetchOne();
    }

    public List<Row> findAll(String table) {
        return select().from(table).fetchAll();
    }

    public List<Row> findAll(String table, Where where) {
        return select().from(table).where(where).fetchAll();
    }

    public boolean exists(String table, Where where) {
        return select().from(table).where(where).exists();
    }

    public long count(String table) {
        return select().from(table).count();
    }

    public long count(String table, Where where) {
        return select().from(table).where(where).count();
    }

    public int delete(String table, Where where) {
        return deleteFrom(table).where(where).execute();
    }

    // ---------- Batch ----------

    /**
     * Insert/Update en lot. Beaucoup plus rapide qu'un appel par ligne.
     * Toutes les lignes doivent partager le même SQL (mêmes colonnes).
     */
    public int[] batchExecute(String sql, Collection<Object[]> rowsParams) {
        try (Connection c = pool.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (Object[] row : rowsParams) {
                for (int i = 0; i < row.length; i++) ps.setObject(i + 1, row[i]);
                ps.addBatch();
            }
            return ps.executeBatch();
        } catch (SQLException e) {
            throw new DatabaseException("Batch failed: " + sql + " — " + e.getMessage(), e);
        }
    }

    // ---------- Transactions ----------

    public <R> R transaction(Transaction.TransactionWork<R> work) {
        Connection c = pool.getConnection();
        boolean previousAuto;
        try {
            previousAuto = c.getAutoCommit();
            c.setAutoCommit(false);
        } catch (SQLException e) {
            try { c.close(); } catch (SQLException ignored) {}
            throw new DatabaseException("Failed to begin transaction", e);
        }
        try {
            R result = work.run(new Transaction(c));
            c.commit();
            return result;
        } catch (Exception e) {
            try { c.rollback(); } catch (SQLException rb) {
                e.addSuppressed(new DatabaseException("Rollback also failed", rb));
            }
            if (e instanceof DatabaseException dbe) throw dbe;
            throw new DatabaseException("Transaction rolled back: " + e.getMessage(), e);
        } finally {
            try { c.setAutoCommit(previousAuto); } catch (SQLException ignored) {}
            try { c.close(); } catch (SQLException ignored) {}
        }
    }

    public void transactionVoid(Transaction.VoidTransactionWork work) {
        transaction(tx -> { work.run(tx); return null; });
    }

    // ---------- Async ----------

    public <R> CompletableFuture<R> async(java.util.function.Supplier<R> work) {
        return CompletableFuture.supplyAsync(work, asyncExecutor);
    }

    public CompletableFuture<Void> asyncRun(Runnable work) {
        return CompletableFuture.runAsync(work, asyncExecutor);
    }

    // ---------- Health ----------

    public boolean isHealthy() {
        try (Connection c = pool.getConnection()) {
            return c.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    @Override
    public void close() {
        asyncExecutor.shutdown();
        pool.close();
    }
}
