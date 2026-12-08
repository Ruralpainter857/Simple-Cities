package net.purple_network.simplecities.Registries;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.market.block.MarketBlock;

import java.util.function.Supplier;

public class BlockRegistry {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(Simplecities.MOD_ID);


    public static final DeferredBlock<Block> ASPHALTE_BLOCK = registerBlock("asphalte", () ->
            new Block(BlockBehaviour.Properties.of().speedFactor(1.3F)));

    public static final DeferredBlock<MarketBlock> MARKET_BLOCK = registerBlock("market_block", () ->
            new MarketBlock(BlockBehaviour.Properties.of().speedFactor(1.3F)));

    // <-_-_-_-_-_-_-_--_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_-_->
    private static <T extends Block> DeferredBlock<T> registerBlock(String name, Supplier<T> block) {
        DeferredBlock<T> toReturn = BLOCKS.register(name, block);
        RegisterBlockItem(name, toReturn);
        return toReturn;
    }
    //Register Item Block
    private static <T extends Block> void RegisterBlockItem(String name, DeferredBlock<T> block) {
        ItemRegistry.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void register(IEventBus eventBus) {BLOCKS.register(eventBus);}
}

