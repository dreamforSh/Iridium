package com.xinian.network;

import com.xinian.Iridium;
import com.xinian.network.packets.DeleteLocationPacket;
import com.xinian.network.packets.TeleportToLocationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class NetworkHandler {

    private static final String PROTOCOL_VERSION = "1.0";


    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Iridium.MODID, "main"), // channel name
            () -> PROTOCOL_VERSION,                     // protocol version supplier
            PROTOCOL_VERSION::equals,                   // client compatibility predicate
            PROTOCOL_VERSION::equals                    // server compatibility predicate
    );

    private static int packetId = 0;

    public static void register() {
        // Server to Client (S2C) packets

        // Client to Server (C2S) packets
        INSTANCE.registerMessage(packetId++,
                TeleportToLocationPacket.class,
                TeleportToLocationPacket::encode,
                TeleportToLocationPacket::new,
                TeleportToLocationPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
        INSTANCE.registerMessage(packetId++,
                DeleteLocationPacket.class,
                DeleteLocationPacket::encode,
                DeleteLocationPacket::new,
                DeleteLocationPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
    }

    // getInstance() 方法不再是必需的，因为可以直接访问 public 的 INSTANCE
    // public static SimpleChannel getInstance() {
    //     return INSTANCE;
    // }

    // Helper method to send a packet to a specific player
    public static <MSG> void sendToPlayer(ServerPlayer player, MSG message) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    // Helper method to send a packet to the server
    public static <MSG> void sendToServer(MSG message) {
        INSTANCE.sendToServer(message);
    }
}
