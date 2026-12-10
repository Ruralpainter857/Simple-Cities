package net.purple_network.simplecities.Registries;

import net.neoforged.fml.event.config.ModConfigEvent;
import net.purple_network.simplecities.ServerConfig;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.database.Database;
import net.purple_network.simplecities.database.DatabaseConfig;
import net.purple_network.simplecities.database.DatabaseManager;
import net.purple_network.simplecities.database.schema.Column;

import java.util.concurrent.CompletableFuture;

public class DatabaseSetup {

    private static volatile CompletableFuture<Void> initFuture = CompletableFuture.completedFuture(null);
    private static volatile boolean dbReady = false;

    private static String ZDBPW() {
        return ServerConfig.CONFIG.ZDBPW.get();
    }
    private static int port() {
        return ServerConfig.CONFIG.port.get();
    }
    private static String host() {
        return ServerConfig.CONFIG.URL.get();
    }
    public static String name() {
        return ServerConfig.CONFIG_SPEC.isLoaded()
                ? ServerConfig.CONFIG.NAME.get()
                : ServerConfig.CONFIG.NAME.getDefault();
    }
    private static String userName() {
        return ServerConfig.CONFIG.USERNAME.get();
    }

    public static boolean isDatabaseReady() {
        return dbReady && DatabaseManager.get().isRegistered(name());
    }

    public static CompletableFuture<Void> whenReady() {
        return initFuture;
    }

    public static void onServerConfigLoaded(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() != ServerConfig.CONFIG_SPEC) {
            return;
        }

        String dbHost = host();
        int dbPort = port();
        String dbName = name();
        String dbUser = userName();
        String dbPass = ZDBPW();

        dbReady = false;
        initFuture = CompletableFuture.runAsync(() -> {
            try {
                DatabaseManager manager = DatabaseManager.get();

                DatabaseConfig zonesDBConfig = DatabaseConfig.builder()
                        .host(dbHost).port(dbPort)
                        .database(dbName)
                        .credentials(dbUser, dbPass)
                        .maxPoolSize(10)
                        .build();
                Database zonesDB = manager.getOrRegister(dbName, zonesDBConfig);

                zonesDB.schema().createTable("players").ifNotExists()
                        .column(Column.uuid("uuid").primaryKey())
                        .column(Column.intCol("guild_id"))
                        .column(Column.text("name"))
                        .column(Column.doubleCol("balance"))
                        .execute();

                zonesDB.schema().createTable("guilds").ifNotExists()
                        .column(Column.intCol("guild_id").autoIncrement().primaryKey())
                        .column(Column.json("guild_attributes"))
                        .column(Column.uuid("owner"))
                        .column(Column.doubleCol("bank"))
                        .column(Column.json("members"))
                        .column(Column.json("ranks"))
                        .execute();

                zonesDB.schema().createTable("claims").ifNotExists()
                        .column(Column.intCol("zone_id").autoIncrement().primaryKey())
                        .column(Column.text("aabb"))
                        .column(Column.text("in_game_id"))
                        .column(Column.varchar("guild_uuid", 40))
                        .column(Column.varchar("level", 128))
                        .column(Column.json("whitelist"))
                        .execute();

                dbReady = true;
                Simplecities.LOGGER.info("SimpleCities database '{}' initialized asynchronously.", dbName);
            } catch (Exception e) {
                dbReady = false;
                Simplecities.LOGGER.error("Failed to initialize SimpleCities database '{}'. The server will run without database sync.", dbName, e);
            }
        });
    }
}

