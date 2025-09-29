package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.config.Config;
import com.xinian.capability.TeleportCapability;
import com.xinian.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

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

                // 2. Find the highest safe location
                BlockPos safePos = findSafeLocation(player.serverLevel(), player.getBlockX(), player.getBlockZ());

                if (safePos == null) {
                    player.sendSystemMessage(Localization.getComponent("iridium.command.top.no_safe_location", ChatFormatting.RED));
                    return;
                }

                // 3. Apply Costs and Teleport
                if (!CommandRegistry.canBypassChecks(player)) {
                    player.giveExperienceLevels(-Config.TOP_XP_COST.get());
                    player.getCapability(TeleportCapability.INSTANCE).ifPresent(data -> data.setLastTopTeleportTime(System.currentTimeMillis()));
                }
                CommandRegistry.recordLastLocation(player);

                context.getSource().getServer().execute(() -> {
                    player.teleportTo(player.serverLevel(), safePos.getX() + 0.5, safePos.getY(), safePos.getZ() + 0.5, player.getYRot(), player.getXRot());
                    player.sendSystemMessage(Localization.getComponent("iridium.command.top.teleported", ChatFormatting.GREEN, safePos.getX(), safePos.getY(), safePos.getZ()));
                });

            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    private static boolean checkCooldown(ServerPlayer player) {
        return player.getCapability(TeleportCapability.INSTANCE).map(data -> {
            long timeSinceLast = (System.currentTimeMillis() - data.getLastTopTeleportTime()) / 1000;
            int cooldown = Config.TOP_COOLDOWN.get();
            if (cooldown > 0 && timeSinceLast < cooldown) {
                player.sendSystemMessage(Localization.getComponent("iridium.command.generic.cooldown", ChatFormatting.YELLOW, (cooldown - timeSinceLast)));
                return false;
            }
            return true;
        }).orElse(false);
    }

    private static boolean checkXpCost(ServerPlayer player) {
        int cost = Config.TOP_XP_COST.get();
        if (cost > 0 && player.experienceLevel < cost) {
            player.sendSystemMessage(Localization.getComponent("iridium.command.generic.xp_insufficient", ChatFormatting.YELLOW, cost));
            return false;
        }
        return true;
    }

    private static BlockPos findSafeLocation(ServerLevel level, int x, int z) {
        // Iterate downwards from the top of the world to find a safe spot
        for (int y = level.getMaxBuildHeight() - 1; y >= level.getMinBuildHeight(); y--) {
            BlockPos potentialGroundPos = new BlockPos(x, y, z);
            if (isSafeTeleportSpot(level, potentialGroundPos)) {
                return potentialGroundPos.above(); // Return the position for the player's feet
            }
        }
        return null;
    }

    // Helper method to check if a blockPos is a safe ground for teleportation
    private static boolean isSafeTeleportSpot(ServerLevel level, BlockPos groundPos) {
        BlockState groundBlock = level.getBlockState(groundPos);
        BlockState feetSpace = level.getBlockState(groundPos.above());
        BlockState headSpace = level.getBlockState(groundPos.above(2));

        // Check if the ground block is solid and not dangerous
        boolean isGroundSolidAndSafe = groundBlock.isCollisionShapeFullBlock(level, groundPos) &&
                !groundBlock.is(Blocks.LAVA) &&
                !groundBlock.is(Blocks.FIRE) &&
                !groundBlock.is(Blocks.CACTUS) &&
                !groundBlock.is(Blocks.MAGMA_BLOCK) &&
                !groundBlock.is(BlockTags.LEAVES);

        // Check if the two blocks above the ground are clear
        boolean isSpaceClear = (feetSpace.isAir() || feetSpace.canBeReplaced()) &&
                               (headSpace.isAir() || headSpace.canBeReplaced());

        // Also ensure no liquid at the feet level (which is groundPos.above())
        boolean isNotLiquidAtFeetLevel = !feetSpace.is(Blocks.WATER) && !feetSpace.is(Blocks.LAVA);

        return isGroundSolidAndSafe && isSpaceClear && isNotLiquidAtFeetLevel;
    }
}
