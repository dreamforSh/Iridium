package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class HatCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandRegistry.registerCommandInfo("hat", "iridium.command.hat.description", 0);

        dispatcher.register(Commands.literal("hat")
            .requires(source -> source.hasPermission(0))
            .executes(HatCommand::execute)
        );
    }

    private static int execute(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            ItemStack mainHandItem = player.getMainHandItem();
            ItemStack headItem = player.getItemBySlot(EquipmentSlot.HEAD);

            if (mainHandItem.isEmpty()) {
                player.sendSystemMessage(Localization.getComponent("iridium.command.hat.no_item_in_hand", ChatFormatting.RED));
                return 0;
            }

            // Swap items
            player.setItemSlot(EquipmentSlot.HEAD, mainHandItem.copy());
            player.setItemSlot(EquipmentSlot.MAINHAND, headItem.copy());

            player.sendSystemMessage(Localization.getComponent("iridium.command.hat.success", ChatFormatting.GREEN));
            return 1;

        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            return 0;
        }
    }
}
