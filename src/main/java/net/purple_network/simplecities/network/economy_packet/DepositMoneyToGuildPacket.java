package net.purple_network.simplecities.network.economy_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;

public record DepositMoneyToGuildPacket(int amount, String guildId, String reason) implements CustomPacketPayload {

    public static final Type<DepositMoneyToGuildPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Simplecities.MOD_ID, "deposit_money_to_guild"));

    public static final StreamCodec<FriendlyByteBuf, DepositMoneyToGuildPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, DepositMoneyToGuildPacket::amount,
                    ByteBufCodecs.stringUtf8(128), DepositMoneyToGuildPacket::guildId,
                    ByteBufCodecs.stringUtf8(256), DepositMoneyToGuildPacket::reason,
                    DepositMoneyToGuildPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
