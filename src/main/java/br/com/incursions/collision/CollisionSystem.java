package br.com.incursions.collision;

import br.com.incursions.battleworld.BattleworldSystem;
import br.com.incursions.config.ModConfigs;
import br.com.incursions.core.Broadcast;
import br.com.incursions.core.IncursionData;
import br.com.incursions.core.Stage;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** 4. Sequência da colisão dimensional. */
public final class CollisionSystem {
    public static int duration() {
        return ModConfigs.CINEMATICS.get() ? 600 : 60;
    }

    public static void begin(MinecraftServer server, IncursionData d) {
        d.stage = Stage.COLLISION;
        d.ticks = 0;
        d.setDirty();
        Broadcast.title(server, "incursions.alert.collision");
        server.overworld().setWeatherParameters(0, 1200, true, true);
    }

    public static void tick(MinecraftServer server, IncursionData d) {
        int t = ++d.ticks;
        if (ModConfigs.CINEMATICS.get()) cinematic(server, t);
        if (t >= duration()) BattleworldSystem.create(server, d);
    }

    private static void cinematic(MinecraftServer server, int t) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            ServerLevel level = p.serverLevel();
            if (t % 20 == 0) {
                level.playSound(null, p.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.AMBIENT, 2F, 0.4F);
            }
            if (t % 5 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 8, p.getZ(), 40, 16, 8, 16, 0.2);
            }
            if (t == 400) level.playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.AMBIENT, 3F, 0.5F);
            if (t == 520) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0));
        }
    }

    private CollisionSystem() {}
}
