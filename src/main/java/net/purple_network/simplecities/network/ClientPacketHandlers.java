package net.purple_network.simplecities.network;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.purple_network.simplecities.cities.CityQuest;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.purple_network.simplecities.gui.screens.GuildCreationGui;
import net.purple_network.simplecities.gui.screens.GuildGui;
import net.purple_network.simplecities.network.guild_packet.OpenGuildViewPacket;
import net.purple_network.simplecities.network.guild_packet.OpenWarperGuiPacket;
import net.purple_network.simplecities.gui.screens.MarketGui;
import net.purple_network.simplecities.network.guild_packet.RemoveSpikePacket;
import net.purple_network.simplecities.network.guild_packet.RenderRingPacket;
import net.purple_network.simplecities.network.market_packet.OpenMarketPacket;

import java.util.List;

public class ClientPacketHandlers {


    public static void openGuildCreation(IPayloadContext ctx) {
        Minecraft.getInstance().setScreen(new GuildCreationGui(ctx.player()));
    }

    public static void openMarket(OpenMarketPacket packet) {
        Minecraft.getInstance().setScreen(new MarketGui(packet.pos(), packet.trades(), packet.manage(), packet.ownerName()));
    }

    public static void openGuildView(Player player, OpenGuildViewPacket packet) {
        CityQuest.setClientQuests(packet.quests());
        Minecraft minecraft = Minecraft.getInstance();
        // Si la GUI est deja ouverte, on la met a jour sur place : l'onglet et la page
        // consultes sont conserves, ce qui permet de rafraichir apres chaque action.
        if (minecraft.screen instanceof GuildGui gui) {
            gui.updateGuild(packet.guild());
            return;
        }
        if (!packet.forceOpen()) {
            // Simple rafraichissement : on n'ouvre pas la GUI par surprise.
            return;
        }
        minecraft.setScreen(new GuildGui(player, packet.guild()));
    }

    public static void openWarperGui(Player player, OpenWarperGuiPacket packet) {
        /*Minecraft.getInstance().setScreen(new WarperGui(
                player,
                new net.minecraft.core.BlockPos(packet.x(), packet.y(), packet.z()),
                packet.ranknames()
        ));*/
    }

    public static void handleRenderSpike(RenderRingPacket packet) {
        /*ClientRingData.ACTIVE_RINGS.put(new Vec3(packet.x(), packet.y(), packet.z()),
                packet.isBaseManager() ? PentaclesType.BASE_MANAGER : PentaclesType.CLAIM_GENERATOR);*/
    }

    public static void handleRemoveSpike(RemoveSpikePacket packet) {
        Vec3 position = new Vec3(packet.x(), packet.y(), packet.z());
        //ClientRingData.ACTIVE_RINGS.remove(position);
    }


}
