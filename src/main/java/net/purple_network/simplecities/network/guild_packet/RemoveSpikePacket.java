package net.purple_network.simplecities.network.guild_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record RemoveSpikePacket(double x, double y, double z) implements CustomPacketPayload {

    public static final Type<RemoveSpikePacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("ytermod", "remove_spike"));

    public static final StreamCodec<FriendlyByteBuf, RemoveSpikePacket> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.DOUBLE, RemoveSpikePacket::x,
            ByteBufCodecs.DOUBLE, RemoveSpikePacket::y,
            ByteBufCodecs.DOUBLE, RemoveSpikePacket::z,
            RemoveSpikePacket::new
        );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}