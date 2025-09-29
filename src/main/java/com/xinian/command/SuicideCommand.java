package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.config.Config;
import com.xinian.capability.TeleportCapability;
import com.xinian.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public class SuicideCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandRegistry.registerCommandInfo("suicide", "iridium.command.suicide.description", 0);

        dispatcher.register(Commands.literal("suicide")
            .requires(source -> source.hasPermission(0))
            .executes(SuicideCommand::execute)
        );
    }

    private static int execute(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();

            // 1. Perform Cooldown and Cost Checks
            if (!CommandRegistry.canBypassChecks(player)) {
                if (!checkCooldown(player) || !checkXpCost(player)) {
                    return 0; // Checks failed, messages are sent within the methods
                }
            }

            // 2. Kill the player
            player.kill();
            context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.suicide.success", ChatFormatting.GREEN), true);

            // 3. Update Cooldown
            if (!CommandRegistry.canBypassChecks(player)) {
                player.getCapability(TeleportCapability.INSTANCE).ifPresent(data ->
                    data.setLastSuicideTime(System.currentTimeMillis())
                );
            }

            return 1;

        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            return 0;
        }
    }

    private static boolean checkCooldown(ServerPlayer player) {
        return player.getCapability(TeleportCapability.INSTANCE).map(data -> {
            long timeSinceLast = (System.currentTimeMillis() - data.getLastSuicideTime()) / 1000;
            int cooldown = Config.SUICIDE_COOLDOWN.get();
            if (cooldown > 0 && timeSinceLast < cooldown) {
                player.sendSystemMessage(Localization.getComponent("iridium.command.generic.cooldown", ChatFormatting.YELLOW, (cooldown - timeSinceLast)));
                return false;
            }
            return true;
        }).orElse(false);
    }

    private static boolean checkXpCost(ServerPlayer player) {
        int cost = Config.SUICIDE_XP_COST.get();
        if (cost > 0 && player.experienceLevel < cost) {
            player.sendSystemMessage(Localization.getComponent("iridium.command.generic.xp_insufficient", ChatFormatting.YELLOW, cost));
            return false;
        }
        return true;
    }
}
