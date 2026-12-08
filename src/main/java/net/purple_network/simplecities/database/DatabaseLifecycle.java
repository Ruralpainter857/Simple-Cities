package net.purple_network.simplecities.database;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.purple_network.simplecities.Simplecities;

/**
 * Ferme automatiquement tous les pools enregistrés quand le serveur s'arrête.
 * Aucun mod consommateur n'a besoin de gérer ça lui-même.
 */
@EventBusSubscriber(modid = Simplecities.MOD_ID)
public final class DatabaseLifecycle {
    private DatabaseLifecycle() {}

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        DatabaseManager.get().shutdownAll();
    }
}
