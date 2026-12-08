package net.purple_network.simplecities.zones.regions;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class RegionsSavedData extends SavedData {
    public static final String DATA_NAME = "simplecities_regions";

    private final List<Region> regions = new ArrayList<>();

    public RegionsSavedData() {
        super();
    }

    public static RegionsSavedData get(MinecraftServer server) {
        return server.overworld()
                .getDataStorage()
                .computeIfAbsent(
                        new Factory<>(RegionsSavedData::new, RegionsSavedData::load),
                        DATA_NAME
                );
    }

    public static RegionsSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        RegionsSavedData data = new RegionsSavedData();
        ListTag list = tag.getList("regions", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag regionTag = list.getCompound(i);
            Region region = Region.fromNbt(regionTag);
            if (region != null) {
                data.regions.add(region);
            }
        }
        return data;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        ListTag list = new ListTag();
        for (Region region : regions) {
            list.add(region.toNbt());
        }
        tag.put("regions", list);
        return tag;
    }

    public List<Region> getRegions() {
        return regions;
    }

    public void addRegion(Region region) {
        if (!this.regions.contains(region)) {
            this.regions.add(region);
            setDirty();
        }
    }

    public void removeRegion(Region region) {
        if (this.regions.remove(region)) {
            setDirty();
        }
    }

    public void removeRegionById(String id) {
        if (this.regions.removeIf(r -> r.getZoneId().equals(id))) {
            setDirty();
        }
    }
}
