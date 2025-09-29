package com.xinian.capability;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * This class is the provider for our capability. It is responsible for creating, 
 * serializing, and providing the instance of our data object.
 */
public class TeleportCapabilityProvider implements ICapabilityProvider, INBTSerializable<CompoundTag> {

    private final PlayerTeleportData teleportData = new PlayerTeleportData();
    private final LazyOptional<PlayerTeleportData> optionalData = LazyOptional.of(() -> teleportData);

    @NotNull
    @Override
    public <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        // If the requested capability is our instance, return our data object
        if (cap == TeleportCapability.INSTANCE) {
            return optionalData.cast();
        }
        return LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        // This is called when the world is saved. We ask our data object to save itself.
        return teleportData.saveNBTData();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        // This is called when the world is loaded. We ask our data object to load itself.
        teleportData.loadNBTData(nbt);
    }
}
