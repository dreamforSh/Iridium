package com.xinian.capability;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;

public class TeleportCapability {

    /**
     * Defines the capability instance. This is how we will access our data from the player.
     */
    public static final Capability<PlayerTeleportData> INSTANCE = CapabilityManager.get(new CapabilityToken<>() {});

}
