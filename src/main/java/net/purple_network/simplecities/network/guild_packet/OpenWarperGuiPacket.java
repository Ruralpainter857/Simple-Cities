package net.purple_network.simplecities.network.guild_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;

import java.util.List;

public record OpenWarperGuiPacket(int x, int y, int z, List<String> ranknames) implements CustomPacketPayload {
    public static final Type<OpenWarperGuiPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "open_warper_gui"));

    public static final StreamCodec<FriendlyByteBuf, OpenWarperGuiPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, OpenWarperGuiPacket::x,
                    ByteBufCodecs.INT, OpenWarperGuiPacket::y,
                    ByteBufCodecs.INT, OpenWarperGuiPacket::z,
                    ByteBufCodecs.stringUtf8(30).apply(ByteBufCodecs.list()), OpenWarperGuiPacket::ranknames,
                    OpenWarperGuiPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
