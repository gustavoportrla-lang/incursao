package br.com.incursions.core;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class Broadcast {
    public static void title(MinecraftServer server, String key) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(key + ".sub")));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(key)));
        }
        server.getPlayerList().broadcastSystemMessage(Component.translatable(key + ".sub"), false);
    }

    private Broadcast() {}
}
