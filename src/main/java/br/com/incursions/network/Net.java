package br.com.incursions.network;

import br.com.incursions.IncursionsMod;
import br.com.incursions.client.ClientState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

/** 8. Sincronização multiplayer (o servidor é a autoridade). */
public final class Net {
    private static SimpleChannel channel;

    public static void register() {
        channel = ChannelBuilder.named(IncursionsMod.id("main")).networkProtocolVersion(1).simpleChannel();
        channel.messageBuilder(StatePacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StatePacket::encode)
                .decoder(StatePacket::decode)
                .consumerMainThread((packet, context) -> ClientState.accept(packet))
                .add();
    }

    public static void send(ServerPlayer player, StatePacket packet) {
        channel.send(packet, PacketDistributor.PLAYER.with(player));
    }

    private Net() {}
}
