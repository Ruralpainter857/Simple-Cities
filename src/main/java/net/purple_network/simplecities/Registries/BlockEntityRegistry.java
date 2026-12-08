package net.purple_network.simplecities.Registries;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.market.block.MarketBlockEntity;

import java.util.function.Supplier;

public class BlockEntityRegistry {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Simplecities.MOD_ID);

    public static final Supplier<BlockEntityType<MarketBlockEntity>> MARKET_BLOCK =
            BLOCK_ENTITIES.register("market_block", () ->
                    BlockEntityType.Builder.of(MarketBlockEntity::new, BlockRegistry.MARKET_BLOCK.get())
                            .build(null)
            );
}

