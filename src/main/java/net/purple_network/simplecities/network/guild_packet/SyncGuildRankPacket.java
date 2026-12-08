package net.purple_network.simplecities.network.guild_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;

import java.util.List;

public record SyncGuildRankPacket(List<Boolean> perms, String rankName) implements CustomPacketPayload {

    public static final Type<SyncGuildRankPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "sync_guild_rank"));

    public static final StreamCodec<FriendlyByteBuf, SyncGuildRankPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL.apply(ByteBufCodecs.list()), SyncGuildRankPacket::perms,
                    ByteBufCodecs.stringUtf8(128), SyncGuildRankPacket::rankName,
                    SyncGuildRankPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
