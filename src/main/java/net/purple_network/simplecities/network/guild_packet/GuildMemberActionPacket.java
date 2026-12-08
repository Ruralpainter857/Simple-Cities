package net.purple_network.simplecities.network.guild_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;

public record GuildMemberActionPacket(String targetId, int action) implements CustomPacketPayload {
    public static final int PROMOTE = 0;
    public static final int DEMOTE = 1;
    public static final int KICK = 2;

    public static final Type<GuildMemberActionPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "guild_member_action"));

    public static final StreamCodec<FriendlyByteBuf, GuildMemberActionPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.stringUtf8(36), GuildMemberActionPacket::targetId,
                    ByteBufCodecs.INT, GuildMemberActionPacket::action,
                    GuildMemberActionPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
