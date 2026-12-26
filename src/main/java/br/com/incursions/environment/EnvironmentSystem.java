package br.com.incursions.environment;

import br.com.incursions.config.ModConfigs;
import br.com.incursions.core.IncursionData;
import br.com.incursions.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** 3. Anomalias, clima e pequenas alterações no ambiente. */
public final class EnvironmentSystem {
    private static final int MAX_CHANGES = 4000;

    public static void tick(MinecraftServer server, IncursionData data, float progress) {
        double intensity = ModConfigs.INTENSITY.get();
        if (progress <= 0 || intensity <= 0) return;
        ServerLevel level = server.overworld();
        RandomSource random = level.random;
        int interval = Math.max(20, (int) (ModConfigs.ANOMALY_SECONDS.get() * 20 * (1.2 - progress)));
        for (ServerPlayer player : level.players()) {
            if (random.nextInt(interval) != 0) continue;
            anomaly(level, player, data, progress, intensity, random);
        }
        if (progress > 0.6F && !level.isThundering() && random.nextInt(1200) == 0) {
            level.setWeatherParameters(0, 2400, true, true);
        }
    }

    private static void anomaly(ServerLevel level, ServerPlayer player, IncursionData data,
                                float progress, double intensity, RandomSource random) {
        BlockPos center = player.blockPosition().offset(random.nextInt(49) - 24, 0, random.nextInt(49) - 24);
        if (!level.isLoaded(center)) return;
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, ground.getX(), ground.getY() + 3, ground.getZ(),
                (int) (150 * intensity), 1.5, 3, 1.5, 0.05);
        level.playSound(null, ground, SoundEvents.PORTAL_TRIGGER, SoundSource.AMBIENT, 0.3F, 0.5F + random.nextFloat());

        if (progress > 0.4F && random.nextInt(3) == 0) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
            if (bolt != null) {
                bolt.moveTo(ground.getX(), ground.getY(), ground.getZ());
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
        }
        if (progress > 0.75F && random.nextInt(4) == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 0));
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0));
        }
        if (!ModConfigs.ALTER_EARTH.get()) return;

        int radius = 2 + (int) (progress * 3 * intensity);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius || random.nextBoolean()) continue;
                BlockPos column = ground.offset(dx, 0, dz);
                if (!level.isLoaded(column)) continue;
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).below();
                BlockState state = level.getBlockState(top);
                if (state.is(Blocks.GRASS_BLOCK)) change(level, data, top, Blocks.MYCELIUM.defaultBlockState());
                else if (state.is(Blocks.SAND)) change(level, data, top, Blocks.RED_SAND.defaultBlockState());
                else if (state.is(Blocks.STONE)) change(level, data, top, Blocks.END_STONE.defaultBlockState());
            }
        }
        // Fragmentos da outra Terra surgindo no ar
        if (progress > 0.5F && random.nextInt(3) == 0) {
            BlockPos island = ground.above(18 + random.nextInt(12));
            for (BlockPos p : BlockPos.betweenClosed(island.offset(-2, -2, -2), island.offset(2, 0, 2))) {
                if (level.isLoaded(p) && level.getBlockState(p).isAir() && p.distSqr(island) <= 6) {
                    Block block = p.getY() == island.getY() ? Blocks.RED_SAND : ModRegistry.SEAM_BLOCK.get();
                    change(level, data, p.immutable(), block.defaultBlockState());
                }
            }
        }
    }

    private static void change(ServerLevel level, IncursionData data, BlockPos pos, BlockState next) {
        if (data.changes.size() >= MAX_CHANGES || data.changes.containsKey(pos)) return;
        BlockState old = level.getBlockState(pos);
        if (level.getBlockEntity(pos) != null) return;
        data.changes.put(pos.immutable(), new IncursionData.Change(old, next));
        level.setBlock(pos, next, Block.UPDATE_CLIENTS);
        data.setDirty();
    }

    /** Devolve à Terra original tudo o que o mod alterou (só onde o jogador não mexeu depois). */
    public static int restore(MinecraftServer server, IncursionData data) {
        ServerLevel level = server.overworld();
        int count = 0;
        for (var entry : data.changes.entrySet()) {
            if (level.getBlockState(entry.getKey()).is(entry.getValue().placed().getBlock())) {
                level.setBlock(entry.getKey(), entry.getValue().original(), Block.UPDATE_CLIENTS);
                count++;
            }
        }
        data.changes.clear();
        data.setDirty();
        return count;
    }

    private EnvironmentSystem() {}
}
