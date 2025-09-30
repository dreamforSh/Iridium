package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.config.Config;
import com.xinian.capability.PlayerTeleportData;
import com.xinian.capability.TeleportCapability;
import com.xinian.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.RotationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.Registries;

import java.util.Collection;
import java.util.concurrent.CompletableFuture;

public class TpCommands {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandRegistry.registerCommandInfo("tp", "iridium.command.tp.description", Config.TP_PERMISSION_LEVEL.get());
        CommandRegistry.registerCommandInfo("back", "iridium.command.back.description", Config.BACK_PERMISSION_LEVEL.get());
        CommandRegistry.registerCommandInfo("myid", "iridium.command.myid.description", 0); // New command info

        dispatcher.register(Commands.literal("tp")
            .requires(source -> source.hasPermission(Config.TP_PERMISSION_LEVEL.get()))
            // /tp <target_players> ... (teleport target_players to a destination) - Prioritized
            .then(Commands.argument("target_players", EntityArgument.players())
                // /tp <target_players> <destination_player>
                .then(Commands.argument("destination_player", EntityArgument.player())
                    .executes(TpCommands::teleportTargetToPlayer))
                // /tp <target_players> <x> <y> <z> [<yRot> <xRot>]
                .then(Commands.argument("pos", Vec3Argument.vec3())
                    .executes(TpCommands::teleportTargetToPos)
                    .then(Commands.argument("yRot", RotationArgument.rotation())
                        .then(Commands.argument("xRot", RotationArgument.rotation())
                            .executes(TpCommands::teleportTargetToPosWithRotation))))
                // /tp <target_players> <dimension> <x> <y> <z> [<yRot> <xRot>]
                .then(Commands.argument("dimension", DimensionArgument.dimension())
                    .then(Commands.argument("pos", Vec3Argument.vec3())
                        .executes(TpCommands::teleportTargetToDimensionPos)
                        .then(Commands.argument("yRot", RotationArgument.rotation())
                            .then(Commands.argument("xRot", RotationArgument.rotation())
                                .executes(TpCommands::teleportTargetToDimensionPosWithRotation))))))

            // /tp <destination_player> (teleport sender to destination_player)
            .then(Commands.argument("destination_player", EntityArgument.player())
                .executes(TpCommands::teleportSenderToPlayer))

            // /tp <x> <y> <z> [<yRot> <xRot>] (teleport sender to pos)
            .then(Commands.argument("pos", Vec3Argument.vec3())
                .executes(TpCommands::teleportSenderToPos)
                .then(Commands.argument("yRot", RotationArgument.rotation())
                    .then(Commands.argument("xRot", RotationArgument.rotation())
                        .executes(TpCommands::teleportSenderToPosWithRotation))))

            // NEW: /tp myid <x> <y> <z> [<yRot> <xRot>] (teleport sender to pos using 'myid' keyword)
            .then(Commands.literal("myid")
                .then(Commands.argument("pos", Vec3Argument.vec3())
                    .executes(TpCommands::teleportMyIdToPos)
                    .then(Commands.argument("yRot", RotationArgument.rotation())
                        .then(Commands.argument("xRot", RotationArgument.rotation())
                            .executes(TpCommands::teleportMyIdToPosWithRotation)))))
        );

        // Register top-level /back command
        dispatcher.register(Commands.literal("back")
            .requires(source -> source.hasPermission(Config.BACK_PERMISSION_LEVEL.get()))
            .executes(TpCommands::backCommand)
        );

