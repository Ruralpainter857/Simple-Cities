package net.purple_network.simplecities.cities;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class GuildRank {

    private String rankName;
    private int position;
    private GuildPermissions rankPerms;
    private boolean isOwner;

    public GuildRank(String name, int position, GuildPermissions perms, boolean isOwner){
        this.position = position;
        this.rankName = name;
        this.rankPerms = perms;
        this.isOwner = isOwner;
    }
    public static final Codec<GuildRank> CODEC =
            RecordCodecBuilder.create(guildRankInstance -> guildRankInstance.group(
                    Codec.STRING.fieldOf("name")
                            .forGetter(GuildRank::getRankName),
                    Codec.INT.fieldOf("position")
                            .forGetter(GuildRank::getPosition),
                    GuildPermissions.CODEC.fieldOf("perms")
                            .forGetter(GuildRank::getRankPerms),
                    Codec.BOOL.fieldOf("isOwner")
                            .forGetter(GuildRank::isOwner)
                    ).apply(guildRankInstance, GuildRank::new)
            );

    public GuildPermissions getRankPerms() {
        return this.rankPerms;
    }

    public String getRankName() {
        return rankName;
    }

    public void setRankName(String rankName) {
        this.rankName = rankName;
    }

    public void setRankPerms(GuildPermissions rankPerms) {
        this.rankPerms = rankPerms; // NB: Préférer les méthodes de la classe GuildPermissions
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public boolean isOwner() {
        return this.isOwner;
    }

    public String name() {
        return this.rankName;
    }
}

