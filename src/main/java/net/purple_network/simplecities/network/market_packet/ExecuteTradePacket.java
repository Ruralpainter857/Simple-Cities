package net.purple_network.simplecities.network.market_packet;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.market.Trade;

public record ExecuteTradePacket(BlockPos pos, Trade trade, int amount) implements CustomPacketPayload {

    public static final Type<ExecuteTradePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(
                    Simplecities.MOD_ID, "execute_trade"
            ));

    public static final StreamCodec<FriendlyByteBuf, ExecuteTradePacket> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, ExecuteTradePacket::pos,
                    ByteBufCodecs.fromCodec(Trade.CODEC), ExecuteTradePacket::trade,
                    ByteBufCodecs.VAR_INT, ExecuteTradePacket::amount,
                    ExecuteTradePacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
