package net.purple_network.simplecities.network.guild_packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.purple_network.simplecities.cities.City;
import net.purple_network.simplecities.cities.CityQuest;

import java.util.List;

/**
 * Serveur -> client : etat d'une guilde.
 *
 * @param forceOpen vrai pour ouvrir la GUI (commande /g g, PNJ), faux pour un simple
 *                  rafraichissement : dans ce cas la GUI n'est mise a jour que si elle
 *                  est deja affichee, sinon le paquet est ignore. Sans cette distinction,
 *                  le depot d'un coequipier rouvrirait l'interface en pleine partie.
 */
public record OpenGuildViewPacket(
    City guild,
    boolean forceOpen,
    List<CityQuest> quests
) implements CustomPacketPayload {

    public OpenGuildViewPacket(City guild, boolean forceOpen) {
        this(guild, forceOpen, List.copyOf(CityQuest.ALL));
    }

    public static final Type<OpenGuildViewPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("ytermod", "open_guild_view"));
    public static final StreamCodec<FriendlyByteBuf, OpenGuildViewPacket> STREAM_CODEC =
        StreamCodec.composite(
                ByteBufCodecs.fromCodec(City.CODEC_FOR_GUI), OpenGuildViewPacket::guild,
                ByteBufCodecs.BOOL, OpenGuildViewPacket::forceOpen,
                CityQuest.STREAM_CODEC.apply(ByteBufCodecs.list()), OpenGuildViewPacket::quests,
                OpenGuildViewPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
