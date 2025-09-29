package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.config.Config;
import com.xinian.capability.PlayerTeleportData;
import com.xinian.capability.TeleportCapability;
import com.xinian.utils.Localization;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class HomeCommands {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("sethome")
            .requires(source -> source.hasPermission(0))
            .then(Commands.argument("name", StringArgumentType.word()).executes(HomeCommands::setHome))
        );

        dispatcher.register(Commands.literal("home")
            .requires(source -> source.hasPermission(0))
            .then(Commands.argument("name", StringArgumentType.word()).executes(HomeCommands::teleportHome))
        );

        dispatcher.register(Commands.literal("delhome")
            .requires(source -> source.hasPermission(0))
            .then(Commands.argument("name", StringArgumentType.word()).executes(HomeCommands::deleteHome))
        );

        dispatcher.register(Commands.literal("listhomes")
            .requires(source -> source.hasPermission(0))
            .executes(HomeCommands::listHomes)
        );
    }

    private static int setHome(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            String homeName = StringArgumentType.getString(context, "name");
            var location = new PlayerTeleportData.Location(player.position(), player.level().dimension());
            player.getCapability(TeleportCapability.INSTANCE).ifPresent(data -> {
                data.setHome(homeName, location);
                context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.home.set_success", homeName), true);
            });
        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", e.getMessage()));
        }
        return 1;
    }

    private static int teleportHome(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer player = context.getSource().getPlayerOrException();
                String homeName = StringArgumentType.getString(context, "name");

                player.getCapability(TeleportCapability.INSTANCE).ifPresent(data -> {
                    if (!CommandRegistry.canBypassChecks(player)) {
                        long timeSinceLast = (System.currentTimeMillis() - data.getLastHomeTeleportTime()) / 1000;
                        int cooldown = Config.HOME_COOLDOWN.get();
                        if (cooldown > 0 && timeSinceLast < cooldown) {
                            player.sendSystemMessage(Localization.getComponent("iridium.command.home.cooldown", (cooldown - timeSinceLast)));
                            return;
                        }

                        int cost = Config.HOME_XP_COST.get();
                        if (cost > 0 && player.experienceLevel < cost) {
                            player.sendSystemMessage(Localization.getComponent("iridium.command.home.xp_insufficient", cost));
                            return;
                        }
                    }

                    PlayerTeleportData.Location homeLoc = data.getHome(homeName);
                    if (homeLoc == null) {
                        player.sendSystemMessage(Localization.getComponent("iridium.command.home.not_found", homeName));
                        return;
                    }

                    ServerLevel targetLevel = context.getSource().getServer().getLevel(homeLoc.dimension());
                    if (targetLevel == null) {
                        player.sendSystemMessage(Localization.getComponent("iridium.command.home.no_target_dimension"));
                        return;
                    }

                    if (!CommandRegistry.canBypassChecks(player)) {
                        player.giveExperienceLevels(-Config.HOME_XP_COST.get());
                        data.setLastHomeTeleportTime(System.currentTimeMillis());
                    }
                    CommandRegistry.recordLastLocation(player);

                    context.getSource().getServer().execute(() -> {
                        player.teleportTo(targetLevel, homeLoc.pos().x, homeLoc.pos().y, homeLoc.pos().z, player.getYRot(), player.getXRot());
                        player.sendSystemMessage(Localization.getComponent("iridium.command.home.teleported", homeName));
                    });
                });
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", e.getMessage()));
            }
        });
        return 1;
    }

    private static int deleteHome(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            String homeName = StringArgumentType.getString(context, "name");
            player.getCapability(TeleportCapability.INSTANCE).ifPresent(data -> {
                if (data.removeHome(homeName)) {
                    context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.home.delete_success", homeName), true);
                } else {
                    context.getSource().sendFailure(Localization.getComponent("iridium.command.home.delete_not_found", homeName));
                }
            });
        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", e.getMessage()));
        }
        return 1;
    }

    private static int listHomes(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            player.getCapability(TeleportCapability.INSTANCE).ifPresent(data -> {
                Map<String, PlayerTeleportData.Location> homes = data.getHomes();
                if (homes.isEmpty()) {
                    context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.home.list_empty"), false);
                    return;
                }
                StringBuilder sb = new StringBuilder(Localization.getComponent("iridium.command.home.list_header").getString() + "\n");
                homes.forEach((name, loc) -> {
                    String dimName = loc.dimension().location().getPath();
                    sb.append(Localization.getComponent("iridium.command.home.list_entry", name, dimName, (int)loc.pos().x(), (int)loc.pos().y(), (int)loc.pos().z()).getString() + "\n");
                });
                context.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
            });
        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", e.getMessage()));
        }
        return 1;
    }
}
