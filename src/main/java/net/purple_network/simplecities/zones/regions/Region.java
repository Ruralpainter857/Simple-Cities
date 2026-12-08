package net.purple_network.simplecities.zones.regions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.purple_network.simplecities.zones.Zone;
import net.purple_network.simplecities.zones.ZoneType;

import java.util.List;
import java.util.function.Consumer;

public class Region extends Zone {
    // Une région, c'est genre une zone mais comme Zone c'est une abstract class, bah c'est pas vrm une zone
    // Et du coup la région elle sert à appliquer des effets sur les entités dedans
    // Et ce qu'on fait c'est défini par le Consumer (je les ai mis dans RegionsConsumers) :p
    private final Consumer<List<LivingEntity>> consumer;
    private final ZoneType type;
    private final ResourceKey<Level> dimension;

    public Region(AABB region, String id, ZoneType type, Consumer<List<LivingEntity>> consumer, ResourceKey<Level> dimension) {
        super(region, id);
        this.type = type != null ? type : ZoneType.ANTIGRAV;
        this.consumer = consumer != null ? consumer : RegionsConsumers.getConsumer(this.type);
        this.dimension = dimension != null ? dimension : Level.OVERWORLD;
    }

    public Region(AABB region, String id, Consumer<List<LivingEntity>> consumer) {
        this(region, id, ZoneType.ANTIGRAV, consumer, Level.OVERWORLD);
    }

    public Region(Vec3 pos1, Vec3 pos2, String id, Consumer<List<LivingEntity>> consumer) {
        this(new AABB(pos1, pos2), id, ZoneType.ANTIGRAV, consumer, Level.OVERWORLD);
    }

    public Region(BlockPos pos1, BlockPos pos2, String id, Consumer<List<LivingEntity>> consumer) {
        this(AABB.encapsulatingFullBlocks(pos1, pos2), id, ZoneType.ANTIGRAV, consumer, Level.OVERWORLD);
    }

    public Region(BlockPos pos1, BlockPos pos2, String id, Consumer<List<LivingEntity>> consumer, ResourceKey<Level> dimension) {
        this(AABB.encapsulatingFullBlocks(pos1, pos2), id, ZoneType.ANTIGRAV, consumer, dimension);
    }

    @Override
    public void onTick(ServerLevel level) {
        if (this.dimension != null && !this.dimension.equals(level.dimension())) {
            return;
        }
        if (this.consumer != null) {
            this.consumer.accept(this.getEntitiesInZone(level));
        }
    }

    public ZoneType getType() {
        return this.type;
    }

    public ResourceKey<Level> getDimension() {
        return this.dimension;
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", this.getZoneId());
        tag.putString("type", this.type.name());
        tag.putString("dimension", this.dimension.location().toString());
        tag.putDouble("minX", this.getZone().minX);
        tag.putDouble("minY", this.getZone().minY);
        tag.putDouble("minZ", this.getZone().minZ);
        tag.putDouble("maxX", this.getZone().maxX);
        tag.putDouble("maxY", this.getZone().maxY);
        tag.putDouble("maxZ", this.getZone().maxZ);
        return tag;
    }

    public static Region fromNbt(CompoundTag tag) {
        String id = tag.getString("id");
        ZoneType type = ZoneType.ANTIGRAV;
        if (tag.contains("type")) {
            try {
                type = ZoneType.valueOf(tag.getString("type"));
            } catch (IllegalArgumentException ignored) {}
        }
        ResourceKey<Level> dim = Level.OVERWORLD;
        if (tag.contains("dimension")) {
            dim = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("dimension")));
        }
        AABB aabb = new AABB(
                tag.getDouble("minX"), tag.getDouble("minY"), tag.getDouble("minZ"),
                tag.getDouble("maxX"), tag.getDouble("maxY"), tag.getDouble("maxZ")
        );
        return new Region(aabb, id, type, RegionsConsumers.getConsumer(type), dim);
    }
}
