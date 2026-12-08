package net.purple_network.simplecities.network.guild_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;

/**
 * Client -> serveur : action sur un rang de guilde depuis l'onglet Parametres.
 * Le serveur revalide les permissions et la hierarchie avant d'appliquer quoi que ce soit.
 */
public record GuildRankActionPacket(String rankName, int action) implements CustomPacketPayload {

    public static final int MOVE_UP = 0;
    public static final int MOVE_DOWN = 1;
    public static final int DELETE = 2;

    public static final Type<GuildRankActionPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "guild_rank_action"));

    public static final StreamCodec<FriendlyByteBuf, GuildRankActionPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.stringUtf8(128), GuildRankActionPacket::rankName,
                    ByteBufCodecs.INT, GuildRankActionPacket::action,
                    GuildRankActionPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
