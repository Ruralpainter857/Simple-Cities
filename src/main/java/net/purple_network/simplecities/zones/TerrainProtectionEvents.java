package net.purple_network.simplecities.zones;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.cities.City;
import net.purple_network.simplecities.cities.GuildManager;
import net.purple_network.simplecities.cities.GuildPermissions;

import java.util.Objects;

@EventBusSubscriber(modid = Simplecities.MOD_ID)
public class TerrainProtectionEvents {

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        if (player.isCreative()){
            return; // Tu dois pouvoir construire en creative
        }
        //System.out.println("Survival gamemode"); -> Debug

        //TODO; Check le système
        int chunkX = event.getPos().getX() >> 4;
        int chunkZ = event.getPos().getZ() >> 4;
        GuildManager manager = GuildManager.get(Objects.requireNonNull(player.getServer()));

        City claimOwner = manager.getGuildAtChunk(chunkX, chunkZ, event.getPlayer().level().dimension());
        if (claimOwner == null) { // Si y'a pas de claim -> Perm
            return;
        }

        if (!claimOwner.hasPermission(player.getUUID(), GuildPermissions::MayBreakBlocks)) {
            event.setCanceled(true);
            player.displayClientMessage(
                    Component.literal("Cette zone appartient à " + claimOwner.getName())
                            .withStyle(ChatFormatting.RED), true
            );
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.isCreative()){
            return; // Tu dois pouvoir construire en créative
        }
        int chunkX = event.getPos().getX() >> 4;
        int chunkZ = event.getPos().getZ() >> 4;
        GuildManager manager = GuildManager.get(Objects.requireNonNull(player.getServer()));

        City claimOwner = manager.getGuildAtChunk(chunkX, chunkZ, player.level().dimension());
        if (claimOwner == null) { // Si y'a pas de claim
            return;
        }

        if (!claimOwner.hasPermission(player.getUUID(), GuildPermissions::MayBreakBlocks)) {
            event.setCanceled(true);
            player.displayClientMessage(
                    Component.literal("Cette zone appartient à " + claimOwner.getName())
                            .withStyle(ChatFormatting.RED), true
            );
        }
    }
    @SubscribeEvent
    public static void onContainerOpened(PlayerContainerEvent.Open event){
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative()) {
            return; // Protection Client-Side action/Perm Creative
        }
        // L'autre truc c'est que ces zones devront être stockés sur DB je pense...
        int chunkX = event.getEntity().getOnPos().getX() >> 4;
        int chunkZ = event.getEntity().getOnPos().getZ() >> 4;
        GuildManager manager = GuildManager.get(Objects.requireNonNull(player.getServer()));

        City claimOwner = manager.getGuildAtChunk(chunkX, chunkZ, player.level().dimension());
        if (claimOwner == null) {
            return;
        }
        if (!claimOwner.hasPermission(player.getUUID(), GuildPermissions::MayOpenContainers)) {
            player.closeContainer();
            player.displayClientMessage(
                    Component.literal("Cette zone appartient à " + claimOwner.getName())
                            .withStyle(ChatFormatting.RED), true
            );
        }
    }
}