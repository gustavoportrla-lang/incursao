package br.com.incursions.approach;

import br.com.incursions.collision.CollisionSystem;
import br.com.incursions.config.ModConfigs;
import br.com.incursions.core.Broadcast;
import br.com.incursions.core.IncursionData;
import br.com.incursions.core.Stage;
import net.minecraft.server.MinecraftServer;

/** 2. Aproximação progressiva das duas Terras. */
public final class ApproachSystem {
    public static int duration() {
        return ModConfigs.APPROACH_MINUTES.get() * 1200;
    }

    public static float progress(IncursionData d) {
        return switch (d.stage) {
            case DORMANT -> 0F;
            case SIGNS, APPROACH, CRITICAL -> Math.min(1F, d.ticks / (float) duration());
            case COLLISION -> 1F;
            case BATTLEWORLD -> d.secondaryTicks < 0 ? 0F : Math.min(1F, d.secondaryTicks / (float) duration());
        };
    }

    public static void tick(MinecraftServer server, IncursionData d) {
        d.ticks++;
        float p = progress(d);
        Stage next = p >= 0.75F ? Stage.CRITICAL : p >= 0.2F ? Stage.APPROACH : Stage.SIGNS;
        if (p >= 1F) {
            CollisionSystem.begin(server, d);
        } else if (next != d.stage) {
            d.stage = next;
            Broadcast.title(server, next == Stage.CRITICAL ? "incursions.alert.critical" : "incursions.alert.approach");
        }
    }

    private ApproachSystem() {}
}
