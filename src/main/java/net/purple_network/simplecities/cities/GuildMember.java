package net.purple_network.simplecities.cities;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.UUID;

public class GuildMember {
    private final UUID playerId;
    private final String playerName;
    private GuildRank rank;

    public GuildMember(UUID playerId, String playerName, GuildRank rank) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.rank = rank;
    }
    public static GuildMember fromCodec(String playerId, String playerName, GuildRank rank) {
        return new GuildMember(UUID.fromString(playerId), playerName, rank);
    }

    public static final Codec<GuildMember> CODEC =
            RecordCodecBuilder.create(guildMemberInstance -> guildMemberInstance.group(
                    Codec.STRING.fieldOf("playerId")
                            .forGetter(GuildMember::playerIdAsString),
                    Codec.STRING.fieldOf("playerName")
                            .forGetter(GuildMember::playerName),
                    GuildRank.CODEC.fieldOf("rank")
                            .forGetter(GuildMember::rank)

                    )
                    .apply(guildMemberInstance, GuildMember::fromCodec)
            );

    public UUID playerId() {
        return this.playerId;
    }
    public String playerIdAsString() {
        return this.playerId.toString();
    }


    public String playerName() {
        return this.playerName;
    }

    public GuildRank rank() {
        return this.rank;
    }

    public void setRank(GuildRank rank) {
        this.rank = rank;
    }
}
