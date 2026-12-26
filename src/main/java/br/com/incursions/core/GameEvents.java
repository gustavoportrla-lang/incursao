package br.com.incursions.core;

import br.com.incursions.IncursionsMod;
import br.com.incursions.approach.ApproachSystem;
import br.com.incursions.battleworld.BattleworldSystem;
import br.com.incursions.collision.CollisionSystem;
import br.com.incursions.config.ModConfigs;
import br.com.incursions.detection.DetectionSystem;
import br.com.incursions.environment.EnvironmentSystem;
import br.com.incursions.network.Net;
import br.com.incursions.network.StatePacket;
import br.com.incursions.territory.TerritoryMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** 7. Coordena os sistemas e mostra a interface de acompanhamento. */
@Mod.EventBusSubscriber(modid = IncursionsMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GameEvents {
    private static final ServerBossEvent BAR = new ServerBossEvent(Component.empty(),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
    private static final Set<UUID> PENDING = new HashSet<>();

    @SubscribeEvent
    public static void load(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            MinecraftServer server = level.getServer();
            // Publica antes de qualquer chunk do Battleworld ser gerado
            BattleworldSystem.publish(server, IncursionData.get(server));
        }
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        BAR.removeAllPlayers();
        PENDING.clear();
        TerritoryMap.reset();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getPlayerList().getPlayerCount() == 0) return;
        IncursionData data = IncursionData.get(server);

        for (UUID id : PENDING) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null && p.level().dimension() == Level.OVERWORLD) BattleworldSystem.send(p);
        }
        PENDING.clear();

        switch (data.stage) {
            case DORMANT -> DetectionSystem.tick(server, data);
            case SIGNS, APPROACH, CRITICAL -> ApproachSystem.tick(server, data);
            case COLLISION -> CollisionSystem.tick(server, data);
            case BATTLEWORLD -> BattleworldSystem.tick(server, data);
        }
        float progress = ApproachSystem.progress(data);
        if (data.stage != Stage.BATTLEWORLD) EnvironmentSystem.tick(server, data, progress);
        data.setDirty();

        if (server.getTickCount() % 10 == 0) sync(server, data, progress);
    }

    private static void sync(MinecraftServer server, IncursionData data, float progress) {
        BAR.setName(Component.translatable("incursions.stage." + data.stage.name().toLowerCase(java.util.Locale.ROOT),
                (int) (progress * 100)));
        BAR.setProgress(progress);
        boolean show = progress > 0 || data.stage == Stage.COLLISION;
        StatePacket packet = new StatePacket(data.stage.ordinal(), progress, data.azimuth,
                data.stage == Stage.COLLISION ? data.ticks : 0, ModConfigs.CINEMATICS.get());
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (show) BAR.addPlayer(p);
            else BAR.removePlayer(p);
            Net.send(p, packet);
        }
    }

    private static void redirect(ServerPlayer player) {
        if (IncursionData.get(player.server).stage == Stage.BATTLEWORLD
                && !player.getPersistentData().getBoolean(BattleworldSystem.VISITOR_TAG)) {
            PENDING.add(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && p.level().dimension() == Level.OVERWORLD) redirect(p);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) BAR.removePlayer(p);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            BAR.removePlayer(p);
            if (p.level().dimension() == Level.OVERWORLD) redirect(p);
        }
    }

    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && event.getTo() == Level.OVERWORLD) redirect(p);
    }
}
