package br.com.incursions.network;

import net.minecraft.network.FriendlyByteBuf;

public record StatePacket(int stage, float progress, float azimuth, int collisionTicks, boolean cinematics) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(stage);
        buf.writeFloat(progress);
        buf.writeFloat(azimuth);
        buf.writeVarInt(collisionTicks);
        buf.writeBoolean(cinematics);
    }

    public static StatePacket decode(FriendlyByteBuf buf) {
        return new StatePacket(buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readBoolean());
    }
}
