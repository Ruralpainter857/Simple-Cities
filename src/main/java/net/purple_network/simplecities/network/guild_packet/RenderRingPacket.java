package net.purple_network.simplecities.network.guild_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record RenderRingPacket(double x, double y, double z, boolean isBaseManager) implements CustomPacketPayload {

    public static final Type<RenderRingPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("ytermod", "render_ring"));

    public static final StreamCodec<FriendlyByteBuf, RenderRingPacket> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.DOUBLE, RenderRingPacket::x,
            ByteBufCodecs.DOUBLE, RenderRingPacket::y,
            ByteBufCodecs.DOUBLE, RenderRingPacket::z,
            ByteBufCodecs.BOOL, RenderRingPacket::isBaseManager,
            RenderRingPacket::new
        );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
