package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.config.Config;
import com.xinian.capability.TeleportCapability;
import com.xinian.utils.Localization;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.concurrent.CompletableFuture;

public class TopCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandRegistry.registerCommandInfo("top", "iridium.command.top.description", Config.TOP_PERMISSION_LEVEL.get());

        dispatcher.register(Commands.literal("top")
            .requires(source -> source.hasPermission(Config.TOP_PERMISSION_LEVEL.get()))
            .executes(TopCommand::execute)
        );
    }

    private static int execute(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer player = context.getSource().getPlayerOrException();

                // 1. Perform Cooldown and Cost Checks
                if (!CommandRegistry.canBypassChecks(player)) {
                    if (!checkCooldown(player) || !checkXpCost(player)) {
                        return; // Checks failed, messages are sent within the methods
                    }
                }

                // 2. Find the highest block
                // MOTION_BLOCKING includes solid blocks, liquids, and leaves. We need to find a safe spot.
                int topY = player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ());

                // Adjust targetY to be above the block, not on it, and ensure it's within build limits
                // Scan upwards from the found topY to find the first air block, then go down one.
                int safeY = -1;
                for (int y = topY; y < player.level().getMaxBuildHeight(); y++) {
                    BlockPos currentCheckPos = new BlockPos(player.getBlockX(), y, player.getBlockZ());
                    if (player.level().getBlockState(currentCheckPos).isAir() && player.level().getBlockState(currentCheckPos.above()).isAir()) {
                        // Found 2 air blocks, so the block below is safe to stand on.
                        safeY = y;
                        break;
                    }
                }

                if (safeY == -1 || safeY <= player.getBlockY()) { // If no safe spot found or it's below current position
                    player.sendSystemMessage(Localization.getComponent("iridium.command.top.no_safe_location"));
                    return;
                }
                final BlockPos finalTargetPos = new BlockPos(player.getBlockX(), safeY, player.getBlockZ()); // Declare a final variable here

                // 3. Apply Costs and Teleport
                if (!CommandRegistry.canBypassChecks(player)) {
                    player.giveExperienceLevels(-Config.TOP_XP_COST.get());
                    player.getCapability(TeleportCapability.INSTANCE).ifPresent(data -> data.setLastTopTeleportTime(System.currentTimeMillis()));
                }
                CommandRegistry.recordLastLocation(player);

                context.getSource().getServer().execute(() -> {
                    player.teleportTo(player.serverLevel(), finalTargetPos.getX() + 0.5, finalTargetPos.getY(), finalTargetPos.getZ() + 0.5, player.getYRot(), player.getXRot());
                    player.sendSystemMessage(Localization.getComponent("iridium.command.top.teleported", finalTargetPos.getX(), finalTargetPos.getY(), finalTargetPos.getZ()));
                });

            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", e.getMessage()));
            }
        });
        return 1;
    }

    private static boolean checkCooldown(ServerPlayer player) {
        return player.getCapability(TeleportCapability.INSTANCE).map(data -> {
            long timeSinceLast = (System.currentTimeMillis() - data.getLastTopTeleportTime()) / 1000;
            int cooldown = Config.TOP_COOLDOWN.get();
            if (cooldown > 0 && timeSinceLast < cooldown) {
                player.sendSystemMessage(Localization.getComponent("iridium.command.generic.cooldown", (cooldown - timeSinceLast)));
                return false;
            }
            return true;
        }).orElse(false);
    }

    private static boolean checkXpCost(ServerPlayer player) {
        int cost = Config.TOP_XP_COST.get();
        if (cost > 0 && player.experienceLevel < cost) {
            player.sendSystemMessage(Localization.getComponent("iridium.command.generic.xp_insufficient", cost));
            return false;
        }
        return true;
    }
}
