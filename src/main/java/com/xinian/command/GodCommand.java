package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.config.Config;
import com.xinian.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class GodCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandRegistry.registerCommandInfo("god", "iridium.command.god.description", Config.GOD_PERMISSION_LEVEL.get());

        dispatcher.register(Commands.literal("god")
            .requires(source -> source.hasPermission(Config.GOD_PERMISSION_LEVEL.get()))
            .executes(GodCommand::toggleGodMode)
        );
    }

    private static int toggleGodMode(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();

            player.getAbilities().invulnerable = !player.getAbilities().invulnerable;

            player.onUpdateAbilities();

            if (player.getAbilities().invulnerable) {
                player.sendSystemMessage(Localization.getComponent("iridium.command.god.enabled", ChatFormatting.GREEN));
            } else {
                player.sendSystemMessage(Localization.getComponent("iridium.command.god.disabled", ChatFormatting.RED));
            }

            return 1;

        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            return 0;
        }
    }
}
