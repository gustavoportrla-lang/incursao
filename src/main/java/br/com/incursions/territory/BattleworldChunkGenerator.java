package br.com.incursions.territory;

import br.com.incursions.registry.ModRegistry;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class BattleworldChunkGenerator extends ChunkGenerator {
    public static final MapCodec<BattleworldChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.getBiomeSource())
    ).apply(i, BattleworldChunkGenerator::new));

    private static final int MIN_Y = -64, HEIGHT = 384, SEA = 63;

    public BattleworldChunkGenerator(BiomeSource source) {
        super(source);
    }

    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    /** Bloco de uma coluna; usado pela geração e pelas consultas de altura. */
    private static BlockState blockAt(TerritoryMap.Column c, int x, int y, int z) {
        if (!c.land()) return Blocks.AIR.defaultBlockState();
        if (y == MIN_Y) return Blocks.BEDROCK.defaultBlockState();
        Territory t = c.territory();
        if (y > c.height()) {
            if (y > SEA || c.height() >= SEA) return Blocks.AIR.defaultBlockState();
            if (t == Territory.ASH) return Blocks.LAVA.defaultBlockState();
            if (t == Territory.RED_DESERT && c.edge() > 24) return Blocks.AIR.defaultBlockState();
            return (t == Territory.GLACIAL && y == SEA ? Blocks.ICE : Blocks.WATER).defaultBlockState();
        }
        if (c.seam() && y >= c.height() - 4) return ModRegistry.SEAM_BLOCK.get().defaultBlockState();
        if (y == c.height()) return t.surface();
        if (y >= c.height() - 4) return t.subsurface();
        double r = TerritoryMap.unit(TerritoryMap.seed() + 20 + y, x, z);
        boolean deep = y < 0;
        if (r < (c.edge() < 16 ? 0.004 : 0.0004) && y < 48) return ModRegistry.SHARD_ORE.get().defaultBlockState();
        if (t == Territory.CRYSTAL && r > 0.985) return Blocks.AMETHYST_BLOCK.defaultBlockState();
        if (t == Territory.RED_DESERT && r > 0.99 && y > 20) return Blocks.GOLD_ORE.defaultBlockState();
        return (deep ? Blocks.DEEPSLATE : Blocks.STONE).defaultBlockState();
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random,
                                                        StructureManager structures, ChunkAccess chunk) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        ChunkPos cp = chunk.getPos();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = cp.getMinBlockX() + dx, z = cp.getMinBlockZ() + dz;
                TerritoryMap.Column c = TerritoryMap.column(x, z);
                if (!c.land()) continue;
                int top = Math.max(c.height(), SEA);
                for (int y = MIN_Y; y <= top; y++) {
                    BlockState state = blockAt(c, x, y, z);
                    if (!state.isAir()) chunk.setBlockState(pos.set(x, y, z), state, false);
                }
            }
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        ChunkPos cp = chunk.getPos();
        if (!TerritoryMap.column(cp.getMiddleBlockX(), cp.getMiddleBlockZ()).land()) return;
        super.applyBiomeDecoration(level, chunk, structures);
        Vestiges.build(level, cp);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        TerritoryMap.Column c = TerritoryMap.column(x, z);
        if (!c.land()) return level.getMinY();
        for (int y = Math.max(c.height(), SEA); y >= MIN_Y; y--) {
            if (type.isOpaque().test(blockAt(c, x, y, z))) return y + 1;
        }
        return level.getMinY();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        TerritoryMap.Column c = TerritoryMap.column(x, z);
        BlockState[] states = new BlockState[HEIGHT];
        for (int i = 0; i < HEIGHT; i++) states[i] = blockAt(c, x, MIN_Y + i, z);
        return new NoiseColumn(MIN_Y, states);
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        ChunkPos cp = region.getCenter();
        if (!TerritoryMap.column(cp.getMiddleBlockX(), cp.getMiddleBlockZ()).land()) return;
        Holder<Biome> biome = region.getBiome(cp.getWorldPosition().atY(region.getMaxY()));
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(RandomSupport.generateUniqueSeed()));
        random.setDecorationSeed(region.getSeed(), cp.getMinBlockX(), cp.getMinBlockZ());
        NaturalSpawner.spawnMobsForChunkGeneration(region, biome, cp, random);
    }

    @Override public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes,
                                       StructureManager structures, ChunkAccess chunk) {}
    @Override public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState random,
                                       ChunkAccess chunk) {}
    @Override public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        info.add("Território: " + TerritoryMap.column(pos.getX(), pos.getZ()).territory());
    }
    @Override public int getGenDepth() { return HEIGHT; }
    @Override public int getSeaLevel() { return SEA; }
    @Override public int getMinY() { return MIN_Y; }
}
