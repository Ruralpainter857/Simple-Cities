package net.purple_network.simplecities.network.market_packet;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.market.Trade;

import java.util.HashMap;
import java.util.Map;

/** Requests a teleport from the guild GUI. Access is checked only on the server. */
public record OpenMarketPacket(BlockPos pos, Map<Trade, Integer> trades, boolean manage, String ownerName) implements CustomPacketPayload {

    public static final Type<OpenMarketPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(
                    Simplecities.MOD_ID, "open_market_gui"
            ));

    public static final StreamCodec<FriendlyByteBuf, OpenMarketPacket> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, OpenMarketPacket::pos,
                    ByteBufCodecs.map(
                            HashMap::new,
                            ByteBufCodecs.fromCodec(Trade.CODEC),
                            ByteBufCodecs.VAR_INT
                    ),
                    OpenMarketPacket::trades,
                    ByteBufCodecs.BOOL, OpenMarketPacket::manage,
                    ByteBufCodecs.STRING_UTF8, OpenMarketPacket::ownerName,
                    OpenMarketPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
