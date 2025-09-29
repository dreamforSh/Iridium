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

public class HealCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandRegistry.registerCommandInfo("heal", "iridium.command.heal.description", Config.HEAL_PERMISSION_LEVEL.get());

        dispatcher.register(Commands.literal("heal")
            .requires(source -> source.hasPermission(Config.HEAL_PERMISSION_LEVEL.get()))
            .executes(HealCommand::healPlayer)
        );
    }

    private static int healPlayer(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();

            player.setHealth(player.getMaxHealth());
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(5.0F);

            player.sendSystemMessage(Localization.getComponent("iridium.command.heal.success", ChatFormatting.GREEN));

            return 1;

        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            return 0;
        }
    }
}
