package br.com.incursions.battleworld;

import br.com.incursions.IncursionsMod;
import br.com.incursions.approach.ApproachSystem;
import br.com.incursions.config.ModConfigs;
import br.com.incursions.core.Broadcast;
import br.com.incursions.core.IncursionData;
import br.com.incursions.core.Stage;
import br.com.incursions.environment.EnvironmentSystem;
import br.com.incursions.territory.TerritoryMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Set;

/** 5. Criação do Battleworld, viagem dos jogadores e novas incursões. */
public final class BattleworldSystem {
    public static final ResourceKey<Level> BATTLEWORLD =
            ResourceKey.create(Registries.DIMENSION, IncursionsMod.id("battleworld"));
    public static final String VISITOR_TAG = "incursions_visiting_earth";

    public static void publish(MinecraftServer server, IncursionData d) {
        TerritoryMap.publish(server.overworld().getSeed(), d.regionSize, d.baseRadius, d.zones);
    }

    public static void create(MinecraftServer server, IncursionData d) {
        if (server.getLevel(BATTLEWORLD) == null) {
            // Nunca destrói nada se a dimensão não carregou
            d.stage = Stage.CRITICAL;
            d.ticks = 0;
            server.getPlayerList().broadcastSystemMessage(Component.translatable("incursions.error.dimension"), false);
            return;
        }
        d.regionSize = ModConfigs.REGION_SIZE.get();
        d.baseRadius = d.regionSize * 6;
        d.stage = Stage.BATTLEWORLD;
        d.ticks = 0;
        d.secondaryTicks = -1;
        d.secondaryTimer = 0;
        d.setDirty();
        publish(server, d);
        EnvironmentSystem.restore(server, d);
        server.overworld().setWeatherParameters(6000, 0, false, false);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) send(p);
        Broadcast.title(server, "incursions.alert.born");
    }

    public static void send(ServerPlayer player) {
        ServerLevel world = player.server.getLevel(BATTLEWORLD);
        if (world == null) return;
        player.getPersistentData().remove(VISITOR_TAG);
        // Espalha os jogadores em volta da origem, dentro do território inicial
        int x = Math.floorMod(player.getUUID().hashCode(), 33) - 16;
        int z = Math.floorMod(player.getUUID().hashCode() >> 8, 33) - 16;
        world.getChunk(x >> 4, z >> 4);
        int y = world.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (y <= world.getMinY() + 1) {
            y = 100;
            world.setBlockAndUpdate(new BlockPos(x, y - 1, z), Blocks.OBSIDIAN.defaultBlockState());
        }
        player.stopRiding();
        player.teleportTo(world, x + 0.5, y + 1, z + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0));
    }

    public static void tick(MinecraftServer server, IncursionData d) {
        ServerLevel world = server.getLevel(BATTLEWORLD);
        if (world == null) return;
        if (server.getTickCount() % 100 == 0) {
            for (ServerPlayer p : world.players()) {
                // Margem de 640 blocos cobre o que já pode ter sido gerado
                int reach = (int) Math.hypot(p.getX(), p.getZ()) + 640;
                if (reach > d.frontier) {
                    d.frontier = reach;
                    d.setDirty();
                }
            }
        }
        if (d.secondaryTicks >= 0) {
            if (++d.secondaryTicks >= ApproachSystem.duration()) expand(server, d);
        } else if (ModConfigs.NEW_INCURSIONS.get()
                && ++d.secondaryTimer >= ModConfigs.NEW_INCURSION_MINUTES.get() * 1200) {
            startSecondary(server, d);
        }
    }

    public static void startSecondary(MinecraftServer server, IncursionData d) {
        d.secondaryTicks = 0;
        d.secondaryTimer = 0;
        d.azimuth = (d.azimuth + 137F) % 360F;
        d.setDirty();
        Broadcast.title(server, "incursions.alert.detected");
    }

    private static void expand(MinecraftServer server, IncursionData d) {
        int outerNow = d.zones.isEmpty() ? d.baseRadius : d.zones.get(d.zones.size() - 1).outer();
        int inner = Math.max(outerNow, d.frontier);
        d.zones.add(new TerritoryMap.Zone(inner, inner + d.regionSize * 3, d.zones.size() + 1));
        d.secondaryTicks = -1;
        d.setDirty();
        publish(server, d);
        Broadcast.title(server, "incursions.alert.expanded");
        server.getPlayerList().broadcastSystemMessage(
                Component.translatable("incursions.expanded.where", inner), false);
    }

    private BattleworldSystem() {}
}
