package net.purple_network.simplecities.network.market_packet;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.market.Trade;

public record RemoveTradePacket(BlockPos pos, Trade trade) implements CustomPacketPayload {

    public static final Type<RemoveTradePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(
                    Simplecities.MOD_ID, "remove_trade"
            ));

    public static final StreamCodec<FriendlyByteBuf, RemoveTradePacket> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, RemoveTradePacket::pos,
                    ByteBufCodecs.fromCodec(Trade.CODEC), RemoveTradePacket::trade,
                    RemoveTradePacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
