package net.purple_network.simplecities.network.economy_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;
import java.util.UUID;

public record WithdrawMoneyFromGuildPacket(int amount, String guildId,String reason) implements CustomPacketPayload {

    public static final Type<WithdrawMoneyFromGuildPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "withdraw_money_to_guild"));

    public static final StreamCodec<FriendlyByteBuf, WithdrawMoneyFromGuildPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, WithdrawMoneyFromGuildPacket::amount,
                    ByteBufCodecs.stringUtf8(128), WithdrawMoneyFromGuildPacket::guildId,
                    ByteBufCodecs.stringUtf8(128), WithdrawMoneyFromGuildPacket::reason,
                    WithdrawMoneyFromGuildPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
