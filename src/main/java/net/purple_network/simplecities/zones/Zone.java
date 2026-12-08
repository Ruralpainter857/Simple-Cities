package net.purple_network.simplecities.zones;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public abstract class Zone {
    public final BlockPos pos1;
    public final BlockPos pos2;
    public final String zoneId;
    public final AABB zone;

    public Zone(AABB aabb, String zoneId){
        this.pos1 = getPosFromVec3(aabb.getMinPosition());
        this.pos2 = getPosFromVec3(aabb.getMaxPosition());
        this.zoneId = zoneId;
        this.zone = aabb;
    }

    public void onTick(ServerLevel level){}

    public List<Player> getPlayersInZone(ServerLevel level){
        return level.getEntitiesOfClass(
                Player.class,
                this.zone);
    }
    public List<LivingEntity> getEntitiesInZone(ServerLevel level){
        return level.getEntitiesOfClass(
                LivingEntity.class,
                this.zone);
    }

    public String getZoneId() {
        return zoneId;
    }

    public BlockPos getPos1() {
        return this.pos1;
    }

    public BlockPos getPos2() {
        return pos2;
    }

    public AABB getZone() {
        return zone;
    }

    public boolean isPlayerInZone(ServerLevel level, Player player){
        for (LivingEntity entity : this.getEntitiesInZone(level)){
            if (entity.getUUID() == player.getUUID()) return true;
        }
        return false;
    }

    private BlockPos getPosFromVec3(Vec3 vec3) {
        return  new BlockPos((int) vec3.x(), (int) vec3.y(), (int) vec3.z());
    }
}
