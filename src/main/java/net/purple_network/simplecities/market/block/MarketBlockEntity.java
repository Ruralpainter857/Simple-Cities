package net.purple_network.simplecities.market.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.purple_network.simplecities.Registries.BlockEntityRegistry;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.market.Trade;

import java.util.*;

public class MarketBlockEntity extends BlockEntity {

    private UUID owner;
    private String ownerName;
    private ArrayList<Trade> trades;
    private final ArrayList<UUID> staffList;

    public MarketBlockEntity(BlockPos pos, BlockState blockState) {
        super(BlockEntityRegistry.MARKET_BLOCK.get(), pos, blockState);
        this.trades = new ArrayList<>();
        this.staffList = new ArrayList<>();
    }

    public String getOwnerName(){
        return this.ownerName;
    }

    public void addTrade(Trade trade){this.trades.add(trade);}
    public boolean removeTrade(Trade target) {
        return this.trades.removeIf(t -> tradesMatch(t, target));
    }

    public static boolean tradesMatch(Trade a, Trade b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        return Objects.equals(a.owner(), b.owner())
                && a.receive().getCount() == b.receive().getCount()
                && a.give().getCount() == b.give().getCount()
                && ItemStack.isSameItemSameComponents(a.receive(), b.receive())
                && ItemStack.isSameItemSameComponents(a.give(), b.give());
    }
    public List<Trade> getAllTrades(){return this.trades;}

    public UUID getOwner() {return this.owner;}
    public void setOwner(Player owner) {
        this.owner = owner.getUUID();
        this.ownerName = owner.getName().getString();
    }
    public boolean canAccessManager(UUID uuid){
        return true; //staffList.contains(uuid) || this.owner.equals(uuid);
    }
    public void addStaff(UUID staff){
        this.staffList.add(staff);
    }

    public Map<Trade, Integer> possibleTrades(boolean hasAccess) {
        assert this.level != null;
        BlockEntity entity = this.level.getBlockEntity(this.getBlockPos().below());
        Map<Trade, Integer> validatedTrades = new HashMap<>();
        if (entity == null) return validatedTrades;
        if (entity instanceof BaseContainerBlockEntity container){
                Map<Item, Integer> items = new HashMap<>();
            for (int i = 0; i < container.getContainerSize(); i++){
                ItemStack stack = container.getItem(i);
                items.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
            for (Trade trade : this.trades){
                int available = items.getOrDefault(trade.give().getItem(), 0);
                int required = Math.max(1, trade.give().getCount());
                int possible = available / required;
                if (possible == 0 && !hasAccess) continue;
                validatedTrades.put(trade, possible);
            }
        }
        return validatedTrades;
    }
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);

        // Owner : UUID natif NBT, on ne l'écrit que s'il existe
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }

        // Nom de l'owner : String simple
        if (ownerName != null) {
            tag.putString("OwnerName", ownerName);
        }

        // Trades : via le codec du record
        Trade.CODEC.listOf().encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), trades)
                .resultOrPartial(Simplecities.LOGGER::error)
                .ifPresent(encoded -> tag.put("Trades", encoded));

        // Staff : liste d'UUID via le codec de Minecraft
        UUIDUtil.CODEC.listOf().encodeStart(NbtOps.INSTANCE, staffList)
                .resultOrPartial(Simplecities.LOGGER::error)
                .ifPresent(encoded -> tag.put("Staff", encoded));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.contains("OwnerName") ? tag.getString("OwnerName") : null;

        trades = new ArrayList<>();
        if (tag.contains("Trades")) {
            Trade.CODEC.listOf().parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("Trades"))
                    .resultOrPartial(Simplecities.LOGGER::error)
                    .ifPresent(list -> trades = new ArrayList<>(list));
        }

        // staffList est final : on vide et on remplit, on ne le réassigne pas
        staffList.clear();
        if (tag.contains("Staff")) {
            UUIDUtil.CODEC.listOf().parse(NbtOps.INSTANCE, tag.get("Staff"))
                    .resultOrPartial(Simplecities.LOGGER::error)
                    .ifPresent(staffList::addAll);
        }
    }
}