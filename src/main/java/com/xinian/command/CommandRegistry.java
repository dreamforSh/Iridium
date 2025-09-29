package com.xinian.command;

import com.mojang.brigadier.CommandDispatcher;
import com.xinian.Iridium;
import com.xinian.capability.PlayerTeleportData;
import com.xinian.capability.TeleportCapability;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * The main registry for all commands in the mod.
 * This class is responsible for calling the register methods of all individual command classes.
 */
@Mod.EventBusSubscriber(modid = Iridium.MODID)
public class CommandRegistry {

    // Record to hold command information
    public record CommandInfo(String name, String descriptionKey, int permissionLevel) {}

    private static final Map<String, CommandInfo> COMMAND_INFOS = new HashMap<>();

    /**
     * Registers command information.
     * @param name The name of the command (e.g., "home", "rtp").
     * @param descriptionKey The i18n key for the command's description.
     * @param permissionLevel The required permission level for the command.
     */
    public static void registerCommandInfo(String name, String descriptionKey, int permissionLevel) {
        COMMAND_INFOS.put(name, new CommandInfo(name, descriptionKey, permissionLevel));
    }

    /**
     * Returns an unmodifiable map of all registered command infos.
     * @return A map of command names to CommandInfo objects.
     */
    public static Map<String, CommandInfo> getCommandInfos() {
        return Collections.unmodifiableMap(COMMAND_INFOS);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        // Register all command modules
        TpCommands.register(dispatcher);
        HomeCommands.register(dispatcher);
        TpaCommands.register(dispatcher);
        RtpCommand.register(dispatcher);
        SpawnCommand.register(dispatcher);
        WarpCommands.register(dispatcher);
        HatCommand.register(dispatcher);
        FlyCommand.register(dispatcher);
        GodCommand.register(dispatcher);
        HealCommand.register(dispatcher);
        SuicideCommand.register(dispatcher);
        TopCommand.register(dispatcher);
        FeedCommand.register(dispatcher);
        HelpCommand.register(dispatcher); // Add HelpCommand registration
    }

    /**
     * A helper method to record the player's last location before a teleport.
     * Accessible by all command classes.
     * @param player The player whose location is to be recorded.
     */
    public static void recordLastLocation(ServerPlayer player) {
        player.getCapability(TeleportCapability.INSTANCE).ifPresent(data -> {
            var location = new PlayerTeleportData.Location(player.position(), player.level().dimension());
            data.setLastPosition(location);
        });
    }

    /**
     * A helper method to check if a player can bypass cooldowns and costs.
     * @param player The player to check.
     * @return True if the player is in creative mode or has op-level permissions.
     */
    public static boolean canBypassChecks(ServerPlayer player) {
        // Players in creative mode or with permission level 2 (default OP) or higher can bypass checks.
        return player.isCreative() || player.hasPermissions(2);
    }
}
