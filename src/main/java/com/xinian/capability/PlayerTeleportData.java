package com.xinian.capability;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerTeleportData {

    public record Location(Vec3 pos, ResourceKey<Level> dimension) {}

    private final Map<String, Location> homes = new HashMap<>();
    private Location lastPosition;
    private UUID teleportRequester;
    private long teleportRequestTime;

    // New fields for /tpahere functionality
    private boolean isTpaHereRequest; // true for /tpahere, false for /tpa
    private double requesterX, requesterY, requesterZ;
    private float requesterYRot, requesterXRot;
    private ResourceKey<Level> requesterDimension;

    // Cooldown timestamps
    private long lastHomeTeleportTime;
    private long lastBackTeleportTime;
    private long lastTpaTeleportTime;
    private long lastRtpTeleportTime;
    private long lastSpawnTeleportTime;
    private long lastWarpTeleportTime;
    private long lastSuicideTime;
    private long lastTopTeleportTime;

    // --- Getters and Setters ---
    @Nullable public Location getHome(String name) { return homes.get(name.toLowerCase()); }
    public void setHome(String name, Location location) { homes.put(name.toLowerCase(), location); }
    public boolean removeHome(String name) { return homes.remove(name.toLowerCase()) != null; }
    public Map<String, Location> getHomes() { return homes; }
    @Nullable public Location getLastPosition() { return lastPosition; }
    public void setLastPosition(@Nullable Location lastPosition) { this.lastPosition = lastPosition; }
    @Nullable public UUID getTeleportRequester() { return teleportRequester; }
    public void setTeleportRequester(@Nullable UUID teleportRequester) {
        this.teleportRequester = teleportRequester;
        // Reset /tpahere related data when the request is cleared
        if (teleportRequester == null) {
            this.teleportRequestTime = 0;
            this.isTpaHereRequest = false;
            this.requesterX = 0;
            this.requesterY = 0;
            this.requesterZ = 0;
            this.requesterYRot = 0;
            this.requesterXRot = 0;
            this.requesterDimension = Level.OVERWORLD; // Default to overworld
        }
    }
    public long getTeleportRequestTime() { return teleportRequestTime; }
    public void setTeleportRequestTime(long time) { this.teleportRequestTime = time; }

    // Getters and Setters for new /tpahere fields
    public void setTeleportRequestType(boolean isTpaHereRequest) { this.isTpaHereRequest = isTpaHereRequest; }
    public boolean isTpaHereRequest() { return isTpaHereRequest; }
    public void setRequesterLocation(double x, double y, double z, float yRot, float xRot, ResourceKey<Level> dimension) {
        this.requesterX = x;
        this.requesterY = y;
        this.requesterZ = z;
        this.requesterYRot = yRot;
        this.requesterXRot = xRot;
        this.requesterDimension = dimension;
    }
    public double getRequesterX() { return requesterX; }
    public double getRequesterY() { return requesterY; }
    public double getRequesterZ() { return requesterZ; }
    public float getRequesterYRot() { return requesterYRot; }
    public float getRequesterXRot() { return requesterXRot; }
    public ResourceKey<Level> getRequesterDimension() { return requesterDimension; }

    public long getLastHomeTeleportTime() { return lastHomeTeleportTime; }
    public void setLastHomeTeleportTime(long time) { this.lastHomeTeleportTime = time; }
    public long getLastBackTeleportTime() { return lastBackTeleportTime; }
    public void setLastBackTeleportTime(long time) { this.lastBackTeleportTime = time; }
    public long getLastTpaTeleportTime() { return lastTpaTeleportTime; }
    public void setLastTpaTeleportTime(long time) { this.lastTpaTeleportTime = time; }
    public long getLastRtpTeleportTime() { return lastRtpTeleportTime; }
    public void setLastRtpTeleportTime(long time) { this.lastRtpTeleportTime = time; }
    public long getLastSpawnTeleportTime() { return lastSpawnTeleportTime; }
    public void setLastSpawnTeleportTime(long time) { this.lastSpawnTeleportTime = time; }
    public long getLastWarpTeleportTime() { return lastWarpTeleportTime; }
    public void setLastWarpTeleportTime(long time) { this.lastWarpTeleportTime = time; }
    public long getLastSuicideTime() { return lastSuicideTime; }
    public void setLastSuicideTime(long time) { this.lastSuicideTime = time; }
    public long getLastTopTeleportTime() { return lastTopTeleportTime; }
    public void setLastTopTeleportTime(long time) { this.lastTopTeleportTime = time; }

    // --- NBT Serialization ---
    public CompoundTag saveNBTData() {
        CompoundTag nbt = new CompoundTag();
        CompoundTag homesTag = new CompoundTag();
        homes.forEach((name, loc) -> homesTag.put(name, saveLocation(loc)));
        nbt.put("homes", homesTag);

        if (lastPosition != null) nbt.put("lastPosition", saveLocation(lastPosition));
        if (teleportRequester != null) {
            nbt.putUUID("teleportRequester", teleportRequester);
            nbt.putLong("teleportRequestTime", teleportRequestTime);
            // Save new /tpahere fields
            nbt.putBoolean("isTpaHereRequest", isTpaHereRequest);
            nbt.putDouble("requesterX", requesterX);
            nbt.putDouble("requesterY", requesterY);
            nbt.putDouble("requesterZ", requesterZ);
            nbt.putFloat("requesterYRot", requesterYRot);
            nbt.putFloat("requesterXRot", requesterXRot);
            nbt.putString("requesterDimension", requesterDimension.location().toString());
        }

        nbt.putLong("lastHomeTeleportTime", lastHomeTeleportTime);
        nbt.putLong("lastBackTeleportTime", lastBackTeleportTime);
        nbt.putLong("lastTpaTeleportTime", lastTpaTeleportTime);
        nbt.putLong("lastRtpTeleportTime", lastRtpTeleportTime);
        nbt.putLong("lastSpawnTeleportTime", lastSpawnTeleportTime);
        nbt.putLong("lastWarpTeleportTime", lastWarpTeleportTime);
        nbt.putLong("lastSuicideTime", lastSuicideTime);
        nbt.putLong("lastTopTeleportTime", lastTopTeleportTime);

        return nbt;
    }

    public void loadNBTData(CompoundTag nbt) {
        if (nbt.contains("homes")) {
            CompoundTag homesTag = nbt.getCompound("homes");
            homes.clear();
            homesTag.getAllKeys().forEach(name -> homes.put(name, loadLocation(homesTag.getCompound(name))));
        }

        this.lastPosition = nbt.contains("lastPosition") ? loadLocation(nbt.getCompound("lastPosition")) : null;

        this.teleportRequester = nbt.hasUUID("teleportRequester") ? nbt.getUUID("teleportRequester") : null;
        if (this.teleportRequester != null) {
            this.teleportRequestTime = nbt.getLong("teleportRequestTime");
            // Load new /tpahere fields (with defaults for backward compatibility)
            this.isTpaHereRequest = nbt.getBoolean("isTpaHereRequest");
            this.requesterX = nbt.getDouble("requesterX");
            this.requesterY = nbt.getDouble("requesterY");
            this.requesterZ = nbt.getDouble("requesterZ");
            this.requesterYRot = nbt.getFloat("requesterYRot");
            this.requesterXRot = nbt.getFloat("requesterXRot");
            this.requesterDimension = nbt.contains("requesterDimension") ? ResourceKey.create(Registries.DIMENSION, new ResourceLocation(nbt.getString("requesterDimension"))) : Level.OVERWORLD;
        } else {
            // Ensure these are reset if no requester is loaded
            this.teleportRequestTime = 0;
            this.isTpaHereRequest = false;
            this.requesterX = 0;
            this.requesterY = 0;
            this.requesterZ = 0;
            this.requesterYRot = 0;
            this.requesterXRot = 0;
            this.requesterDimension = Level.OVERWORLD;
        }

        this.lastHomeTeleportTime = nbt.getLong("lastHomeTeleportTime");
        this.lastBackTeleportTime = nbt.getLong("lastBackTeleportTime");
        this.lastTpaTeleportTime = nbt.getLong("lastTpaTeleportTime");
        this.lastRtpTeleportTime = nbt.getLong("lastRtpTeleportTime");
        this.lastSpawnTeleportTime = nbt.getLong("lastSpawnTeleportTime");
        this.lastWarpTeleportTime = nbt.getLong("lastWarpTeleportTime");
        this.lastSuicideTime = nbt.getLong("lastSuicideTime");
        this.lastTopTeleportTime = nbt.getLong("lastTopTeleportTime");
    }

    private CompoundTag saveLocation(Location loc) {
        CompoundTag locTag = new CompoundTag();
        locTag.putDouble("x", loc.pos.x);
        locTag.putDouble("y", loc.pos.y);
        locTag.putDouble("z", loc.pos.z);
        locTag.putString("dimension", loc.dimension.location().toString());
        return locTag;
    }

    private Location loadLocation(CompoundTag locTag) {
        Vec3 pos = new Vec3(locTag.getDouble("x"), locTag.getDouble("y"), locTag.getDouble("z"));
        ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(locTag.getString("dimension")));
        return new Location(pos, dim);
    }
}
