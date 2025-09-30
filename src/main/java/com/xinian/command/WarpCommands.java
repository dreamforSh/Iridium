package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.config.Config;
import com.xinian.capability.PlayerTeleportData;
import com.xinian.capability.TeleportCapability;
import com.xinian.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;

public class WarpCommands {

    private static final File WARPS_FILE = new File("F:/doc/Iridium/warps.properties");

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandRegistry.registerCommandInfo("setwarp", "iridium.command.setwarp.description", 2);
        CommandRegistry.registerCommandInfo("delwarp", "iridium.command.delwarp.description", 2);
        CommandRegistry.registerCommandInfo("warp", "iridium.command.warp.description", 0);
        CommandRegistry.registerCommandInfo("warp list", "iridium.command.warplist.description", 0);

        dispatcher.register(Commands.literal("setwarp")
            .requires(source -> source.hasPermission(2))
            .then(Commands.argument("name", StringArgumentType.word()).executes(WarpCommands::setWarp))
        );

        dispatcher.register(Commands.literal("delwarp")
            .requires(source -> source.hasPermission(2))
            .then(Commands.argument("name", StringArgumentType.word()).executes(WarpCommands::deleteWarp))
        );

        dispatcher.register(Commands.literal("warp")
            .requires(source -> source.hasPermission(0))
            .then(Commands.argument("name", StringArgumentType.word()).executes(WarpCommands::teleportToWarp))
            .then(Commands.literal("list").executes(WarpCommands::listWarps))
        );
    }

    private static int setWarp(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            String warpName = StringArgumentType.getString(context, "name").toLowerCase();
            PlayerTeleportData.Location location = new PlayerTeleportData.Location(player.position(), player.level().dimension());

            Map<String, PlayerTeleportData.Location> warps = loadWarps();
            warps.put(warpName, location);
            saveWarps(warps);

            player.sendSystemMessage(Localization.getComponent("iridium.command.setwarp.success", ChatFormatting.GREEN, warpName));
        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
        }
        return 1;
    }

    private static int deleteWarp(CommandContext<CommandSourceStack> context) {
        try {
            String warpName = StringArgumentType.getString(context, "name").toLowerCase();
            Map<String, PlayerTeleportData.Location> warps = loadWarps();

            if (warps.remove(warpName) != null) {
                saveWarps(warps);
                context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.delwarp.success", ChatFormatting.GREEN, warpName), true);
            } else {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.delwarp.failure", ChatFormatting.RED, warpName));
            }
        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
        }
        return 1;
    }

    private static int listWarps(CommandContext<CommandSourceStack> context) {
        try {
            Map<String, PlayerTeleportData.Location> warps = loadWarps();
            if (warps.isEmpty()) {
                context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.warps.no_warps", ChatFormatting.RED), false);
                return 1;
            }

            context.getSource().sendSuccess(() -> Localization.getComponent("iridium.command.warps.header", ChatFormatting.GREEN), false);
            warps.keySet().stream().sorted().forEach(name -> {
                PlayerTeleportData.Location loc = warps.get(name);
                String dimName = loc.dimension().location().getPath();
                String coords = String.format(" (%.0f, %.0f, %.0f)", loc.pos().x(), loc.pos().y(), loc.pos().z());

                MutableComponent combinedWarpInfo = Component.literal(name)
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(" [" + dimName + coords + "]").withStyle(ChatFormatting.GRAY));

                MutableComponent hoverText = Component.literal("Dimension: " + dimName + "\n")
                    .append(String.format("Coords: (%.0f, %.0f, %.0f)", loc.pos().x(), loc.pos().y(), loc.pos().z()))
                    .append(Component.literal("\nClick to teleport to " + name).withStyle(ChatFormatting.GREEN));

                combinedWarpInfo.setStyle(combinedWarpInfo.getStyle()
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/warp " + name))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hoverText)));

                MutableComponent deleteButton = Component.literal(" [DEL]")
                    .setStyle(Style.EMPTY
                        .withColor(ChatFormatting.RED)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/delwarp " + name))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to delete " + name))));

                MutableComponent dashComponent = Component.literal("- ");
                dashComponent.setStyle(Style.EMPTY.withColor(ChatFormatting.WHITE));

                context.getSource().sendSuccess(() -> Component.empty()
                    .append(dashComponent)
                    .append(combinedWarpInfo)
                    .append(deleteButton), false);
            });

        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
        }
        return 1;
    }

    private static int teleportToWarp(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer player = context.getSource().getPlayerOrException();
                String warpName = StringArgumentType.getString(context, "name").toLowerCase();

                Map<String, PlayerTeleportData.Location> warps = loadWarps();
                PlayerTeleportData.Location warpLoc = warps.get(warpName);

                if (warpLoc == null) {
                    player.sendSystemMessage(Localization.getComponent("iridium.command.warp.not_found", ChatFormatting.RED, warpName));
                    return;
                }

                if (!CommandRegistry.canBypassChecks(player)) {
                    if (!checkCooldown(player) || !checkXpCost(player)) {
                        return; // Checks failed
                    }
                }

                ServerLevel targetLevel = player.getServer().getLevel(warpLoc.dimension());
                if (targetLevel == null) {
                    player.sendSystemMessage(Localization.getComponent("iridium.command.warp.dimension_not_found", ChatFormatting.RED));
                    return;
                }

                if (!CommandRegistry.canBypassChecks(player)) {
                    player.giveExperienceLevels(-Config.WARP_XP_COST.get());
                    player.getCapability(TeleportCapability.INSTANCE).ifPresent(data -> data.setLastWarpTeleportTime(System.currentTimeMillis()));
                }
                CommandRegistry.recordLastLocation(player);

                player.getServer().execute(() -> {
                    player.teleportTo(targetLevel, warpLoc.pos().x, warpLoc.pos().y, warpLoc.pos().z, player.getYRot(), player.getXRot());
                    player.sendSystemMessage(Localization.getComponent("iridium.command.warp.success", ChatFormatting.GREEN, warpName));
                });

            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    private static boolean checkCooldown(ServerPlayer player) {
        return player.getCapability(TeleportCapability.INSTANCE).map(data -> {
            long timeSinceLast = (System.currentTimeMillis() - data.getLastWarpTeleportTime()) / 1000;
            int cooldown = Config.WARP_COOLDOWN.get();
            if (timeSinceLast < cooldown) {
                player.sendSystemMessage(Localization.getComponent("iridium.command.generic.cooldown", ChatFormatting.YELLOW, (cooldown - timeSinceLast)));
                return false;
            }
            return true;
        }).orElse(false);
    }

    private static boolean checkXpCost(ServerPlayer player) {
        int cost = Config.WARP_XP_COST.get();
        if (player.experienceLevel < cost) {
            player.sendSystemMessage(Localization.getComponent("iridium.command.generic.xp_insufficient", ChatFormatting.YELLOW, cost));
            return false;
        }
        return true;
    }

    private static Map<String, PlayerTeleportData.Location> loadWarps() throws IOException {
        Map<String, PlayerTeleportData.Location> warps = new HashMap<>();
        if (!WARPS_FILE.exists()) {
            return warps;
        }
        Properties props = new Properties();
        try (FileReader reader = new FileReader(WARPS_FILE)) {
            props.load(reader);
        }

        for (String key : props.stringPropertyNames()) {
            String value = props.getProperty(key);
            String[] parts = value.split(",");
            if (parts.length == 4) {
                double x = Double.parseDouble(parts[0]);
                double y = Double.parseDouble(parts[1]);
                double z = Double.parseDouble(parts[2]);
                ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(parts[3]));
                warps.put(key, new PlayerTeleportData.Location(new Vec3(x, y, z), dim));
            }
        }
        return warps;
    }

    private static void saveWarps(Map<String, PlayerTeleportData.Location> warps) throws IOException {
        Properties props = new Properties();
        warps.forEach((name, loc) -> {
            String value = String.join(",",
                String.valueOf(loc.pos().x),
                String.valueOf(loc.pos().y),
                String.valueOf(loc.pos().z),
                loc.dimension().location().toString()
            );
            props.setProperty(name, value);
        });

        try (FileWriter writer = new FileWriter(WARPS_FILE)) {
            props.store(writer, "Server Warp Locations");
        }
    }
}
