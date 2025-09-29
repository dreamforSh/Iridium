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

public class FeedCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandRegistry.registerCommandInfo("feed", "iridium.command.feed.description", Config.FEED_PERMISSION_LEVEL.get());

        dispatcher.register(Commands.literal("feed")
            .requires(source -> source.hasPermission(Config.FEED_PERMISSION_LEVEL.get()))
            .executes(FeedCommand::feedPlayer)
        );
    }

    private static int feedPlayer(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();

            // Set food and saturation to max
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(20.0F); // Max saturation

            player.sendSystemMessage(Localization.getComponent("iridium.command.feed.success", ChatFormatting.GREEN));

            return 1;

        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            return 0;
        }
    }
}
