package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.config.Config;
import com.xinian.capability.PlayerTeleportData;
import com.xinian.capability.TeleportCapability;
import com.xinian.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class HomeCommands {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandRegistry.registerCommandInfo("sethome", "iridium.command.sethome.description", 0);
        CommandRegistry.registerCommandInfo("home", "iridium.command.home.description", 0);
        CommandRegistry.registerCommandInfo("delhome", "iridium.command.delhome.description", 0);
        CommandRegistry.registerCommandInfo("listhomes", "iridium.command.listhomes.description", 0);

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
                context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.sethome.success", ChatFormatting.GREEN, homeName), true);
            });
        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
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
                            player.sendSystemMessage(Localization.getComponent("iridium.command.generic.cooldown", ChatFormatting.YELLOW, (cooldown - timeSinceLast)));
                            return;
                        }

                        int cost = Config.HOME_XP_COST.get();
                        if (cost > 0 && player.experienceLevel < cost) {
                            player.sendSystemMessage(Localization.getComponent("iridium.command.generic.xp_insufficient", ChatFormatting.YELLOW, cost));
                            return;
                        }
                    }

                    PlayerTeleportData.Location homeLoc = data.getHome(homeName);
                    if (homeLoc == null) {
                        player.sendSystemMessage(Localization.getComponent("iridium.command.home.not_found", ChatFormatting.RED, homeName));
                        return;
                    }

                    ServerLevel targetLevel = context.getSource().getServer().getLevel(homeLoc.dimension());
                    if (targetLevel == null) {
                        player.sendSystemMessage(Localization.getComponent("iridium.command.home.dimension_not_found", ChatFormatting.RED));
                        return;
                    }

                    if (!CommandRegistry.canBypassChecks(player)) {
                        player.giveExperienceLevels(-Config.HOME_XP_COST.get());
                        data.setLastHomeTeleportTime(System.currentTimeMillis());
                    }
                    CommandRegistry.recordLastLocation(player);

                    context.getSource().getServer().execute(() -> {
                        player.teleportTo(targetLevel, homeLoc.pos().x, homeLoc.pos().y, homeLoc.pos().z, player.getYRot(), player.getXRot());
                        player.sendSystemMessage(Localization.getComponent("iridium.command.home.success", ChatFormatting.GREEN, homeName));
                    });
                });
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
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
                    context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.delhome.success", ChatFormatting.GREEN, homeName), true);
                } else {
                    context.getSource().sendFailure(Localization.getComponent("iridium.command.delhome.failure", ChatFormatting.RED, homeName));
                }
            });
        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
        }
        return 1;
    }

    private static int listHomes(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            player.getCapability(TeleportCapability.INSTANCE).ifPresent(data -> {
                Map<String, PlayerTeleportData.Location> homes = data.getHomes();
                if (homes.isEmpty()) {
                    context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.listhomes.no_homes", ChatFormatting.RED), false);
                    return;
                }
                context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.listhomes.header", ChatFormatting.GREEN), false);
                homes.forEach((name, loc) -> {
                    String dimName = loc.dimension().location().getPath();
                    context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.listhomes.entry", ChatFormatting.AQUA, name, dimName, (int)loc.pos().x(), (int)loc.pos().y(), (int)loc.pos().z()), false);
                });
            });
        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
        }
        return 1;
    }
}
