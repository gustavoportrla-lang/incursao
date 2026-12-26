package br.com.incursions.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Arquivo gerado: config/incursions-common.toml */
public final class ModConfigs {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue DELAY_MINUTES, APPROACH_MINUTES, ANOMALY_SECONDS,
            REGION_SIZE, NEW_INCURSION_MINUTES;
    public static final ForgeConfigSpec.DoubleValue INTENSITY;
    public static final ForgeConfigSpec.BooleanValue NEW_INCURSIONS, CINEMATICS, ALTER_EARTH;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        DELAY_MINUTES = b.comment("Minutos até o início da incursão").defineInRange("delayMinutes", 20, 0, 10000);
        APPROACH_MINUTES = b.comment("Duração da aproximação (menor = mais rápida)").defineInRange("approachMinutes", 30, 1, 10000);
        ANOMALY_SECONDS = b.comment("Intervalo médio entre anomalias").defineInRange("anomalySeconds", 45, 5, 3600);
        INTENSITY = b.comment("Intensidade dos eventos").defineInRange("intensity", 1.0, 0.0, 3.0);
        REGION_SIZE = b.comment("Tamanho dos territórios em blocos (fixado no momento da colisão)").defineInRange("regionSize", 384, 128, 2048);
        NEW_INCURSIONS = b.define("newIncursions", true);
        NEW_INCURSION_MINUTES = b.defineInRange("newIncursionMinutes", 60, 1, 10000);
        CINEMATICS = b.comment("Sequências cinematográficas e tremor de câmera").define("cinematics", true);
        ALTER_EARTH = b.comment("Anomalias alteram blocos da Terra original (revertidos na colisão)").define("alterOriginalEarth", true);
        SPEC = b.build();
    }

    private ModConfigs() {}
}
