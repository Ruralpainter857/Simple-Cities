package net.purple_network.simplecities.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.FurnaceFuel;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;
import net.purple_network.simplecities.Registries.ItemRegistry;

import java.util.concurrent.CompletableFuture;

public class ModDataMapProvider extends DataMapProvider { // Juste ne TOUCHES PAS à la datagen, sinon ban
    protected ModDataMapProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider);
    }

    @Override
    protected void gather(HolderLookup.Provider provider) {
        this.builder(NeoForgeDataMaps.FURNACE_FUELS)
                .add(ItemRegistry.PENCIL.getId(), new FurnaceFuel(100), false);
    }
}

