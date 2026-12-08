package net.purple_network.simplecities.Registries;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.purple_network.simplecities.ServerConfig;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.database.Database;
import net.purple_network.simplecities.database.DatabaseConfig;
import net.purple_network.simplecities.database.DatabaseException;
import net.purple_network.simplecities.database.DatabaseManager;
import net.purple_network.simplecities.database.schema.Column;

@EventBusSubscriber(modid = Simplecities.MOD_ID)
public class DatabaseSetup {

    private static String ZDBPW() {
        try{
            return ServerConfig.CONFIG.ZDBPW.get();
        } catch (DatabaseException e) {
            return ServerConfig.CONFIG.ZDBPW.getDefault();
        }
    }
    private static int port() {
        try{
            return ServerConfig.CONFIG.port.get();
        } catch (DatabaseException e) {
            return ServerConfig.CONFIG.port.getDefault();
        }
    }
    private static String host() {
        try{
            return ServerConfig.CONFIG.URL.get();
        } catch (DatabaseException e) {
            return ServerConfig.CONFIG.URL.getDefault();
        }
    }
    public static String name() {
        try{
            return ServerConfig.CONFIG.NAME.get();
        } catch (DatabaseException e) {
            return ServerConfig.CONFIG.NAME.getDefault();
        }
    }
    private static String userName() {
        try{
            return ServerConfig.CONFIG.USERNAME.get();
        } catch (DatabaseException e) {
            return ServerConfig.CONFIG.USERNAME.getDefault();
        }
    }


    @SubscribeEvent
    public static void onServerConfigLoaded(ModConfigEvent.Loading event){
        // DATABASE STUFF (Pas touche)
        if (true) {
            System.out.println("DB TEST");
            DatabaseManager manager = DatabaseManager.get();

            DatabaseConfig ZonesDBconfig = DatabaseConfig.builder()
                    .host(host()).port(port())
                    .database(name())
                    .credentials(userName(), ZDBPW())
                    .maxPoolSize(10)
                    .build();
            Database zonesDB = manager.getOrRegister(name(), ZonesDBconfig);


            zonesDB.schema().createTable("players").ifNotExists()
                    .column(Column.uuid("uuid").primaryKey())
                    .column(Column.intCol("guild_id"))
                    .column(Column.text("name"))                                    ///  Player Table
                    .column(Column.doubleCol("balance"))
                    .execute();

            zonesDB.schema().createTable("guilds").ifNotExists()
                    .column(Column.intCol("guild_id").autoIncrement().primaryKey())        ///  guilds Table
                    .column(Column.json("guild_attributes"))
                    .column(Column.uuid("owner"))
                    .column(Column.doubleCol("bank"))
                    .column(Column.json("members"))
                    .column(Column.json("ranks"))
                    .execute();

            zonesDB.schema().createTable("claims").ifNotExists()                 ///  Claims table
                    .column(Column.intCol("zone_id").autoIncrement().primaryKey())
                    .column(Column.text("aabb")) // Formater "x1,y1,z1,x2,y2,z2"
                    .column(Column.text("in_game_id"))
                    .column(Column.varchar("guild_uuid", 40)) // Un UUID ça devrait pas être + long
                    .column(Column.varchar("level", 128)) // Clé de dimension
                    .column(Column.json("whitelist"))
                    .execute();
            // zonesDB.raw("SELECT * FROM zones") -> Requête SQL native, plus simple de prendre ça :<3

            // Récupérer les données des DB et SavedData


        }

        Simplecities.LOGGER.info("ytermod Databases and Regions Initialized...");
    }
}

