package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.config.Config;
import com.xinian.capability.PlayerTeleportData;
import com.xinian.capability.TeleportCapability;
import com.xinian.utils.Localization;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.CompletableFuture;

public class TpCommands {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("tp")
            .requires(source -> source.hasPermission(Config.TP_PERMISSION_LEVEL.get()))
            .then(Commands.argument("target", EntityArgument.player()).executes(TpCommands::teleportToPlayer))
            .then(Commands.argument("pos", Vec3Argument.vec3()).executes(TpCommands::teleportToPos))
            .then(Commands.literal("back").executes(TpCommands::teleportBack))
        );
    }

    private static int teleportToPos(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer player = context.getSource().getPlayerOrException();
                Vec3 pos = Vec3Argument.getVec3(context, "pos");
                CommandRegistry.recordLastLocation(player);
                context.getSource().getServer().execute(() -> {
                    player.teleportTo(player.serverLevel(), pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
                    player.sendSystemMessage(Localization.getComponent("iridium.command.tp.teleported_pos", pos.x, pos.y, pos.z));
                });
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", e.getMessage()));
            }
        });
        return 1;
    }

    private static int teleportToPlayer(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer player = context.getSource().getPlayerOrException();
                ServerPlayer target = EntityArgument.getPlayer(context, "target");
                CommandRegistry.recordLastLocation(player);
                context.getSource().getServer().execute(() -> {
                    player.teleportTo(target.serverLevel(), target.getX(), target.getY(), target.getZ(), target.getYRot(), target.getXRot());
                    player.sendSystemMessage(Localization.getComponent("iridium.command.tp.teleported_player", target.getName().getString()));
                });
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", e.getMessage()));
            }
        });
        return 1;
    }

    private static int teleportBack(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer player = context.getSource().getPlayerOrException();
                player.getCapability(TeleportCapability.INSTANCE).ifPresent(data -> {
                    if (!CommandRegistry.canBypassChecks(player)) {
                        long timeSinceLast = (System.currentTimeMillis() - data.getLastBackTeleportTime()) / 1000;
                        int cooldown = Config.BACK_COOLDOWN.get();
                        if (cooldown > 0 && timeSinceLast < cooldown) {
                            player.sendSystemMessage(Localization.getComponent("iridium.command.generic.cooldown", (cooldown - timeSinceLast)));
                            return;
                        }

                        int cost = Config.BACK_XP_COST.get();
                        if (cost > 0 && player.experienceLevel < cost) {
                            player.sendSystemMessage(Localization.getComponent("iridium.command.generic.xp_insufficient", cost));
                            return;
                        }
                    }

                    PlayerTeleportData.Location lastLoc = data.getLastPosition();
                    if (lastLoc == null) {
                        player.sendSystemMessage(Localization.getComponent("iridium.command.tp.back.no_location"));
                        return;
                    }

                    ServerLevel targetLevel = context.getSource().getServer().getLevel(lastLoc.dimension());
                    if (targetLevel == null) {
                        player.sendSystemMessage(Localization.getComponent("iridium.command.tp.back.no_dimension"));
                        return;
                    }

                    if (!CommandRegistry.canBypassChecks(player)) {
                        player.giveExperienceLevels(-Config.BACK_XP_COST.get());
                        data.setLastBackTeleportTime(System.currentTimeMillis());
                    }
                    data.setLastPosition(null);

                    context.getSource().getServer().execute(() -> {
                        player.teleportTo(targetLevel, lastLoc.pos().x, lastLoc.pos().y, lastLoc.pos().z, player.getYRot(), player.getXRot());
                        player.sendSystemMessage(Localization.getComponent("iridium.command.tp.back.success"));
                    });
                });
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", e.getMessage()));
            }
        });
        return 1;
    }
}
