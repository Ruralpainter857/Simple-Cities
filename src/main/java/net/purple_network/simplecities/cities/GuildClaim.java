package net.purple_network.simplecities.cities;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record GuildClaim(
        int chunkX,
        int chunkZ,
        ResourceKey<Level> dimension,
        BlockPos spikePos,       // position du spike qui génère ce claim
        long claimTime           // tick auquel le claim sera actif
) {
    public boolean isActive(long currentTick) {
        return currentTick >= claimTime;
    }
}