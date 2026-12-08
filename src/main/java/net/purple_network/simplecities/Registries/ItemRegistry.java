package net.purple_network.simplecities.Registries;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.purple_network.simplecities.Simplecities;

public class ItemRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Simplecities.MOD_ID);
    //>-------------------------------------------------------
    public static void register(IEventBus eventBus){
        ITEMS.register(eventBus);
    }

    public static final DeferredItem<Item> PENCIL = ITEMS.register("pencil", () -> new Item(
            new Item.Properties().durability(256)));
}

