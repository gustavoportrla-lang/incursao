package br.com.incursions.core;

import br.com.incursions.IncursionsMod;
import br.com.incursions.approach.ApproachSystem;
import br.com.incursions.battleworld.BattleworldSystem;
import br.com.incursions.collision.CollisionSystem;
import br.com.incursions.detection.DetectionSystem;
import br.com.incursions.environment.EnvironmentSystem;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

@Mod.EventBusSubscriber(modid = IncursionsMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class IncursionCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("incursion")
                .then(Commands.literal("status").executes(c -> {
                    IncursionData d = data(c);
                    int pct = (int) (ApproachSystem.progress(d) * 100);
                    c.getSource().sendSuccess(() -> Component.literal("Estágio: " + d.stage + " | " + pct
                            + "% | territórios extras: " + d.zones.size()), false);
                    return 1;
                }))
                .then(op("iniciar").executes(c -> {
                    IncursionData d = data(c);
                    if (d.stage != Stage.DORMANT) return fail(c);
                    DetectionSystem.start(c.getSource().getServer(), d);
                    return 1;
                }))
                .then(op("avancar").executes(c -> {
                    IncursionData d = data(c);
                    int jump = ApproachSystem.duration() / 4;
                    if (d.stage == Stage.BATTLEWORLD && d.secondaryTicks >= 0) d.secondaryTicks += jump;
                    else if (d.stage != Stage.BATTLEWORLD && d.stage != Stage.DORMANT && d.stage != Stage.COLLISION) d.ticks += jump;
                    else return fail(c);
                    return 1;
                }))
                .then(op("colidir").executes(c -> {
                    IncursionData d = data(c);
                    if (d.stage == Stage.BATTLEWORLD || d.stage == Stage.COLLISION) return fail(c);
                    CollisionSystem.begin(c.getSource().getServer(), d);
                    return 1;
                }))
                .then(op("nova").executes(c -> {
                    IncursionData d = data(c);
                    if (d.stage != Stage.BATTLEWORLD || d.secondaryTicks >= 0) return fail(c);
                    BattleworldSystem.startSecondary(c.getSource().getServer(), d);
                    return 1;
                }))
                .then(op("restaurar").executes(c -> {
                    int n = EnvironmentSystem.restore(c.getSource().getServer(), data(c));
                    c.getSource().sendSuccess(() -> Component.literal(n + " blocos restaurados"), true);
                    return n;
                }))
                .then(op("terra").executes(IncursionCommands::visitEarth))
                .then(op("battleworld").executes(c -> {
                    if (data(c).stage != Stage.BATTLEWORLD) return fail(c);
                    BattleworldSystem.send(c.getSource().getPlayerOrException());
                    return 1;
                })));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> op(String name) {
        return Commands.literal(name).requires(s -> s.hasPermission(2));
    }

    /** A Terra original continua intacta no disco e pode ser visitada. */
    private static int visitEarth(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel earth = p.server.overworld();
        var spawn = earth.getSharedSpawnPos();
        p.getPersistentData().putBoolean(BattleworldSystem.VISITOR_TAG, true);
        earth.getChunk(spawn.getX() >> 4, spawn.getZ() >> 4);
        p.teleportTo(earth, spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5,
                Set.of(), p.getYRot(), p.getXRot(), true);
        return 1;
    }

    private static IncursionData data(CommandContext<CommandSourceStack> c) {
        return IncursionData.get(c.getSource().getServer());
    }

    private static int fail(CommandContext<CommandSourceStack> c) {
        c.getSource().sendFailure(Component.literal("Não disponível neste estágio"));
        return 0;
    }
}
