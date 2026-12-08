package net.purple_network.simplecities.market.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import net.purple_network.simplecities.market.Trade;
import net.purple_network.simplecities.network.market_packet.OpenMarketPacket;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public class MarketBlock extends Block implements EntityBlock {

    public MarketBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        openGui(player, pos, level);
        return InteractionResult.SUCCESS;
    }
    @Override
    protected ItemInteractionResult useItemOn(ItemStack p_316304_, BlockState p_316362_, Level p_316459_, BlockPos p_316366_, Player p_316132_, InteractionHand p_316595_, BlockHitResult p_316140_) {
        if (p_316459_.isClientSide) return ItemInteractionResult.SUCCESS;
        openGui(p_316132_, p_316366_, p_316459_);
        return ItemInteractionResult.SUCCESS;
    }

    private void openGui(Player player, BlockPos pos, Level level){
        if (level.getBlockEntity(pos) instanceof MarketBlockEntity market){

            PacketDistributor.sendToPlayer(
                    player.getServer().getPlayerList().getPlayer(player.getUUID()),
                    new OpenMarketPacket(pos, market.possibleTrades(market.canAccessManager(player.getUUID())),
                            market.canAccessManager(player.getUUID()), market.getOwnerName()
                    )
            );
        }
    }
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @javax.annotation.Nullable LivingEntity placer, ItemStack stack){
        if (level.getBlockEntity(pos) instanceof MarketBlockEntity market && placer instanceof Player player){
            market.setOwner(player);
        }
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new MarketBlockEntity(blockPos, blockState);
    }
}