package net.purple_network.simplecities.Registries;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.purple_network.simplecities.Simplecities;

import java.util.function.Supplier;

public class CreativeTabRegistry {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TAB =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Simplecities.MOD_ID);
    public static final Supplier<CreativeModeTab> SIMPLE_CITIES = CREATIVE_MODE_TAB.register("scities_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ItemRegistry.PENCIL.get()))
                    .title(Component.translatable("creativetab.scities.tab"))
                    .displayItems((itemDisplayParameters, output) -> {
                        output.accept(ItemRegistry.PENCIL.get());
                        output.accept(BlockRegistry.ASPHALTE_BLOCK.get());
                        output.accept(BlockRegistry.MARKET_BLOCK.get());

                    }).build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TAB.register(eventBus);
    }
}