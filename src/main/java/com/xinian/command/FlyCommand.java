package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.config.Config;
import com.xinian.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public class FlyCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandRegistry.registerCommandInfo("fly", "iridium.command.fly.description", Config.FLY_PERMISSION_LEVEL.get());

        dispatcher.register(Commands.literal("fly")
            .requires(source -> source.hasPermission(Config.FLY_PERMISSION_LEVEL.get()))
            .executes(FlyCommand::toggleFlight)
        );
    }

    private static int toggleFlight(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            
            player.getAbilities().mayfly = !player.getAbilities().mayfly;
            
            if (!player.getAbilities().mayfly) {
                player.getAbilities().flying = false;
            }

            player.onUpdateAbilities();

            if (player.getAbilities().mayfly) {
                player.sendSystemMessage(Localization.getComponent("iridium.command.fly.enabled", ChatFormatting.GREEN));
            } else {
                player.sendSystemMessage(Localization.getComponent("iridium.command.fly.disabled", ChatFormatting.RED));
            }

            return 1;

        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            return 0;
        }
    }
}
