package br.com.incursions.detection;

import br.com.incursions.config.ModConfigs;
import br.com.incursions.core.Broadcast;
import br.com.incursions.core.IncursionData;
import br.com.incursions.core.Stage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;

/** 1. Decide quando uma incursão começa. */
public final class DetectionSystem {
    public static void tick(MinecraftServer server, IncursionData data) {
        if (++data.ticks >= ModConfigs.DELAY_MINUTES.get() * 1200) start(server, data);
    }

    public static void start(MinecraftServer server, IncursionData data) {
        data.stage = Stage.SIGNS;
        data.ticks = 0;
        data.azimuth = RandomSource.create().nextFloat() * 360F;
        data.setDirty();
        Broadcast.title(server, "incursions.alert.detected");
    }

    private DetectionSystem() {}
}
