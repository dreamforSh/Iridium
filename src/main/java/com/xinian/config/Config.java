package com.xinian.config;

import com.xinian.Iridium;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

@Mod.EventBusSubscriber(modid = Iridium.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Config {

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    // --- Permissions ---
    public static final ForgeConfigSpec.IntValue TP_PERMISSION_LEVEL, FLY_PERMISSION_LEVEL, GOD_PERMISSION_LEVEL, HEAL_PERMISSION_LEVEL, FEED_PERMISSION_LEVEL, TOP_PERMISSION_LEVEL, BACK_PERMISSION_LEVEL;

    // --- Cooldowns ---
    public static final ForgeConfigSpec.IntValue HOME_COOLDOWN, BACK_COOLDOWN, TPA_COOLDOWN, RTP_COOLDOWN, SPAWN_COOLDOWN, WARP_COOLDOWN, SUICIDE_COOLDOWN, TOP_COOLDOWN;

    // --- Costs ---
    public static final ForgeConfigSpec.IntValue HOME_XP_COST, BACK_XP_COST, TPA_XP_COST, RTP_XP_COST, SPAWN_XP_COST, WARP_XP_COST, SUICIDE_XP_COST, TOP_XP_COST;

    // --- TPA Settings ---
    public static final ForgeConfigSpec.IntValue TPA_REQUEST_TIMEOUT;
    public static final ForgeConfigSpec.BooleanValue ENABLE_TPACCEPT_TPDENY;

    // --- RTP Settings ---
    public static final ForgeConfigSpec.IntValue RTP_MAX_RANGE, RTP_MIN_RANGE;

    static {
        BUILDER.comment("Permission Settings").push("permissions");
        TP_PERMISSION_LEVEL = BUILDER.comment("Permission level for /tp command.").defineInRange("tpPermissionLevel", 2, 0, 4);
        FLY_PERMISSION_LEVEL = BUILDER.comment("Permission level for /fly command.").defineInRange("flyPermissionLevel", 2, 0, 4);
        GOD_PERMISSION_LEVEL = BUILDER.comment("Permission level for /god command.").defineInRange("godPermissionLevel", 2, 0, 4);
        HEAL_PERMISSION_LEVEL = BUILDER.comment("Permission level for /heal command.").defineInRange("healPermissionLevel", 2, 0, 4);
        FEED_PERMISSION_LEVEL = BUILDER.comment("Permission level for /feed command.").defineInRange("feedPermissionLevel", 2, 0, 4);
        TOP_PERMISSION_LEVEL = BUILDER.comment("Permission level for /top command.").defineInRange("topPermissionLevel", 2, 0, 4);
        BACK_PERMISSION_LEVEL = BUILDER.comment("Permission level for /back command.").defineInRange("backPermissionLevel", 2, 0, 4);
        BUILDER.pop();

        BUILDER.comment("Cooldown Settings").push("cooldowns");
        HOME_COOLDOWN = BUILDER.comment("Cooldown in seconds for /home.").defineInRange("homeCooldown", 10, 0, Integer.MAX_VALUE);
        BACK_COOLDOWN = BUILDER.comment("Cooldown in seconds for /tp back.").defineInRange("backCooldown", 10, 0, Integer.MAX_VALUE);
        TPA_COOLDOWN = BUILDER.comment("Cooldown in seconds for /tpa.").defineInRange("tpaCooldown", 10, 0, Integer.MAX_VALUE);
        RTP_COOLDOWN = BUILDER.comment("Cooldown in seconds for /rtp.").defineInRange("rtpCooldown", 300, 0, Integer.MAX_VALUE);
        SPAWN_COOLDOWN = BUILDER.comment("Cooldown in seconds for /spawn.").defineInRange("spawnCooldown", 60, 0, Integer.MAX_VALUE);
        WARP_COOLDOWN = BUILDER.comment("Cooldown in seconds for /warp.").defineInRange("warpCooldown", 60, 0, Integer.MAX_VALUE);
        SUICIDE_COOLDOWN = BUILDER.comment("Cooldown in seconds for /suicide.").defineInRange("suicideCooldown", 60, 0, Integer.MAX_VALUE);
        TOP_COOLDOWN = BUILDER.comment("Cooldown in seconds for /top.").defineInRange("topCooldown", 120, 0, Integer.MAX_VALUE);
        BUILDER.pop();

        BUILDER.comment("XP Cost Settings").push("costs");
        HOME_XP_COST = BUILDER.comment("XP level cost for /home.").defineInRange("homeXpCost", 0, 0, Integer.MAX_VALUE);
        BACK_XP_COST = BUILDER.comment("XP level cost for /tp back.").defineInRange("backXpCost", 0, 0, Integer.MAX_VALUE);
        TPA_XP_COST = BUILDER.comment("XP level cost for /tpa.").defineInRange("tpaXpCost", 0, 0, Integer.MAX_VALUE);
        RTP_XP_COST = BUILDER.comment("XP level cost for /rtp.").defineInRange("rtpXpCost", 10, 0, Integer.MAX_VALUE);
        SPAWN_XP_COST = BUILDER.comment("XP level cost for /spawn.").defineInRange("spawnXpCost", 5, 0, Integer.MAX_VALUE);
        WARP_XP_COST = BUILDER.comment("XP level cost for /warp.").defineInRange("warpXpCost", 5, 0, Integer.MAX_VALUE);
        SUICIDE_XP_COST = BUILDER.comment("XP level cost for /suicide.").defineInRange("suicideXpCost", 0, 0, Integer.MAX_VALUE);
        TOP_XP_COST = BUILDER.comment("XP level cost for /top.").defineInRange("topXpCost", 20, 0, Integer.MAX_VALUE);
        BUILDER.pop();

        BUILDER.comment("TPA Specific Settings").push("tpa");
        TPA_REQUEST_TIMEOUT = BUILDER.comment("Time in seconds before a TPA request expires.").defineInRange("requestTimeout", 60, 0, Integer.MAX_VALUE);
        ENABLE_TPACCEPT_TPDENY = BUILDER.comment("Enable or disable /tpaccept and /tpdeny commands.").define("enableTpAcceptTpDeny", true);
        BUILDER.pop();

        BUILDER.comment("Random Teleport (RTP) Settings").push("rtp");
        RTP_MAX_RANGE = BUILDER.comment("Maximum coordinate for /rtp.").defineInRange("rtpMaxRange", 5000, 100, 100000);
        RTP_MIN_RANGE = BUILDER.comment("Minimum distance from origin (0,0) for /rtp.").defineInRange("rtpMinRange", 100, 0, 50000);
        BUILDER.pop();
    }

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {}
}
