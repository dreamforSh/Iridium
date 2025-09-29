package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.command.CommandRegistry.CommandInfo;
import com.xinian.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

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
                // 显示命令名称、描述和权限级别
                source.sendSuccess(() -> Localization.getComponent("iridium.command.help.entry",
                    ChatFormatting.AQUA,
                    info.name(),
                    Localization.getComponent(info.descriptionKey()).getString(),
                    ChatFormatting.GRAY,
                    info.permissionLevel()
                ), false);
            });

        return 1;
    }
}
