package net.purple_network.simplecities.zones.claims;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.purple_network.simplecities.cities.City;
import net.purple_network.simplecities.cities.GuildManager;
import net.purple_network.simplecities.cities.GuildRank;
import net.purple_network.simplecities.cities.permissionStatus;
import net.purple_network.simplecities.zones.Zone;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Claim extends Zone {
    // A claim, that's like a zone, but its like, a claim

    private final List<GuildRank> ranksWhitelist;
    private final List<UUID> whitelist;
    private final City owner;
    private final ResourceKey<Level> level;

    public Claim(AABB aabb, String zoneId, City owner, ResourceKey<Level> level) {
        super(aabb, zoneId);

        this.ranksWhitelist = new ArrayList<>();
        this.whitelist = new ArrayList<>();
        this.owner = owner;
        this.level = level != null ? level : Level.OVERWORLD;
    }

    public Claim(AABB aabb, String zoneId, City owner) {
        this(aabb, zoneId, owner, Level.OVERWORLD);
    }

    public boolean hasPermission(UUID player, MinecraftServer server) {
        if (whitelist.contains(player)) {
            return true;
        }
        if (server == null) {
            return false;
        }
        City playerGuild = GuildManager.get(server).getGuildByPlayer(player);
        if (playerGuild == null) {
            return false;
        }
        GuildRank rank = playerGuild.getRank(player);
        if (rank == null) {
            return false;
        }
        return rank.getRankPerms().MayBreakBlocks().equals(permissionStatus.AUTHORIZED)
                || ranksWhitelist.contains(rank) || rank.isOwner();
    }

    public boolean isOwnedByGuild(City guild) {
        return this.owner == guild;
    }

    public City getOwner() {
        return this.owner;
    }

    public ResourceKey<Level> getLevel() {
        return this.level;
    }

    public ResourceKey<Level> getDimension() {
        return this.level;
    }

    public List<UUID> getWhitelist() {
        return this.whitelist;
    }

    public List<GuildRank> getRanksWhitelist() {
        return this.ranksWhitelist;
    }

    public void addToWhitelist(UUID player) {
        this.whitelist.add(player);
    }

    public void addRankToWhitelist(GuildRank rank) {
        ranksWhitelist.add(rank);
    }
}