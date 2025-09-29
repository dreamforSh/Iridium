package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.xinian.config.Config;
import com.xinian.capability.PlayerTeleportData;
import com.xinian.capability.TeleportCapability;
import com.xinian.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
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
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;

public class SpawnCommand {

    private static final File SPAWN_FILE = new File("F:/doc/Iridium/spawn_location.properties");

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandRegistry.registerCommandInfo("setspawn", "iridium.command.setspawn.description", 2);
        CommandRegistry.registerCommandInfo("spawn", "iridium.command.spawn.description", 0);

        dispatcher.register(Commands.literal("setspawn")
            .requires(source -> source.hasPermission(2))
            .executes(SpawnCommand::setSpawn)
        );

        dispatcher.register(Commands.literal("spawn")
            .requires(source -> source.hasPermission(0))
            .executes(SpawnCommand::teleportToSpawn)
        );
    }

    private static int setSpawn(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            PlayerTeleportData.Location location = new PlayerTeleportData.Location(player.position(), player.level().dimension());

            saveSpawnLocation(location);

            player.sendSystemMessage(Localization.getComponent("iridium.command.setspawn.success", ChatFormatting.GREEN));
        } catch (Exception e) {
            context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
        }
        return 1;
    }

    private static int teleportToSpawn(CommandContext<CommandSourceStack> context) {
        CompletableFuture.runAsync(() -> {
            try {
                ServerPlayer player = context.getSource().getPlayerOrException();

                Optional<PlayerTeleportData.Location> spawnLocOpt = loadSpawnLocation();
                if (spawnLocOpt.isEmpty()) {
                    player.sendSystemMessage(Localization.getComponent("iridium.command.spawn.not_set", ChatFormatting.RED));
                    return;
                }

                if (!CommandRegistry.canBypassChecks(player)) {
                    if (!checkCooldown(player) || !checkXpCost(player)) {
                        return; // Checks failed
                    }
                }

                PlayerTeleportData.Location spawnLoc = spawnLocOpt.get();
                ServerLevel targetLevel = player.getServer().getLevel(spawnLoc.dimension());
                if (targetLevel == null) {
                    player.sendSystemMessage(Localization.getComponent("iridium.command.spawn.dimension_not_found", ChatFormatting.RED));
                    return;
                }

                if (!CommandRegistry.canBypassChecks(player)) {
                    player.giveExperienceLevels(-Config.SPAWN_XP_COST.get());
                    player.getCapability(TeleportCapability.INSTANCE).ifPresent(data -> data.setLastSpawnTeleportTime(System.currentTimeMillis()));
                }
                CommandRegistry.recordLastLocation(player);

                player.getServer().execute(() -> {
                    player.teleportTo(targetLevel, spawnLoc.pos().x, spawnLoc.pos().y, spawnLoc.pos().z, player.getYRot(), player.getXRot());
                    player.sendSystemMessage(Localization.getComponent("iridium.command.spawn.success", ChatFormatting.GREEN));
                });

            } catch (Exception e) {
                context.getSource().sendFailure(Localization.getComponent("iridium.command.generic.error", ChatFormatting.RED, e.getMessage()));
            }
        });
        return 1;
    }

    private static boolean checkCooldown(ServerPlayer player) {
        return player.getCapability(TeleportCapability.INSTANCE).map(data -> {
            long timeSinceLast = (System.currentTimeMillis() - data.getLastSpawnTeleportTime()) / 1000;
            int cooldown = Config.SPAWN_COOLDOWN.get();
            if (cooldown > 0 && timeSinceLast < cooldown) {
                player.sendSystemMessage(Localization.getComponent("iridium.command.generic.cooldown", ChatFormatting.YELLOW, (cooldown - timeSinceLast)));
                return false;
            }
            return true;
        }).orElse(false);
    }

    private static boolean checkXpCost(ServerPlayer player) {
        int cost = Config.SPAWN_XP_COST.get();
        if (cost > 0 && player.experienceLevel < cost) {
            player.sendSystemMessage(Localization.getComponent("iridium.command.generic.xp_insufficient", ChatFormatting.YELLOW, cost));
            return false;
        }
        return true;
    }

    private static void saveSpawnLocation(PlayerTeleportData.Location location) throws IOException {
        Properties props = new Properties();
        props.setProperty("x", String.valueOf(location.pos().x()));
        props.setProperty("y", String.valueOf(location.pos().y()));
        props.setProperty("z", String.valueOf(location.pos().z()));
        props.setProperty("dimension", location.dimension().location().toString());
        try (FileWriter writer = new FileWriter(SPAWN_FILE)) {
            props.store(writer, "Server Spawn Location");
        }
    }

    private static Optional<PlayerTeleportData.Location> loadSpawnLocation() throws IOException {
        if (!SPAWN_FILE.exists()) {
            return Optional.empty();
        }
        Properties props = new Properties();
        try (FileReader reader = new FileReader(SPAWN_FILE)) {
            props.load(reader);
            double x = Double.parseDouble(props.getProperty("x"));
            double y = Double.parseDouble(props.getProperty("y"));
            double z = Double.parseDouble(props.getProperty("z"));
            ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(props.getProperty("dimension")));
            return Optional.of(new PlayerTeleportData.Location(new Vec3(x, y, z), dim));
        }
    }
}
