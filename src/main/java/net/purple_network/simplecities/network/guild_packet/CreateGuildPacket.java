package net.purple_network.simplecities.network.guild_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;

public record CreateGuildPacket(String name, String tag) implements CustomPacketPayload {

    public static final Type<CreateGuildPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "create_guild"));

    public static final StreamCodec<FriendlyByteBuf, CreateGuildPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, CreateGuildPacket::name,
                    ByteBufCodecs.STRING_UTF8, CreateGuildPacket::tag,
                    CreateGuildPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
