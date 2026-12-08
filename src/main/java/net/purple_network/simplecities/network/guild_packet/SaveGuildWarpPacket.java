package net.purple_network.simplecities.network.guild_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;

public record SaveGuildWarpPacket(int x, int y, int z, String rank, String name) implements CustomPacketPayload {
    public static final Type<SaveGuildWarpPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "save_guild_warp"));

    public static final StreamCodec<FriendlyByteBuf, SaveGuildWarpPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, SaveGuildWarpPacket::x,
                    ByteBufCodecs.INT, SaveGuildWarpPacket::y,
                    ByteBufCodecs.INT, SaveGuildWarpPacket::z,
                    ByteBufCodecs.stringUtf8(16), SaveGuildWarpPacket::rank,
                    ByteBufCodecs.stringUtf8(32), SaveGuildWarpPacket::name,
                    SaveGuildWarpPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
