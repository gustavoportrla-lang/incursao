package br.com.incursions.territory;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.List;
import java.util.stream.Stream;

/** Um bioma (clima, fauna, vegetação, minérios) por território. */
public class BattleworldBiomeSource extends BiomeSource {
    public static final MapCodec<BattleworldBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.CODEC.listOf().fieldOf("biomes").forGetter(s -> s.biomes)
    ).apply(i, BattleworldBiomeSource::new));

    private final List<Holder<Biome>> biomes;

    public BattleworldBiomeSource(List<Holder<Biome>> biomes) {
        this.biomes = biomes;
    }

    @Override protected MapCodec<? extends BiomeSource> codec() { return CODEC; }
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() { return biomes.stream(); }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return biomes.get(TerritoryMap.column(x << 2, z << 2).territory().ordinal() % biomes.size());
    }
}
