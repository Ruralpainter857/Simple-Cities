package net.purple_network.simplecities.database;

import net.purple_network.simplecities.Simplecities;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registre central des bases de données. Plusieurs mods peuvent enregistrer
 * leur propre base par un nom logique unique et la récupérer plus tard.
 *
 * <pre>{@code
 * Database db = DatabaseManager.get().register("mymod_economy",
 *     DatabaseConfig.builder()
 *         .host("localhost").database("economy").credentials("user", "pass").build());
 *
 * Database same = DatabaseManager.get().database("mymod_economy");
 * }</pre>
 *
 * <p>Côté serveur uniquement — n'invoquer qu'après {@code ServerStartingEvent}.
 */
public final class DatabaseManager {
    private static final DatabaseManager INSTANCE = new DatabaseManager();

    private final Map<String, Database> databases = new ConcurrentHashMap<>();

    private DatabaseManager() {}

    public static DatabaseManager get() { return INSTANCE; }

    /**
     * Enregistre et ouvre une base. Lève une exception si le nom est déjà pris.
     */
    public Database register(String name, DatabaseConfig config) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(config, "config");
        if (databases.containsKey(name)) {
            throw new DatabaseException("Database already registered: " + name);
        }
        Database db = new Database(name, config);
        databases.put(name, db);
        Simplecities.LOGGER.info("[YteriaLib-DB] Registered database '{}' -> {}:{}/{}",
            name, config.host(), config.port(), config.database());
        return db;
    }

    /**
     * Renvoie la base existante ou en crée une nouvelle si absente.
     */
    public Database getOrRegister(String name, DatabaseConfig config) {
        Database existing = databases.get(name);
        if (existing != null) return existing;
        return register(name, config);
    }

    /** @throws DatabaseException si la base n'est pas enregistrée. */
    public Database database(String name) {
        Database db = databases.get(name);
        if (db == null) throw new DatabaseException("No database registered under name: " + name);
        return db;
    }

    public boolean isRegistered(String name) { return databases.containsKey(name); }

    public Map<String, Database> all() { return Collections.unmodifiableMap(databases); }

    public void unregister(String name) {
        Database db = databases.remove(name);
        if (db != null) {
            db.close();
            Simplecities.LOGGER.info("[YteriaLib-DB] Unregistered database '{}'", name);
        }
    }

    /** À appeler dans ServerStoppingEvent pour fermer proprement les pools. */
    public void shutdownAll() {
        for (var e : databases.entrySet()) {
            try {
                e.getValue().close();
                Simplecities.LOGGER.info("[YteriaLib-DB] Closed database '{}'", e.getKey());
            } catch (Exception ex) {
                Simplecities.LOGGER.error("[YteriaLib-DB] Failed to close '{}'", e.getKey(), ex);
            }
        }
        databases.clear();
    }
}
