package net.purple_network.simplecities.database.migration;

import net.purple_network.simplecities.database.Database;
import net.purple_network.simplecities.database.DatabaseException;
import net.purple_network.simplecities.database.query.Where;
import net.purple_network.simplecities.database.schema.Column;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.database.Database;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Applique des migrations idempotentes en suivant ce qui a déjà tourné dans
 * une table {@code yterialib_migrations}. Chaque mod devrait préfixer ses ids.
 *
 * <pre>{@code
 * new MigrationRunner(db, "mymod")
 *     .add(new Migration() {
 *         public String id() { return "001_create_users"; }
 *         public void up(Database db) {
 *             db.schema().createTable("mymod_users").ifNotExists()
 *                 .column(Column.bigInt("id").primaryKey().autoIncrement())
 *                 .column(Column.varchar("name", 32).notNull())
 *                 .execute();
 *         }
 *     })
 *     .run();
 * }</pre>
 */
public final class MigrationRunner {
    private static final String TABLE = "simplecities_migrations";

    private final net.purple_network.simplecities.database.Database db;
    private final String namespace;
    private final List<Migration> migrations = new ArrayList<>();

    public MigrationRunner(net.purple_network.simplecities.database.Database db, String namespace) {
        this.db = db;
        this.namespace = namespace;
    }

    public MigrationRunner add(Migration migration) {
        migrations.add(migration);
        return this;
    }

    public MigrationRunner addAll(Iterable<Migration> all) {
        for (Migration m : all) migrations.add(m);
        return this;
    }

    public void run() {
        ensureTable();
        migrations.sort(Comparator.comparing(Migration::id));
        for (Migration m : migrations) {
            String fullId = namespace + ":" + m.id();
            if (alreadyApplied(fullId)) {
                Simplecities.LOGGER.debug("[YteriaLib-DB] Migration {} already applied", fullId);
                continue;
            }
            Simplecities.LOGGER.info("[YteriaLib-DB] Applying migration {} ({})", fullId, m.description());
            try {
                db.transactionVoid(tx -> m.up(db));
                db.insertInto(TABLE)
                    .set("id", fullId)
                    .set("description", m.description())
                    .set("applied_at", Instant.now())
                    .execute();
            } catch (Exception e) {
                throw new DatabaseException("Migration failed: " + fullId, e);
            }
        }
    }

    private void ensureTable() {
        if (db.schema().tableExists(TABLE)) return;
        db.schema().createTable(TABLE).ifNotExists()
            .column(Column.varchar("id", 191).primaryKey())
            .column(Column.varchar("description", 255))
            .column(Column.timestamp("applied_at").defaultCurrentTimestamp())
            .execute();
    }

    private boolean alreadyApplied(String fullId) {
        return db.exists(TABLE, Where.eq("id", fullId));
    }
}
