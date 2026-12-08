package net.purple_network.simplecities.network.guild_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;

/** Client only chooses a quest id; item validation and removal happen on the server. */
public record SubmitCityQuestPacket(String questId) implements CustomPacketPayload {
    public static final Type<SubmitCityQuestPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "submit_city_quest"));
    public static final StreamCodec<FriendlyByteBuf, SubmitCityQuestPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), SubmitCityQuestPacket::questId, SubmitCityQuestPacket::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
