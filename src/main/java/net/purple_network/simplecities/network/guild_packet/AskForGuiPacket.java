package net.purple_network.simplecities.network.guild_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;

/** Requests a teleport from the guild GUI. Access is checked only on the server. */
public record AskForGuiPacket(String guiName) implements CustomPacketPayload {
    public static final String CITY_WARP = "__city__";
    public static final Type<AskForGuiPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "ask_for_gui"));
    public static final StreamCodec<FriendlyByteBuf, AskForGuiPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), AskForGuiPacket::guiName, AskForGuiPacket::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
