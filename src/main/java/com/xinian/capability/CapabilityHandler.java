package com.xinian.capability;

import com.xinian.Iridium;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * This class is responsible for attaching our capability to the player entity.
 */
@Mod.EventBusSubscriber(modid = Iridium.MODID)
public class CapabilityHandler {

    private static final ResourceLocation TELEPORT_DATA_CAPABILITY_ID = new ResourceLocation(Iridium.MODID, "teleport_data");

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        // We only want to attach this to players
        if (event.getObject() instanceof Player) {
            // Attach our provider. This will be created once per player and persisted automatically.
            event.addCapability(TELEPORT_DATA_CAPABILITY_ID, new TeleportCapabilityProvider());
        }
    }
}
