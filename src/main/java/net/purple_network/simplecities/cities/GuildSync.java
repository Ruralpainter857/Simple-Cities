package net.purple_network.simplecities.cities;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.purple_network.simplecities.network.guild_packet.OpenGuildViewPacket;

/**
 * Renvoie l'etat d'une guilde aux clients concernes apres chaque modification.
 *
 * <p>Sans cela la GUI restait figee sur l'instantane recu a son ouverture : un depot
 * en banque, une promotion ou un changement de rang etaient bien appliques cote serveur
 * mais n'apparaissaient jamais a l'ecran.</p>
 */
public final class GuildSync {

    private GuildSync() {
    }

    /** Met a jour un seul joueur. */
    public static void refresh(ServerPlayer player, City guild) {
        if (guild == null) {
            return;
        }
        PacketDistributor.sendToPlayer(player, new OpenGuildViewPacket(guild, false));
    }

    /** Met a jour tous les membres de la guilde actuellement connectes. */
    public static void refreshAll(MinecraftServer server, City guild) {
        if (server == null || guild == null) {
            return;
        }
        for (GuildMember member : guild.getMembers()) {
            ServerPlayer online = server.getPlayerList().getPlayer(member.playerId());
            if (online != null) {
                PacketDistributor.sendToPlayer(online, new OpenGuildViewPacket(guild, false));
            }
        }
    }
}
