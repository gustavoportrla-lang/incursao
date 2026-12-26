package br.com.incursions.core;

import br.com.incursions.territory.TerritoryMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Estado persistente, salvo em data/incursions.dat do mundo principal. */
public class IncursionData extends SavedData {
    public record Change(BlockState original, BlockState placed) {}

    public Stage stage = Stage.DORMANT;
    public int ticks;
    public int secondaryTicks = -1;
    public int secondaryTimer;
    public int regionSize = 384;
    public int baseRadius = 2304;
    public int frontier;
    public float azimuth = 35F;
    public final List<TerritoryMap.Zone> zones = new ArrayList<>();
    public final Map<BlockPos, Change> changes = new LinkedHashMap<>();

    private static final Factory<IncursionData> FACTORY =
            new Factory<>(IncursionData::new, IncursionData::load, DataFixTypes.LEVEL);

    public static IncursionData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "incursions");
    }

    private static IncursionData load(CompoundTag tag, HolderLookup.Provider registries) {
        IncursionData d = new IncursionData();
        d.stage = Stage.byId(tag.getInt("stage"));
        d.ticks = tag.getInt("ticks");
        d.secondaryTicks = tag.getInt("secondaryTicks");
        d.secondaryTimer = tag.getInt("secondaryTimer");
        d.regionSize = tag.getInt("regionSize");
        d.baseRadius = tag.getInt("baseRadius");
        d.frontier = tag.getInt("frontier");
        d.azimuth = tag.getFloat("azimuth");
        for (Tag t : tag.getList("zones", Tag.TAG_COMPOUND)) {
            CompoundTag z = (CompoundTag) t;
            d.zones.add(new TerritoryMap.Zone(z.getInt("inner"), z.getInt("outer"), z.getInt("reality")));
        }
        var blocks = registries.lookupOrThrow(Registries.BLOCK);
        for (Tag t : tag.getList("changes", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.changes.put(BlockPos.of(c.getLong("pos")), new Change(
                    NbtUtils.readBlockState(blocks, c.getCompound("original")),
                    NbtUtils.readBlockState(blocks, c.getCompound("placed"))));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("stage", stage.ordinal());
        tag.putInt("ticks", ticks);
        tag.putInt("secondaryTicks", secondaryTicks);
        tag.putInt("secondaryTimer", secondaryTimer);
        tag.putInt("regionSize", regionSize);
        tag.putInt("baseRadius", baseRadius);
        tag.putInt("frontier", frontier);
        tag.putFloat("azimuth", azimuth);
        ListTag zl = new ListTag();
        for (TerritoryMap.Zone z : zones) {
            CompoundTag c = new CompoundTag();
            c.putInt("inner", z.inner());
            c.putInt("outer", z.outer());
            c.putInt("reality", z.reality());
            zl.add(c);
        }
        tag.put("zones", zl);
        ListTag cl = new ListTag();
        changes.forEach((pos, change) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("pos", pos.asLong());
            c.put("original", NbtUtils.writeBlockState(change.original()));
            c.put("placed", NbtUtils.writeBlockState(change.placed()));
            cl.add(c);
        });
        tag.put("changes", cl);
        return tag;
    }
}
