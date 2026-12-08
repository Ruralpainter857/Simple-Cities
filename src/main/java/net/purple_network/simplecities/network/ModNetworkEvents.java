package net.purple_network.simplecities.network;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.purple_network.simplecities.ServerConfig;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.cities.*;
import net.purple_network.simplecities.gui.screens.MarketGui;
import net.purple_network.simplecities.network.economy_packet.DepositMoneyToGuildPacket;
import net.purple_network.simplecities.network.economy_packet.WithdrawMoneyFromGuildPacket;
import net.purple_network.simplecities.network.guild_packet.*;
import net.purple_network.simplecities.market.Trade;
import net.purple_network.simplecities.market.block.MarketBlockEntity;
import net.purple_network.simplecities.network.market_packet.CreateTradePacket;
import net.purple_network.simplecities.network.market_packet.ExecuteTradePacket;
import net.purple_network.simplecities.network.market_packet.OpenMarketPacket;
import net.purple_network.simplecities.network.market_packet.RemoveTradePacket;

import java.io.IOException;
import java.util.Objects;
import java.util.UUID;

@EventBusSubscriber(modid = Simplecities.MOD_ID)
public class ModNetworkEvents {

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1");

        // SERVER-SIDE --------------------------------------------------------------------------

        registrar.playToServer(
                CreateTradePacket.TYPE,
                CreateTradePacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    ServerPlayer player = (ServerPlayer) ctx.player();
                    if (player.level().getBlockEntity(packet.pos()) instanceof MarketBlockEntity market) {
                        if (!market.canAccessManager(player.getUUID())) {
                            return;
                        }
                        market.addTrade(packet.trade());
                        market.setChanged();
                    }
                })
        );
        registrar.playToServer(
                RemoveTradePacket.TYPE,
                RemoveTradePacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    ServerPlayer player = (ServerPlayer) ctx.player();
                    if (player.level().getBlockEntity(packet.pos()) instanceof MarketBlockEntity market) {
                        if (!market.canAccessManager(player.getUUID())) {
                            return;
                        }
                        if (market.removeTrade(packet.trade())) {
                            market.setChanged();
                        }
                    }
                })
        );
        registrar.playToServer(
                ExecuteTradePacket.TYPE,
                ExecuteTradePacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    ServerPlayer player = (ServerPlayer) ctx.player();
                    handleExecuteTrade(player, packet);
                })
        );

        registrar.playToServer(
                SaveGuildWarpPacket.TYPE,
                SaveGuildWarpPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    ServerPlayer player = (ServerPlayer) ctx.player();
                    if (!(player.level() instanceof ServerLevel level)) {
                        return;
                    }
                    GuildManager manager = GuildManager.get(level.getServer());
                    City guild = manager.getGuildByPlayer(player.getUUID());
                    if (guild == null) {
                        player.displayClientMessage(Component.literal("Tu n'as pas de guilde.")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }

                    if (!guild.hasPermission(player.getUUID(), GuildPermissions::MayActInTheNameOfTheGuild)) {
                        player.displayClientMessage(Component.literal("Vous n'avez pas les permissions requises pour faire cela!")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }

                    BlockPos pos = new BlockPos(packet.x(), packet.y(), packet.z());
                    if (!guild.hasClaim(pos.getX() >> 4, pos.getZ() >> 4, level.dimension())) {
                        player.displayClientMessage(Component.literal("Les warps additionnels doivent être placés dans un claim de la ville.")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }
                    BlockEntity blockEntity = level.getBlockEntity(pos);
                    /*if (!(blockEntity instanceof WarperBlockEntity warper) || !warper.isOwnedBy(guild.getGuildId())) {
                        player.displayClientMessage(Component.literal("Ce Warp n'appartient pas a ta guilde.")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }*/

                    String warpName = packet.name().trim();
                    if (warpName.isEmpty()) {
                        player.displayClientMessage(Component.literal("Le nom du Warp est vide.")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }

                    GuildRank warpRank;

                    warpRank = guild.getRankFromName(packet.rank());
                    if (warpRank == null) {
                        player.displayClientMessage(Component.literal("Rang de Warp invalide.")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }



                    guild.addOrUpdateWarp(new GuildWarp(pos, level.dimension(), warpRank, warpName));
                    manager.setDirty();
                    player.displayClientMessage(Component.literal("Warp enregistre.")
                            .withStyle(ChatFormatting.GREEN), false);
                }));
        registrar.playToServer(
                CreateGuildPacket.TYPE,
                CreateGuildPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    ServerPlayer player = (ServerPlayer) ctx.player();
                    if(player.level() instanceof ServerLevel level) {
                        GuildManager manager = GuildManager.get(level.getServer());
                        // Bug 8: Vérifier si le joueur est déjà dans une guilde
                        if (manager.getGuildByPlayer(player.getUUID()) != null) {
                            player.displayClientMessage(Component.literal("Vous êtes déjà dans une guilde!")
                                    .withStyle(ChatFormatting.RED), false);
                            return;
                        }
                        // Bug 7: Vérifier l'unicité du nom et du tag
                        boolean hasBannedWord = false;
                        for (String bw: ServerConfig.CONFIG.bannedWords.get()){
                            if (bw.contains(packet.name())){
                                player.displayClientMessage(Component.literal("Fréro tu peux pas prendre ce nom de guilde")
                                        .withStyle(ChatFormatting.RED), false);
                                return;
                            }
                        }

                        if (manager.getGuilds().stream().anyMatch(g -> g.getName().equalsIgnoreCase(packet.name()))) {
                            player.displayClientMessage(Component.literal("Ce nom de guilde est déjà utilisé!")
                                    .withStyle(ChatFormatting.RED), false);
                            return;
                        }
                        if (manager.getGuilds().stream().anyMatch(g -> g.getTag().equalsIgnoreCase(packet.tag()))) {
                            player.displayClientMessage(Component.literal("Ce tag de guilde est déjà utilisé!")
                                    .withStyle(ChatFormatting.RED), false);
                            return;
                        }
                        if(player.getInventory().countItem(GuildConfig.getRequiredItem()) >= GuildConfig.getRequiredAmount()){
                            try {
                                City created = manager.createGuild(level.getServer(), packet.name(), packet.tag(), player.getUUID(),
                                        player.getName().getString(), 0xFFFFFFFF);
                                created.setCityWarp(new GuildWarp(player.blockPosition(), level.dimension(), null, "Ville", true));
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                            // Bug 6: Corrigé off-by-one (<= -> <) et retrait correct du montant requis
                            int remaining = GuildConfig.getRequiredAmount();
                            for(int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++){
                                if (player.getInventory().getItem(i).getItem() == GuildConfig.getRequiredItem()){
                                    int toRemove = Math.min(remaining, player.getInventory().getItem(i).getCount());
                                    player.getInventory().removeItem(i, toRemove);
                                    remaining -= toRemove;
                                }
                            }
                            player.displayClientMessage(Component.literal("Votre guilde à été créé avec succès")
                                    .withStyle(ChatFormatting.GREEN), false);
                        } else {
                            player.displayClientMessage(Component.literal("Vous n'avez pas les objets requis!")
                                    .withStyle(ChatFormatting.RED), false);
                        }
                    }
                })
        );
        registrar.playToServer(
                SubmitCityQuestPacket.TYPE,
                SubmitCityQuestPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    ServerPlayer player = (ServerPlayer) ctx.player();
                    MinecraftServer server = player.getServer();
                    if (server == null) return;
                    City guild = GuildManager.get(server).getGuildByPlayer(player.getUUID());
                    CityQuest quest = CityQuest.byId(packet.questId());
                    if (guild == null || quest == null || guild.isQuestCompleted(quest.id())) return;
                    if (player.getInventory().countItem(quest.item()) < quest.amount()) {
                        player.displayClientMessage(Component.literal("Objets requis manquants pour cette quête.").withStyle(ChatFormatting.RED), false);
                        return;
                    }
                    int remaining = quest.amount();
                    for (int slot = 0; slot < player.getInventory().getContainerSize() && remaining > 0; slot++) {
                        if (player.getInventory().getItem(slot).is(quest.item())) {
                            int removed = Math.min(remaining, player.getInventory().getItem(slot).getCount());
                            player.getInventory().removeItem(slot, removed);
                            remaining -= removed;
                        }
                    }
                    if (remaining == 0 && guild.completeQuest(quest)) {
                        GuildManager.get(server).setDirty();
                        player.displayClientMessage(Component.literal("Quête terminée : +" + quest.claimReward() + " claim(s) disponible(s).").withStyle(ChatFormatting.GREEN), false);
                        GuildSync.refreshAll(server, guild);
                    }
                })
        );
        registrar.playToServer(
                TeleportGuildWarpPacket.TYPE,
                TeleportGuildWarpPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    ServerPlayer player = (ServerPlayer) ctx.player();
                    MinecraftServer server = player.getServer();
                    if (server == null) return;
                    City guild = GuildManager.get(server).getGuildByPlayer(player.getUUID());
                    if (guild == null) return;
                    GuildWarp warp = TeleportGuildWarpPacket.CITY_WARP.equals(packet.warpName())
                            ? guild.getCityWarp()
                            : guild.getWarps().stream().filter(w -> w.name().equalsIgnoreCase(packet.warpName())).findFirst().orElse(null);
                    if (warp == null || (!warp.isPublic() && (!guild.hasPermission(player.getUUID(), GuildPermissions::MayAccessPrivateWarps)
                            || !guild.canAccessRank(player.getUUID(), warp.rank())))) return;
                    ServerLevel destination = server.getLevel(warp.dimension());
                    if (destination != null) {
                        player.teleportTo(destination, warp.blockPos().getX() + .5, warp.blockPos().getY(), warp.blockPos().getZ() + .5,
                                player.getYRot(), player.getXRot());
                    }
                })
        );
        registrar.playToServer(
                GuildMemberActionPacket.TYPE,
                GuildMemberActionPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    ServerPlayer actor = (ServerPlayer) ctx.player();
                    GuildManager manager = GuildManager.get(Objects.requireNonNull(actor.getServer()));
                    City guild = manager.getGuildByPlayer(actor.getUUID());
                    if (guild == null) {
                        actor.displayClientMessage(Component.literal("Tu n'as pas de guilde!")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }

                    UUID targetId;
                    try {
                        targetId = UUID.fromString(packet.targetId());
                    } catch (IllegalArgumentException exception) {
                        actor.displayClientMessage(Component.literal("Membre invalide.")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }

                    if (!guild.isMember(targetId)) {
                        actor.displayClientMessage(Component.literal("Ce joueur n'est pas dans ta guilde.")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }
                    if (!guild.hasPermission(actor.getUUID(), GuildPermissions::MayManageMembers)) {
                        actor.displayClientMessage(Component.literal("Vous n'avez pas les permissions requises pour effectuer cette action!")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }
                    if (actor.getUUID().equals(targetId)) {
                        actor.displayClientMessage(Component.literal("Tu ne peux pas appliquer cette action sur toi-meme.")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }

                    GuildMember target = guild.getMember(targetId);
                    if (!guild.canModifyRank(actor.getUUID(), target.rank())) {
                        actor.displayClientMessage(Component.literal("Tu ne peux pas modifier ce membre.")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }

                    switch (packet.action()) {
                        case GuildMemberActionPacket.PROMOTE -> {
                            // On suit l'ordre reel des rangs : position + 1 echouait des qu'un
                            // rang intermediaire avait ete supprime.
                            GuildRank promoted = guild.getAdjacentRank(target.rank(), true);
                            if (promoted == null || promoted.isOwner() || !guild.canModifyRank(actor.getUUID(), promoted)) {
                                actor.displayClientMessage(Component.literal("Ce membre ne peut pas etre promu!")
                                        .withStyle(ChatFormatting.YELLOW), false);
                                break;
                            }
                            manager.setMemberRank(targetId, promoted);
                            actor.displayClientMessage(Component.literal(target.playerName() + " est maintenant " + promoted.name() + ".")
                                    .withStyle(ChatFormatting.GREEN), false);
                        }
                        case GuildMemberActionPacket.KICK -> {
                            ServerPlayer kicked = actor.getServer().getPlayerList().getPlayer(targetId);
                            manager.removePlayer(targetId, guild);
                            actor.displayClientMessage(Component.literal(target.playerName() + " a ete exclu de la guilde.")
                                    .withStyle(ChatFormatting.GREEN), false);
                            if (kicked != null) {
                                kicked.displayClientMessage(Component.literal("Vous avez ete exclu de la guilde "
                                        + guild.getName() + ".").withStyle(ChatFormatting.RED), false);
                            }
                        }
                        case GuildMemberActionPacket.DEMOTE -> {
                            GuildRank demoted = guild.getAdjacentRank(target.rank(), false);
                            if (demoted == null || demoted.isOwner()) {
                                actor.displayClientMessage(Component.literal("Ce membre est deja au rang minimum.")
                                        .withStyle(ChatFormatting.YELLOW), false);
                                break;
                            }
                            manager.setMemberRank(targetId, demoted);
                            actor.displayClientMessage(Component.literal(target.playerName() + " est maintenant " + demoted.name() + ".")
                                    .withStyle(ChatFormatting.GREEN), false);
                        }

                        default -> actor.displayClientMessage(Component.literal("Action inconnue.")
                                .withStyle(ChatFormatting.RED), false);
                    }
                    GuildSync.refreshAll(actor.getServer(), guild);
                })
        );

        registrar.playToServer(
                GuildRankActionPacket.TYPE,
                GuildRankActionPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    ServerPlayer player = (ServerPlayer) ctx.player();
                    MinecraftServer server = player.getServer();
                    if (server == null) {
                        return;
                    }
                    GuildManager manager = GuildManager.get(server);
                    City guild = manager.getGuildByPlayer(player.getUUID());
                    if (guild == null || !guild.hasPermission(player.getUUID(), GuildPermissions::MayManagePermissions)) {
                        /*PacketDistributor.sendToPlayer(player,
                                new SendNotificationToClient("error", "PERMISSION MANQUANTE", "Vous ne pouvez pas faire ça!"));
                        player.displayClientMessage(Component.literal("Vous n'avez pas les permissions requises pour faire ca.")
                                .withStyle(ChatFormatting.RED), false);*/
                        return;
                    }
                    GuildRank rank = guild.getRankFromName(packet.rankName());
                    if (rank == null || !guild.canModifyRank(player.getUUID(), rank)) {
                        /*PacketDistributor.sendToPlayer(player,
                                new SendNotificationToClient("error", "PERMISSION MANQUANTE", "Vous ne pouvez pas faire ça!"));
                        player.displayClientMessage(Component.literal("Vous ne pouvez pas modifier ce rang!")
                                .withStyle(ChatFormatting.RED), false);*/
                        return;
                    }

                    boolean moving = packet.action() == GuildRankActionPacket.MOVE_UP
                            || packet.action() == GuildRankActionPacket.MOVE_DOWN;
                    if (moving) {
                        // Un deplacement echange deux rangs : le voisin doit lui aussi etre
                        // sous l'autorite du joueur, sinon il pourrait faire passer un rang
                        // au-dessus du sien.
                        GuildRank neighbour = guild.getAdjacentRank(
                                rank, packet.action() == GuildRankActionPacket.MOVE_UP);
                        if (neighbour == null || !guild.canModifyRank(player.getUUID(), neighbour)) {
                            /*layer.displayClientMessage(Component.literal("Ce rang ne peut pas etre deplace plus loin.")
                                    .withStyle(ChatFormatting.YELLOW), false);
                            PacketDistributor.sendToPlayer(player,
                                    new SendNotificationToClient("error", "ERREUR", "Vous ne pouvez pas déplacer ce rang plus loin!"));*/
                            return;
                        }
                    }

                    boolean changed = switch (packet.action()) {
                        case GuildRankActionPacket.MOVE_UP -> guild.moveRank(rank.getRankName(), true);
                        case GuildRankActionPacket.MOVE_DOWN -> guild.moveRank(rank.getRankName(), false);
                        case GuildRankActionPacket.DELETE -> guild.deleteRank(rank.getRankName());
                        default -> false;
                    };
                    if (!changed) {
                        player.displayClientMessage(Component.literal("Action impossible sur ce rang.")
                                .withStyle(ChatFormatting.YELLOW), false);
                        /*PacketDistributor.sendToPlayer(player,
                                new SendNotificationToClient("error", "ERREUR", "Action impossible sur ce rang."));*/
                        return;
                    }
                    /*PacketDistributor.sendToPlayer(player,
                            new SendNotificationToClient("success", "GUILDE", "Vos modifications ont été enregistrés"));*/
                    manager.setDirty();
                    GuildSync.refreshAll(server, guild);
                })
        );

        registrar.playToServer(
                SyncGuildDataFromClient.TYPE,
                SyncGuildDataFromClient.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    MinecraftServer server = ctx.player().getServer();
                    if (server == null) {
                        return;
                    }

                    GuildManager manager = GuildManager.get(server);
                    City guild = manager.getGuildByPlayer(ctx.player().getUUID());
                    if (guild == null) {
                        return;
                    }
                    if (guild.hasPermission(ctx.player().getUUID(), GuildPermissions::MayManageGuild)) {
                        manager.editGuildInformations(server, guild, packet.name(), packet.tag(), packet.discord(), packet.form(), packet.recruit(), packet.color(), packet.description());
                        GuildSync.refreshAll(server, guild);
                    }
                })
        );
        registrar.playToServer(
                SyncGuildRankPacket.TYPE,
                SyncGuildRankPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    ServerPlayer player = (ServerPlayer) ctx.player();
                    GuildManager manager = GuildManager.get(Objects.requireNonNull(player.getServer()));
                    City guild = manager.getGuildByPlayer(player.getUUID());
                    if (guild == null || !guild.hasPermission(player.getUUID(), GuildPermissions::MayManagePermissions)) {
                        player.displayClientMessage(Component.literal("Vous n'avez pas les permissions requises pour faire ca.")
                                .withStyle(ChatFormatting.RED), false);

                        /*PacketDistributor.sendToPlayer(player,
                                new SendNotificationToClient("error", "PERMISSION MANQUANTE", "Demandez aux plus haut gradés de la guilde!"));*/
                        return;
                    }
                    if (packet.perms().size() != 7) {
                        player.displayClientMessage(Component.literal("Packet de permissions invalide.")
                                .withStyle(ChatFormatting.RED), false);
                        /*PacketDistributor.sendToPlayer(player,
                                new SendNotificationToClient("error", "ERROR", "Une erreur est survenue."));*/
                        return;
                    }

                    GuildRank rank = guild.getRankFromName(packet.rankName());
                    if (rank == null || !guild.canModifyRank(player.getUUID(), rank)) {
                        player.displayClientMessage(Component.literal("Vous ne pouvez pas faire ca!").withStyle(ChatFormatting.RED),
                                false);
                        /*PacketDistributor.sendToPlayer(player,
                                new SendNotificationToClient("error", "GUILDE", "Vous ne pouvez pas faire ca!"));*/
                        return;
                    }

                    rank.setRankPerms(new GuildPermissions(
                            toPermissionStatus(packet.perms().get(0)),
                            toPermissionStatus(packet.perms().get(1)),
                            toPermissionStatus(packet.perms().get(2)),
                            toPermissionStatus(packet.perms().get(3)),
                            toPermissionStatus(packet.perms().get(4)),
                            toPermissionStatus(packet.perms().get(5)),
                            toPermissionStatus(packet.perms().get(6))
                    ));
                    manager.setDirty();
                    player.displayClientMessage(Component.literal("Permissions du rang " + rank.getRankName()
                            + " enregistrees.").withStyle(ChatFormatting.GREEN), true);
                    /*PacketDistributor.sendToPlayer(player,
                            new SendNotificationToClient("success", "GUILDE", "Vos modifications ont été enregistrés"));*/
                    GuildSync.refreshAll(player.getServer(), guild);
                })
        );
        registrar.playToServer(NewRankPacket.TYPE,
                NewRankPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    ServerPlayer player = (ServerPlayer) ctx.player();
                    GuildManager manager = GuildManager.get(Objects.requireNonNull(player.getServer()));
                    City guild = manager.getGuildByPlayer(player.getUUID());
                    if (guild == null || !guild.hasPermission(player.getUUID(), GuildPermissions::MayManagePermissions)) {
                        player.displayClientMessage(Component.literal("Vous n'avez pas les permissions requises pour faire ca.")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }

                    String rankName = packet.rankName().trim();
                    if (rankName.isEmpty() || guild.getRankFromName(rankName) != null) {
                        player.displayClientMessage(Component.literal("Nom de rang invalide.")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }

                    int newPosition = guild.getGuildRanks().stream()
                            .filter(rank -> !rank.isOwner())
                            .mapToInt(GuildRank::getPosition)
                            .max()
                            .orElse(-1) + 1;
                    guild.addRank(new GuildRank(rankName, newPosition, new GuildPermissions(), false));
                    guild.normalizeRankPositions();
                    manager.setDirty();
                    GuildSync.refreshAll(player.getServer(), guild);
                }));

        registrar.playToServer(
                DepositMoneyToGuildPacket.TYPE,
                DepositMoneyToGuildPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    MinecraftServer server = ctx.player().getServer();
                    if (server == null) return;
                    ServerPlayer deposer = (ServerPlayer) ctx.player();
                    int amount = packet.amount();
                    // Bug 19: Vérifier les montants négatifs
                    if (amount <= 0) return;
                    GuildManager manager = GuildManager.get(server);
                    City guild = parseGuild(manager, packet.guildId());
                    if (guild == null) return;
                    // Deposer, c'est donner : il suffit d'appartenir a la guilde visee.
                    if (!guild.isMember(deposer.getUUID())) {
                        deposer.displayClientMessage(Component.literal("Vous n'etes pas membre de cette guilde!")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }
                    if (0 < amount){
                        deposer.displayClientMessage(Component.literal("Vous n'avez pas assez d'argent!")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }
                    if (!guild.addMoneyToBank(amount, deposer.getGameProfile().getName(), packet.reason())) {
                        return;
                    }
                    //deposer.setData(ModAttachments.PLAYER_BALANCE, deposer.getData(ModAttachments.PLAYER_BALANCE) - amount);
                    /*deposer.displayClientMessage(Component.literal("Vous avez depose " + amount + " Or dans la banque de guilde.")
                            .withStyle(ChatFormatting.GREEN), false);*/
                    manager.setDirty();
                    GuildSync.refreshAll(server, guild);
                })
        );
        registrar.playToServer(
                AskForGuiPacket.TYPE,
                AskForGuiPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    GuildManager manager = GuildManager.get(ctx.player().getServer());
                    City city = manager.getGuildByPlayer(ctx.player().getUUID());
                    if (city == null){
                        ctx.player().displayClientMessage(Component.literal("Vous n'avez pas de ville!")
                                        .withStyle(ChatFormatting.RED), false);
                        return;
                    }
                    PacketDistributor.sendToPlayer(
                            Objects.requireNonNull(Objects.requireNonNull(ctx.player().getServer()).getPlayerList()
                                    .getPlayer(ctx.player().getUUID())),
                            new OpenGuildViewPacket(city, true));

                })
        );
        registrar.playToServer(
                WithdrawMoneyFromGuildPacket.TYPE,
                WithdrawMoneyFromGuildPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    MinecraftServer server = ctx.player().getServer();
                    if (server == null) return;
                    ServerPlayer withdrawer = (ServerPlayer) ctx.player();
                    int amount = packet.amount();
                    if (amount <= 0) return;
                    GuildManager manager = GuildManager.get(server);
                    City guild = parseGuild(manager, packet.guildId());
                    if (guild == null) return;
                    City withrawerGuild = manager.getGuildByPlayer(withdrawer.getUUID());
                    if (guild != withrawerGuild){
                        withdrawer.displayClientMessage(Component.literal("Vous ne pouvez pas faire ça!")
                                .withStyle(ChatFormatting.RED), false);
                        return;
                    }
                    if (guild.withdrawMoneyFromBank(amount, withdrawer.getGameProfile().getName(), packet.reason())) {
                        withdrawer.displayClientMessage(Component.literal("Vous avez retiré " + amount + " AST. de la banque de guilde.")
                                .withStyle(ChatFormatting.YELLOW), false);
                        //withdrawer.setData(ModAttachments.PLAYER_BALANCE, withdrawer.getData(ModAttachments.PLAYER_BALANCE) + amount);
                        manager.setDirty();
                        GuildSync.refreshAll(server, guild);
                    } else {
                        withdrawer.displayClientMessage(Component.literal("Il n'y a pas assez d'argent dans la banque de guilde!")
                                .withStyle(ChatFormatting.RED), false);
                    }
                })
        );

        // CLIENT-SIDE------------------------------------------------------------------------------------------


        registrar.playToClient(
                OpenGuildCreationPacket.TYPE,
                OpenGuildCreationPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    ClientPacketHandlers.openGuildCreation(ctx);
                })
        );
        registrar.playToClient(
                OpenMarketPacket.TYPE,
                OpenMarketPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    Minecraft.getInstance().setScreen(new MarketGui(packet.pos(), packet.trades(), packet.manage(), packet.ownerName()));
                    //System.out.println("FLAG CLIENT");
                })
        );
        registrar.playToClient(
                OpenWarperGuiPacket.TYPE,
                OpenWarperGuiPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> {
                    ClientPacketHandlers.openWarperGui(ctx.player(), packet);
                })
        );
        registrar.playToClient(
                OpenGuildViewPacket.TYPE,
                OpenGuildViewPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> ClientPacketHandlers.openGuildView(ctx.player(), packet))
        );
        registrar.playToClient(
                RenderRingPacket.TYPE,
                RenderRingPacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> ClientPacketHandlers.handleRenderSpike(packet))
        );

        registrar.playToClient(
                RemoveSpikePacket.TYPE,
                RemoveSpikePacket.STREAM_CODEC,
                (packet, ctx) -> ctx.enqueueWork(() -> ClientPacketHandlers.handleRemoveSpike(packet))
        );

    }
    /**
     * Une case a cocher n'a que deux etats : cochee autorise, decochee interdit.
     * Renvoyer UNSET pour une case decochee faisait heriter la permission du rang par
     * defaut, et le refus n'avait donc aucun effet visible.
     */
    private static permissionStatus toPermissionStatus(boolean enabled) {
        return enabled ? permissionStatus.AUTHORIZED : permissionStatus.BLOCK;
    }

    /** Lit un identifiant de guilde envoye par le client sans faire planter le handler. */
    private static City parseGuild(GuildManager manager, String rawGuildId) {
        try {
            return manager.getGuild(UUID.fromString(rawGuildId));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static void handleExecuteTrade(ServerPlayer player, ExecuteTradePacket packet) {
        int times = packet.amount();
        if (times <= 0) {
            player.displayClientMessage(Component.translatable("gui.simplecities.market.msg.invalid_amount").withStyle(ChatFormatting.RED), false);
            return;
        }

        if (!(player.level().getBlockEntity(packet.pos()) instanceof MarketBlockEntity market)) {
            player.displayClientMessage(Component.translatable("gui.simplecities.market.msg.not_found").withStyle(ChatFormatting.RED), false);
            return;
        }

        Trade matchedTrade = market.getAllTrades().stream()
                .filter(t -> MarketBlockEntity.tradesMatch(t, packet.trade()))
                .findFirst()
                .orElse(null);
        if (matchedTrade == null) {
            player.displayClientMessage(Component.translatable("gui.simplecities.market.msg.trade_missing").withStyle(ChatFormatting.RED), false);
            return;
        }

        if (!(player.level().getBlockEntity(packet.pos().below()) instanceof BaseContainerBlockEntity container)) {
            player.displayClientMessage(Component.translatable("gui.simplecities.market.msg.no_container").withStyle(ChatFormatting.RED), false);
            return;
        }

        ItemStack playerGives = matchedTrade.receive();
        ItemStack playerReceives = matchedTrade.give();
        int totalFromPlayer = playerGives.getCount() * times;
        int totalFromContainer = playerReceives.getCount() * times;

        Container playerInv = player.getInventory();
        int playerSlots = player.getInventory().items.size();
        int containerSlots = container.getContainerSize();

        if (countMatchingItems(playerInv, playerSlots, playerGives) < totalFromPlayer) {
            player.displayClientMessage(Component.translatable("gui.simplecities.market.msg.not_enough_items").withStyle(ChatFormatting.RED), false);
            return;
        }
        if (countMatchingItems(container, containerSlots, playerReceives) < totalFromContainer) {
            player.displayClientMessage(Component.translatable("gui.simplecities.market.msg.not_enough_stock").withStyle(ChatFormatting.RED), false);
            return;
        }
        if (!canFitItems(container, containerSlots, playerGives, totalFromPlayer)) {
            player.displayClientMessage(Component.translatable("gui.simplecities.market.msg.container_full").withStyle(ChatFormatting.RED), false);
            return;
        }
        if (!canFitItems(playerInv, playerSlots, playerReceives, totalFromContainer)) {
            player.displayClientMessage(Component.translatable("gui.simplecities.market.msg.inventory_full").withStyle(ChatFormatting.RED), false);
            return;
        }

        removeItems(playerInv, playerSlots, playerGives, totalFromPlayer);
        addItems(container, containerSlots, playerGives, totalFromPlayer);
        removeItems(container, containerSlots, playerReceives, totalFromContainer);
        addItems(playerInv, playerSlots, playerReceives, totalFromContainer);

        container.setChanged();
        player.inventoryMenu.broadcastChanges();
        player.displayClientMessage(Component.translatable("gui.simplecities.market.msg.success").withStyle(ChatFormatting.GREEN), false);
    }

    private static int countMatchingItems(Container container, int slotCount, ItemStack template) {
        int total = 0;
        for (int i = 0; i < slotCount; i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, template)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static boolean canFitItems(Container container, int slotCount, ItemStack template, int amount) {
        int remaining = amount;
        int maxStack = Math.min(container.getMaxStackSize(), template.getMaxStackSize());
        for (int i = 0; i < slotCount && remaining > 0; i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                remaining -= maxStack;
            } else if (ItemStack.isSameItemSameComponents(stack, template) && stack.getCount() < maxStack) {
                remaining -= (maxStack - stack.getCount());
            }
        }
        return remaining <= 0;
    }

    private static void removeItems(Container container, int slotCount, ItemStack template, int amount) {
        int remaining = amount;
        for (int i = 0; i < slotCount && remaining > 0; i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, template)) {
                int toRemove = Math.min(remaining, stack.getCount());
                stack.shrink(toRemove);
                if (stack.isEmpty()) {
                    container.setItem(i, ItemStack.EMPTY);
                }
                remaining -= toRemove;
            }
        }
    }

    private static void addItems(Container container, int slotCount, ItemStack template, int amount) {
        int remaining = amount;
        int maxStack = Math.min(container.getMaxStackSize(), template.getMaxStackSize());
        for (int i = 0; i < slotCount && remaining > 0; i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, template) && stack.getCount() < maxStack) {
                int toAdd = Math.min(remaining, maxStack - stack.getCount());
                stack.grow(toAdd);
                remaining -= toAdd;
            }
        }
        for (int i = 0; i < slotCount && remaining > 0; i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                int toAdd = Math.min(remaining, maxStack);
                ItemStack newStack = template.copyWithCount(toAdd);
                container.setItem(i, newStack);
                remaining -= toAdd;
            }
        }
    }
}
