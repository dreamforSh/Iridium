package com.xinian.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// Import the common LocationType enum
import com.xinian.network.packets.LocationType;

public class TeleportToLocationPacket {
    private final String name;
    private final LocationType type;

    public TeleportToLocationPacket(String name, LocationType type) {
        this.name = name;
        this.type = type;
    }

    public TeleportToLocationPacket(FriendlyByteBuf buf) {
        this.name = buf.readUtf();
        this.type = buf.readEnum(LocationType.class);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(name);
        buf.writeEnum(type);
    }

    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            // This code runs on the server thread
            ServerPlayer player = context.getSender();
            if (player != null) {
                if (type == LocationType.HOME) {
                    // Simulate command execution for /home <name>
                    player.getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack(), "home " + name);
                } else if (type == LocationType.WARP) {
                    // Simulate command execution for /warp <name>
                    player.getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack(), "warp " + name);
                }
            }
        });
        context.setPacketHandled(true);
    }
}
