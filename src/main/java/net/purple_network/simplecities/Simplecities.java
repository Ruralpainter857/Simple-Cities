package net.purple_network.simplecities;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.purple_network.simplecities.Registries.*;
import net.purple_network.simplecities.cities.CityQuest;
import net.purple_network.simplecities.cities.GuildManager;
import net.purple_network.simplecities.database.DatabaseManager;
import net.purple_network.simplecities.zones.ZonesManager;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(Simplecities.MOD_ID)
public class Simplecities {
    // Define mod id in a common place for everything to reference
    public static final String MOD_ID = "simplecities";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final ZonesManager MANAGER = new ZonesManager();


    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public Simplecities(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::onClientSetup);
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerConfig.CONFIG_SPEC);

        ItemRegistry.register(modEventBus);
        BlockRegistry.register(modEventBus);
        BlockEntityRegistry.BLOCK_ENTITIES.register(modEventBus);
        CreativeTabRegistry.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.addListener(ModCommands::onRegisterCommands);
        modEventBus.addListener(DatabaseSetup::onServerConfigLoaded);
    }
    public static String version() {
        return ModList.get().getModContainerById(MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("dev");
    }
    public static ResourceLocation id(String id) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, id);
    }

    private void onClientSetup(FMLClientSetupEvent event) {
    }
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        var server = event.getServer();
        CityQuest.load(server);
        MANAGER.setServer(server); // Protection d'injection de données client
        MANAGER.initialiseRegions(); // Charger les Regions depuis le SavedData du monde

        if (DatabaseSetup.isDatabaseReady()) {
            GuildManager.get(server).initializeGuilds();
            MANAGER.initialiseClaims();
        } else {
            LOGGER.info("SimpleCities database not ready yet; will synchronize once connection is established.");
            DatabaseSetup.whenReady().thenRun(() -> {
                if (DatabaseSetup.isDatabaseReady()) {
                    server.execute(() -> {
                        GuildManager.get(server).initializeGuilds();
                        MANAGER.initialiseClaims();
                        LOGGER.info("SimpleCities synchronized with database.");
                    });
                }
            });
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        if (DatabaseSetup.isDatabaseReady()) {
            // Envoyer les données vers les DB avant de fermer les pools
            try {
                GuildManager.get(event.getServer()).syncGuildsWithDB();
                LOGGER.info("SimpleCities data synced with database");
            } catch (Exception e) {
                LOGGER.error("Failed to sync Cities with database", e);
            }

            try {
                MANAGER.syncClaimsToDB();
                LOGGER.info("SimpleCities Claims synced with database");
            } catch (Exception e) {
                LOGGER.error("Failed to sync claims with database", e);
            }
        } else {
            LOGGER.warn("SimpleCities database was not connected; skipping database sync on shutdown.");
        }

        DatabaseManager.get().shutdownAll();
    }
}
