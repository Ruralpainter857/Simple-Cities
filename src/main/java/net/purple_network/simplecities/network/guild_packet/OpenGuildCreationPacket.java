package net.purple_network.simplecities.network.guild_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OpenGuildCreationPacket() implements CustomPacketPayload {

    public static final Type<OpenGuildCreationPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("ytermod", "open_guild_creation"));

    public static final StreamCodec<FriendlyByteBuf, OpenGuildCreationPacket> STREAM_CODEC =
        StreamCodec.unit(new OpenGuildCreationPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}