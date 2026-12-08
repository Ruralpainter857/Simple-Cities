package net.purple_network.simplecities.Registries;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.cities.*;
import net.purple_network.simplecities.network.guild_packet.OpenGuildCreationPacket;
import net.purple_network.simplecities.network.guild_packet.OpenGuildViewPacket;

@EventBusSubscriber(modid = Simplecities.MOD_ID)
public class ModCommands {




    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event){
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("city")
                .then(Commands.literal("create")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            // Ouvrir la GUI via packet
                            PacketDistributor.sendToPlayer(player, new OpenGuildCreationPacket());
                            return 1;
                        })
                ).then(Commands.literal("invite")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer source = ctx.getSource().getPlayerOrException();
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    GuildManager manager = GuildManager.get(ctx.getSource().getServer());

                                    City guild = manager.getGuildByPlayer(source.getUUID());
                                    if (guild == null) {
                                        source.displayClientMessage(
                                                Component.literal("Créé une ville pour inviter des membres!")
                                                        .withStyle(ChatFormatting.RED), false
                                        );
                                        return 0;
                                    }

                                    GuildRank rank = guild.getRank(source.getUUID());
                                    if (!(rank.getRankPerms().MayManageMembers().equals(permissionStatus.AUTHORIZED)
                                            && guild.getDefaultGuildRank().getRankPerms().MayManageMembers().equals(permissionStatus.AUTHORIZED)
                                            || rank.isOwner())
                                            || rank.getRankPerms().MayManageMembers().equals(permissionStatus.BLOCK)) {
                                        source.displayClientMessage(
                                                Component.literal("Tu n'as pas les permissions de faire ça!")
                                                        .withStyle(ChatFormatting.RED), false
                                        );
                                        return 0;
                                    }

                                    if (target.getUUID().equals(source.getUUID())) {
                                        source.displayClientMessage(
                                                Component.literal("Tu... tu ne peux pas t'inviter toi-même!")
                                                        .withStyle(ChatFormatting.LIGHT_PURPLE), false
                                        );
                                        return 0;
                                    }

                                    manager.invitePlayer(target.getUUID(), guild.getGuildId());
                                    target.displayClientMessage(
                                            Component.literal("Tu as été invité dans la ville " + guild.getName())
                                                    .withStyle(ChatFormatting.GREEN), false
                                    );
                                    return 1;
                                })
                        )
                )
                .then(Commands.literal("rank")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("rank", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            MinecraftServer server = ctx.getSource().getServer();
                                            GuildManager manager = GuildManager.get(server);
                                            ServerPlayer source = ctx.getSource().getPlayerOrException();
                                            City guild = manager.getGuildByPlayer(source.getUUID());
                                            if (guild == null) {
                                                return builder.buildFuture();
                                            }

                                            return SharedSuggestionProvider.suggest(
                                                    guild.getGuildRanks().stream()
                                                            .filter(rank -> guild.canModifyRank(source.getUUID(), rank))
                                                            .map(GuildRank::getRankName),
                                                    builder
                                            );
                                        })
                                        .executes(ctx -> {
                                            ServerPlayer source = ctx.getSource().getPlayerOrException();
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            GuildManager manager = GuildManager.get(ctx.getSource().getServer());

                                            City guild = manager.getGuildByPlayer(source.getUUID());
                                            if (guild == null) {
                                                source.displayClientMessage(
                                                        Component.literal("Tu n'as pas de ville!")
                                                                .withStyle(ChatFormatting.RED), false
                                                );
                                                return 0;
                                            }

                                            if (source.getUUID().equals(target.getUUID())) {
                                                source.displayClientMessage(
                                                        Component.literal("Tu ne peux pas éditer tes propres permissions.")
                                                                .withStyle(ChatFormatting.RED), false
                                                );
                                                return 0;
                                            }

                                            if (!guild.isMember(target.getUUID())) {
                                                source.displayClientMessage(
                                                        Component.literal(target.getName().getString() + " n'est pas dans ta ville!")
                                                                .withStyle(ChatFormatting.RED), false
                                                );
                                                return 0;
                                            }

                                            GuildRank newRank = guild.getRankFromName(StringArgumentType.getString(ctx, "rank"));
                                            if (newRank == null) {
                                                source.displayClientMessage(
                                                        Component.literal("Rang invalide.")
                                                                .withStyle(ChatFormatting.RED), false
                                                );
                                                return 0;
                                            }

                                            if (!guild.hasPermission(source.getUUID(), GuildPermissions::MayManageMembers)
                                                    || !guild.canModifyRank(source.getUUID(), guild.getRank(target.getUUID()))
                                                    || !guild.canModifyRank(source.getUUID(), newRank)) {
                                                source.displayClientMessage(
                                                        Component.literal("Tu ne possèdes pas les permissions requises pour effectuer cette action.")
                                                                .withStyle(ChatFormatting.RED), false
                                                );
                                                return 0;
                                            }

                                            manager.setMemberRank(target.getUUID(), newRank);
                                            source.displayClientMessage(
                                                    Component.literal(target.getName().getString() + " est maintenant " + newRank.name() + ".")
                                                            .withStyle(ChatFormatting.GREEN), false
                                            );
                                            target.displayClientMessage(
                                                    Component.literal("Ton rang de ville est maintenant " + newRank.name() + ".")
                                                            .withStyle(ChatFormatting.YELLOW), false
                                            );
                                            return 1;
                                        })
                                )
                        )
                )
                .then(Commands.literal("accept")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            GuildManager manager = GuildManager.get(ctx.getSource().getServer());

                            boolean success = manager.acceptInvite(player.getUUID(), player.getName().getString());
                            if (success) {
                                player.displayClientMessage(
                                        Component.literal("Tu as rejoins la ville avec succès")
                                                .withStyle(ChatFormatting.GREEN), false
                                );
                            } else {
                                player.displayClientMessage(
                                        Component.literal("Tu n'as reçu aucune invitation!")
                                                .withStyle(ChatFormatting.RED), false
                                );
                            }
                            return success ? 1 : 0;
                        })
                )
                .then(Commands.literal("deny")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            GuildManager manager = GuildManager.get(ctx.getSource().getServer());
                            manager.denyInvite(player.getUUID());
                            player.displayClientMessage(
                                    Component.literal("Tu as refusé l'invitation de la ville " +
                                                    manager.getGuildByPlayer(ctx.getSource().getPlayerOrException().getUUID()))
                                            .withStyle(ChatFormatting.GREEN), false
                            );
                            ctx.getSource().getPlayerOrException().displayClientMessage(Component.literal(
                                    EntityArgument.getPlayer(ctx, "player").getName().getString()
                                            + " a refusé ton invitation."), false);
                            return 1;
                        })
                )
                .then(Commands.literal("open")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            GuildManager manager = GuildManager.get(ctx.getSource().getServer());

                            City guild = manager.getGuildByPlayer(player.getUUID());
                            if (guild == null) {
                                player.sendSystemMessage(Component.literal("Tu n'as pas de ville !").withStyle(ChatFormatting.RED));
                                return 0;
                            }

                            StringBuilder uniqueRanks = new StringBuilder();
                            for (GuildRank rank : guild.getGuildRanks()){
                                uniqueRanks.append(rank.getRankName()).append(";");
                            }

                            PacketDistributor.sendToPlayer(player,
                                    new OpenGuildViewPacket(guild, true));
                            return 1;
                        })
                )
                .then(Commands.literal("leave")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            GuildManager manager = GuildManager.get(ctx.getSource().getServer());

                            City guild = manager.getGuildByPlayer(player.getUUID());
                            if (guild == null) {
                                player.sendSystemMessage(Component.literal("Tu n'as pas de ville !").withStyle(ChatFormatting.RED));
                                return 0;
                            }
                            City currentGuild = manager.getGuildByPlayer(player.getUUID());
                            if (currentGuild.getRank(player.getUUID()).isOwner()){
                                player.sendSystemMessage(Component.literal("Tu ne peux pas quitter une ville qui t'appartient!"
                                ).withStyle(ChatFormatting.RED));
                                return 1;
                            }
                            manager.leaveGuild(player.getUUID(), currentGuild);
                            player.sendSystemMessage(Component.literal("Tu as quitté la ville "
                                    + currentGuild.getName()).withStyle(ChatFormatting.GREEN));
                            return 1;
                        })
                )
                .then(Commands.literal("disband")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            GuildManager manager = GuildManager.get(ctx.getSource().getServer());
                            City guild = manager.getGuildByPlayer(player.getUUID());
                            if (guild == null) {
                                player.sendSystemMessage(Component.literal("Tu n'as pas de ville !").withStyle(ChatFormatting.RED));
                                return 0;
                            }
                            City currentGuild = manager.getGuildByPlayer(player.getUUID());
                            if (currentGuild.getRank(player.getUUID()).isOwner()) {
                                player.sendSystemMessage(Component.literal("La ville a été disband."
                                ).withStyle(ChatFormatting.YELLOW));
                                manager.deleteGuild(currentGuild);
                            } else {
                                player.sendSystemMessage(Component.literal("Tu ne peux pas disband une ville que tu ne possèdes pas!"
                                ).withStyle(ChatFormatting.RED));
                            }
                            return 1;
                        })
                )
                .then(Commands.literal("claim")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            GuildManager manager = GuildManager.get(ctx.getSource().getServer());
                            City city = manager.getGuildByPlayer(player.getUUID());
                            if (city == null) {
                                player.sendSystemMessage(Component.literal("Tu n'as pas de ville !").withStyle(ChatFormatting.RED));
                                return 0;
                            }
                            ServerPlayer source = ctx.getSource().getPlayerOrException();
                            GuildRank rank = city.getRank(source.getUUID());
                            if (!(rank.getRankPerms().MayActInTheNameOfTheGuild().equals(permissionStatus.AUTHORIZED)
                                    && city.getDefaultGuildRank().getRankPerms().MayActInTheNameOfTheGuild().equals(permissionStatus.AUTHORIZED)
                                    || rank.isOwner())
                                    || rank.getRankPerms().MayActInTheNameOfTheGuild().equals(permissionStatus.BLOCK)) {
                                source.displayClientMessage(
                                        Component.literal("Tu n'as pas les permissions de faire ça!")
                                                .withStyle(ChatFormatting.RED), false
                                );
                                return 0;
                            }
                            if (city.getAvailableClaims() <= 0) {
                                source.displayClientMessage(Component.literal("Votre ville n'a aucun claim disponible : terminez des quêtes.")
                                        .withStyle(ChatFormatting.RED), false);
                                return 0;
                            }
                            int chunkX = source.getOnPos().getX() >> 4;
                            int chunkZ = source.getOnPos().getZ() >> 4;
                            City claimOwner = manager.getGuildAtChunk(chunkX, chunkZ, player.level().dimension());
                            if (claimOwner != null) { // Si y'a pas de claim
                                source.displayClientMessage(
                                        Component.literal("Ce chunk appartient déjà à la ville " + claimOwner.getName())
                                                .withStyle(ChatFormatting.RED), false
                                );
                                return 0;
                            }
                            source.displayClientMessage(
                                    Component.literal("Ce chunk à été claim par " + city.getName())
                                            .withStyle(ChatFormatting.GREEN), false
                            );
                            city.addClaim(new GuildClaim(chunkX, chunkZ, source.level().dimension(), source.getOnPos(), 0));
                            city.consumeAvailableClaim();
                            manager.setDirty();
                            return 1;
                        })
                )
                .then(Commands.literal("warp")
                        .then(Commands.literal("set")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .then(Commands.argument("visibility", StringArgumentType.word())
                                                .executes(ctx -> {
                                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                    GuildManager manager = GuildManager.get(ctx.getSource().getServer());
                                                    City city = manager.getGuildByPlayer(player.getUUID());
                                                    if (city == null || !city.hasPermission(player.getUUID(), GuildPermissions::MayActInTheNameOfTheGuild)) return 0;
                                                    int cx = player.getOnPos().getX() >> 4, cz = player.getOnPos().getZ() >> 4;
                                                    if (!city.hasClaim(cx, cz, player.level().dimension())) {
                                                        player.sendSystemMessage(Component.literal("Les warps additionnels doivent être créés dans un claim.").withStyle(ChatFormatting.RED));
                                                        return 0;
                                                    }
                                                    String visibility = StringArgumentType.getString(ctx, "visibility");
                                                    if (!visibility.equalsIgnoreCase("public") && !visibility.equalsIgnoreCase("private")) return 0;
                                                    city.addOrUpdateWarp(new GuildWarp(player.blockPosition(), player.level().dimension(),
                                                            visibility.equalsIgnoreCase("public") ? null : city.getRank(player.getUUID()),
                                                            StringArgumentType.getString(ctx, "name"), visibility.equalsIgnoreCase("public")));
                                                    manager.setDirty();
                                                    player.sendSystemMessage(Component.literal("Warp enregistré.").withStyle(ChatFormatting.GREEN));
                                                    return 1;
                                                }))))
                        .then(Commands.literal("setMain")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    City city = GuildManager.get(ctx.getSource().getServer()).getGuildByPlayer(player.getUUID());
                                    if (city == null || !city.hasPermission(player.getUUID(), GuildPermissions::MayActInTheNameOfTheGuild)) return 0;
                                    city.setCityWarp(new GuildWarp(player.blockPosition(), player.level().dimension(), null, "Ville", true));
                                    GuildManager.get(ctx.getSource().getServer()).setDirty();
                                    return 1;
                                }))
                        .then(Commands.argument("city", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        GuildManager.get(ctx.getSource().getServer()).getGuilds().stream().map(City::getName), builder))
                                .executes(ctx -> {
                                    City city = GuildManager.get(ctx.getSource().getServer()).getGuilds().stream()
                                            .filter(g -> g.getName().equalsIgnoreCase(StringArgumentType.getString(ctx, "city"))).findFirst().orElse(null);
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    if (city == null || city.getCityWarp() == null) return 0;
                                    GuildWarp warp = city.getCityWarp();
                                    ServerLevel destination = player.getServer().getLevel(warp.dimension());
                                    if (destination == null) return 0;
                                    player.teleportTo(destination, warp.blockPos().getX() + .5, warp.blockPos().getY(), warp.blockPos().getZ() + .5, player.getYRot(), player.getXRot());
                                    return 1;
                                }).then(Commands.argument("warp", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            City city = GuildManager.get(ctx.getSource().getServer()).getGuilds().stream()
                                                    .filter(g -> g.getName().equalsIgnoreCase(StringArgumentType.getString(ctx, "city"))).findFirst().orElse(null);
                                            return city == null ? builder.buildFuture() : SharedSuggestionProvider.suggest(city.getWarps().stream().map(GuildWarp::name), builder);
                                        })
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            City city = GuildManager.get(ctx.getSource().getServer()).getGuilds().stream()
                                                    .filter(g -> g.getName().equalsIgnoreCase(StringArgumentType.getString(ctx, "city"))).findFirst().orElse(null);
                                            if (city == null) return 0;
                                            GuildWarp warp = city.getWarps().stream().filter(w -> w.name().equalsIgnoreCase(StringArgumentType.getString(ctx, "warp"))).findFirst().orElse(null);
                                            if (warp == null || (!warp.isPublic() && (!city.hasPermission(player.getUUID(), GuildPermissions::MayAccessPrivateWarps)
                                                    || !city.canAccessRank(player.getUUID(), warp.rank())))) {
                                                player.sendSystemMessage(Component.literal("Vous ne pouvez pas utiliser ce warp.").withStyle(ChatFormatting.RED));
                                                return 0;
                                            }
                                            ServerLevel destination = player.getServer().getLevel(warp.dimension());
                                            if (destination == null) return 0;
                                            player.teleportTo(destination, warp.blockPos().getX() + .5, warp.blockPos().getY(), warp.blockPos().getZ() + .5, player.getYRot(), player.getXRot());
                                            return 1;
                                        }))))
                .then(Commands.argument("city_name", StringArgumentType.greedyString())
                        .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    City city = GuildManager.get(player.getServer()).getGuildByName(StringArgumentType.getString(ctx, "city_name"));
                    if (city == null) {
                        player.displayClientMessage(Component.literal("Aucune ville ne porte ce nom!").withStyle(ChatFormatting.RED),
                                false);
                        return 0;
                    }
                    PacketDistributor.sendToPlayer(player, new OpenGuildViewPacket(city, true));
                    return 1;
                }))
        );
    }
}
