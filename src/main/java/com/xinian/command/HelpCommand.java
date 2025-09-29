package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.command.CommandRegistry.CommandInfo;
import com.xinian.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;

import java.util.Comparator;
import java.util.Map;

public class HelpCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("iridium")
            .then(Commands.literal("help")
                .executes(HelpCommand::execute)
            )
        );
    }

    private static int execute(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        source.sendSuccess(() -> Localization.getComponent("iridium.command.help.title", ChatFormatting.GREEN), false);

        // 获取所有注册的命令信息
        Map<String, CommandInfo> commandInfos = CommandRegistry.getCommandInfos();

        commandInfos.values().stream()
            .filter(info -> source.hasPermission(info.permissionLevel())) // 只显示玩家可以使用的命令
            .sorted(Comparator.comparing(CommandInfo::name)) // 按字母顺序排序
            .forEach(info -> {
                Style commandStyle = Style.EMPTY
                    .withColor(ChatFormatting.AQUA)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/iridium " + info.name()))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to run /iridium " + info.name())));

                MutableComponent commandNameComponent = Component.literal("/iridium " + info.name()).setStyle(commandStyle);

                // 修复 descriptionComponent 的 withStyle 问题
                MutableComponent descriptionComponent = (MutableComponent) Localization.getComponent(info.descriptionKey());
                descriptionComponent.setStyle(Style.EMPTY.withColor(ChatFormatting.WHITE));

                // 修复 permissionComponent 的 withStyle 问题
                MutableComponent permissionComponent = Component.literal(" (Permission: " + info.permissionLevel() + ")");
                permissionComponent.setStyle(Style.EMPTY.withColor(ChatFormatting.GRAY));

                source.sendSuccess(() -> Component.empty()
                    .append(commandNameComponent)
                    .append(Component.literal(" - ").withStyle(ChatFormatting.WHITE))
                    .append(descriptionComponent)
                    .append(permissionComponent), false);
            });

        return 1;
    }
}
