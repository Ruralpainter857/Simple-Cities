package net.purple_network.simplecities.market;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public record Trade(UUID owner, ItemStack receive, ItemStack give) {

    public String getUUIDAsString(){
        return this.owner.toString();
    }

    public ItemStack receive() {return this.receive;}
    public ItemStack give() {return this.give;}

    public static final Codec<Trade> CODEC =
            RecordCodecBuilder.create(tradeInstance -> tradeInstance.group(
                    UUIDUtil.CODEC.fieldOf("uuid")
                            .forGetter(Trade::owner),
                    ItemStack.CODEC.fieldOf("receive")
                            .forGetter(Trade::receive),
                    ItemStack.CODEC.fieldOf("give")
                            .forGetter(Trade::give)
            ).apply(tradeInstance, Trade::new));

}
