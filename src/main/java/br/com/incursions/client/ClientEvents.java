package br.com.incursions.client;

import br.com.incursions.IncursionsMod;
import br.com.incursions.core.Stage;
import br.com.incursions.registry.ModRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Efeitos visuais: segunda Terra, tremor de câmera e distorção da névoa. */
@Mod.EventBusSubscriber(modid = IncursionsMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientEvents {
    private static final int ENTITY_ID = -73125;
    private static SecondEarthEntity planet;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            planet = null;
            return;
        }
        ClientState.shownProgress += (ClientState.progress - ClientState.shownProgress) * 0.05F;
        boolean visible = ClientState.progress > 0
                && (level.dimension() == Level.OVERWORLD || level.dimension().location().getNamespace().equals(IncursionsMod.MODID));
        if (!visible) {
            if (planet != null) planet.discard();
            planet = null;
            return;
        }
        if (planet == null || planet.isRemoved() || planet.level() != level) {
            planet = new SecondEarthEntity(ModRegistry.SECOND_EARTH.get(), level);
            planet.setId(ENTITY_ID);
            planet.setPos(mc.player.position());
            level.addEntity(planet);
        }
        planet.setPos(mc.player.position());
    }

    private static float shake() {
        if (!ClientState.cinematics) return 0;
        if (ClientState.stage == Stage.COLLISION.ordinal()) return 3F;
        float p = ClientState.shownProgress;
        return p > 0.75F ? (p - 0.75F) * 3F : 0;
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        float s = shake();
        if (s <= 0) return;
        double t = System.currentTimeMillis() / 35.0;
        event.setPitch(event.getPitch() + (float) Math.sin(t * 1.3) * s * 0.5F);
        event.setRoll(event.getRoll() + (float) Math.sin(t) * s);
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.ComputeFogColor event) {
        float p = ClientState.shownProgress;
        if (p <= 0) return;
        float k = p * 0.7F;
        event.setRed(event.getRed() * (1 - k) + 0.55F * k);
        event.setGreen(event.getGreen() * (1 - k) + 0.08F * k);
        event.setBlue(event.getBlue() * (1 - k) + 0.45F * k);
        if (ClientState.cinematics && ClientState.stage == Stage.COLLISION.ordinal()
                && ClientState.collisionTicks > 500) {
            event.setRed(1F);
            event.setGreen(1F);
            event.setBlue(1F);
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientState.reset();
        planet = null;
    }
}
