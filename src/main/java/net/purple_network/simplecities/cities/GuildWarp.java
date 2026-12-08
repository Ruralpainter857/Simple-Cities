package net.purple_network.simplecities.cities;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record GuildWarp(BlockPos blockPos, ResourceKey<Level> dimension, GuildRank rank, String name, boolean isPublic) {
    public GuildWarp(BlockPos blockPos, ResourceKey<Level> dimension, GuildRank rank, String name) {
        this(blockPos, dimension, rank, name, false);
    }
    public String getName(){
        return this.name;
    }
    public BlockPos getPos(){
        return this.blockPos;
    }
    public ResourceKey<Level> getDimension() {
        return dimension;
    }

    public GuildRank getRank() {
        return rank;
    }
}