        // NEW: Register /myid command
        dispatcher.register(Commands.literal("myid")
            .executes(TpCommands::myIdCommand)
        );
    }

    private static void teleportPlayer(ServerPlayer player, ServerLevel level, double x, double y, double z, float yRot, float xRot) {
        CommandRegistry.recordLastLocation(player);
        MinecraftServer server = player.getServer();
        if (server != null) {
            server.execute(() -> player.teleportTo(level, x, y, z, yRot, xRot));
        }
    }

    private static int teleportSenderToPos(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer player = context.getSource().getPlayerOrException();
                Vec3 pos = Vec3Argument.getVec3(context, "pos");
                teleportPlayer(player, player.serverLevel(), pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
                player.sendSystemMessage(Localization.getComponent("iridium.command.tp.pos.success", ChatFormatting.GREEN, pos.x, pos.y, pos.z));
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    private static int teleportSenderToPosWithRotation(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer player = context.getSource().getPlayerOrException();
                Vec3 pos = Vec3Argument.getVec3(context, "pos");
                float yRot = RotationArgument.getRotation(context, "yRot").getRotation(context.getSource()).y;
                float xRot = RotationArgument.getRotation(context, "xRot").getRotation(context.getSource()).x;
                teleportPlayer(player, player.serverLevel(), pos.x, pos.y, pos.z, yRot, xRot);
                player.sendSystemMessage(Localization.getComponent("iridium.command.tp.pos_rot.success", ChatFormatting.GREEN, pos.x, pos.y, pos.z, yRot, xRot));
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    private static int teleportSenderToPlayer(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer player = context.getSource().getPlayerOrException();
                ServerPlayer destination = EntityArgument.getPlayer(context, "destination_player");
                teleportPlayer(player, destination.serverLevel(), destination.getX(), destination.getY(), destination.getZ(), destination.getYRot(), destination.getXRot());
                player.sendSystemMessage(Localization.getComponent("iridium.command.tp.player.success", ChatFormatting.GREEN, destination.getName().getString()));
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    private static int teleportTargetToPlayer(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "target_players");
                ServerPlayer destination = EntityArgument.getPlayer(context, "destination_player");
                for (ServerPlayer targetPlayer : targets) {
                    teleportPlayer(targetPlayer, destination.serverLevel(), destination.getX(), destination.getY(), destination.getZ(), destination.getYRot(), destination.getXRot());
                }
                context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.tp.success_target_to_player", ChatFormatting.GREEN, targets.size(), destination.getName().getString()), false);
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    private static int teleportTargetToPos(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "target_players");
                Vec3 pos = Vec3Argument.getVec3(context, "pos");
                for (ServerPlayer targetPlayer : targets) {
                    teleportPlayer(targetPlayer, targetPlayer.serverLevel(), pos.x, pos.y, pos.z, targetPlayer.getYRot(), targetPlayer.getXRot());
                }
                context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.tp.success_target_to_pos", ChatFormatting.GREEN, targets.size(), pos.x, pos.y, pos.z), false);
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    private static int teleportTargetToPosWithRotation(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "target_players");
                Vec3 pos = Vec3Argument.getVec3(context, "pos");
                float yRot = RotationArgument.getRotation(context, "yRot").getRotation(context.getSource()).y;
                float xRot = RotationArgument.getRotation(context, "xRot").getRotation(context.getSource()).x;
                for (ServerPlayer targetPlayer : targets) {
                    teleportPlayer(targetPlayer, targetPlayer.serverLevel(), pos.x, pos.y, pos.z, yRot, xRot);
                }
                context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.tp.success_target_to_pos_rot", ChatFormatting.GREEN, targets.size(), pos.x, pos.y, pos.z, yRot, xRot), false);
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    private static int teleportTargetToDimensionPos(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "target_players");
                ResourceLocation dimensionId = DimensionArgument.getDimension(context, "dimension").dimension().location();
                ServerLevel targetLevel = context.getSource().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId));
                if (targetLevel == null) {
                    context.getSource().sendFailure(Localization.getComponent("iridium.command.tp.dimension_not_found", ChatFormatting.RED, dimensionId.toString()));
                    return;
                }
                Vec3 pos = Vec3Argument.getVec3(context, "pos");
                for (ServerPlayer targetPlayer : targets) {
                    teleportPlayer(targetPlayer, targetLevel, pos.x, pos.y, pos.z, targetPlayer.getYRot(), targetPlayer.getXRot());
                }
                context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.tp.success_target_to_dimension_pos", ChatFormatting.GREEN, targets.size(), dimensionId.toString(), pos.x, pos.y, pos.z), false);
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    private static int teleportTargetToDimensionPosWithRotation(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "target_players");
                ResourceLocation dimensionId = DimensionArgument.getDimension(context, "dimension").dimension().location();
                ServerLevel targetLevel = context.getSource().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId));
                if (targetLevel == null) {
                    context.getSource().sendFailure(Localization.getComponent("iridium.command.tp.dimension_not_found", ChatFormatting.RED, dimensionId.toString()));
                    return;
                }
                Vec3 pos = Vec3Argument.getVec3(context, "pos");
                float yRot = RotationArgument.getRotation(context, "yRot").getRotation(context.getSource()).y;
                float xRot = RotationArgument.getRotation(context, "xRot").getRotation(context.getSource()).x;
                for (ServerPlayer targetPlayer : targets) {
                    teleportPlayer(targetPlayer, targetLevel, pos.x, pos.y, pos.z, yRot, xRot);
                }
                context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.tp.success_target_to_dimension_pos_rot", ChatFormatting.GREEN, targets.size(), dimensionId.toString(), pos.x, pos.y, pos.z, yRot, xRot), false);
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    private static int backCommand(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer player = context.getSource().getPlayerOrException();
                player.getCapability(TeleportCapability.INSTANCE).ifPresent(data -> {
                    if (!CommandRegistry.canBypassChecks(player)) {
                        long timeSinceLast = (System.currentTimeMillis() - data.getLastBackTeleportTime()) / 1000;
                        int cooldown = Config.BACK_COOLDOWN.get();
                        if (cooldown > 0 && timeSinceLast < cooldown) {
                            player.sendSystemMessage(Localization.getComponent("iridium.command.generic.cooldown", ChatFormatting.YELLOW, (cooldown - timeSinceLast)));
                            return;
                        }

                        int cost = Config.BACK_XP_COST.get();
                        if (cost > 0 && player.experienceLevel < cost) {
                            player.sendSystemMessage(Localization.getComponent("iridium.command.generic.xp_insufficient", ChatFormatting.YELLOW, cost));
                            return;
                        }
                    }

                    PlayerTeleportData.Location lastLoc = data.getLastPosition();
                    if (lastLoc == null) {
                        player.sendSystemMessage(Localization.getComponent("iridium.command.back.no_location", ChatFormatting.RED));
                        return;
                    }

                    ServerLevel targetLevel = context.getSource().getServer().getLevel(lastLoc.dimension());
                    if (targetLevel == null) {
                        player.sendSystemMessage(Localization.getComponent("iridium.command.back.dimension_not_found", ChatFormatting.RED));
                        return;
                    }

                    if (!CommandRegistry.canBypassChecks(player)) {
                        player.giveExperienceLevels(-Config.BACK_XP_COST.get());
                        data.setLastBackTeleportTime(System.currentTimeMillis());
                    }
                    data.setLastPosition(null); // Clear last position after successful back teleport

                    teleportPlayer(player, targetLevel, lastLoc.pos().x, lastLoc.pos().y, lastLoc.pos().z, player.getYRot(), player.getXRot());
                    player.sendSystemMessage(Localization.getComponent("iridium.command.back.success", ChatFormatting.GREEN));
                });
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    // NEW: Command to display the current player's UUID
    private static int myIdCommand(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer player = context.getSource().getPlayerOrException();
                player.sendSystemMessage(Localization.getComponent("iridium.command.myid.success", ChatFormatting.GREEN, player.getUUID().toString()));
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    // NEW: Teleport sender to position using 'myid' keyword
    private static int teleportMyIdToPos(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer player = context.getSource().getPlayerOrException();
                Vec3 pos = Vec3Argument.getVec3(context, "pos");
                teleportPlayer(player, player.serverLevel(), pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
                player.sendSystemMessage(Localization.getComponent("iridium.command.tp.myid_pos.success", ChatFormatting.GREEN, pos.x, pos.y, pos.z));
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    // NEW: Teleport sender to position with rotation using 'myid' keyword
    private static int teleportMyIdToPosWithRotation(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer player = context.getSource().getPlayerOrException();
                Vec3 pos = Vec3Argument.getVec3(context, "pos");
                float yRot = RotationArgument.getRotation(context, "yRot").getRotation(context.getSource()).y;
                float xRot = RotationArgument.getRotation(context, "xRot").getRotation(context.getSource()).x;
                teleportPlayer(player, player.serverLevel(), pos.x, pos.y, pos.z, yRot, xRot);
                player.sendSystemMessage(Localization.getComponent("iridium.command.tp.myid_pos_rot.success", ChatFormatting.GREEN, pos.x, pos.y, pos.z, yRot, xRot));
            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }
}
