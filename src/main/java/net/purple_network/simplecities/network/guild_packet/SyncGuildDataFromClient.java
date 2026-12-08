package net.purple_network.simplecities.network.guild_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;

public record SyncGuildDataFromClient(String ancientName, String name, String tag, String discord, String form, boolean recruit, String color, String description) implements CustomPacketPayload {

    public static final Type<SyncGuildDataFromClient> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "sync_guild_data_from_client"));

    public static final StreamCodec<FriendlyByteBuf, SyncGuildDataFromClient> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncGuildDataFromClient decode(FriendlyByteBuf buf) {
            return new SyncGuildDataFromClient(
                    buf.readUtf(),
                    buf.readUtf(),
                    buf.readUtf(),
                    buf.readUtf(),
                    buf.readUtf(),
                    buf.readBoolean(),
                    buf.readUtf(),
                    buf.readUtf(512)
            );
        }

        @Override
        public void encode(FriendlyByteBuf buf, SyncGuildDataFromClient packet) {
            buf.writeUtf(packet.ancientName());
            buf.writeUtf(packet.name());
            buf.writeUtf(packet.tag());
            buf.writeUtf(packet.discord());
            buf.writeUtf(packet.form());
            buf.writeBoolean(packet.recruit());
            buf.writeUtf(packet.color());
            buf.writeUtf(packet.description(), 512);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}

