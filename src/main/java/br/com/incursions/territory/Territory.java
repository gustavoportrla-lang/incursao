package br.com.incursions.territory;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A ordem define o índice do bioma na lista de dimension/battleworld.json. */
public enum Territory {
    // Terra A
    VERDANT(0, 72, 8), METROPOLIS_A(0, 70, 1), ALPINE(0, 100, 38), OCEAN(0, 42, 7),
    // Terra B
    RED_DESERT(1, 72, 11), CRYSTAL(1, 82, 24), FUNGAL(1, 70, 7), ASH(1, 66, 16), METROPOLIS_B(1, 70, 2),
    // Realidades de novas incursões
    GLACIAL(2, 76, 20), JUNGLE(3, 78, 18), ECHO(4, 74, 12);

    public final int earth, base, amplitude;

    Territory(int earth, int base, int amplitude) {
        this.earth = earth;
        this.base = base;
        this.amplitude = amplitude;
    }

    public BlockState surface() {
        return (switch (this) {
            case VERDANT, JUNGLE -> Blocks.GRASS_BLOCK;
            case METROPOLIS_A -> Blocks.GRASS_BLOCK;
            case ALPINE, GLACIAL -> Blocks.SNOW_BLOCK;
            case OCEAN -> Blocks.GRAVEL;
            case RED_DESERT -> Blocks.RED_SAND;
            case CRYSTAL -> Blocks.CALCITE;
            case FUNGAL -> Blocks.MYCELIUM;
            case ASH -> Blocks.BLACKSTONE;
            case METROPOLIS_B -> Blocks.MOSS_BLOCK;
            case ECHO -> Blocks.SCULK;
        }).defaultBlockState();
    }

    public BlockState subsurface() {
        return (switch (this) {
            case VERDANT, JUNGLE, METROPOLIS_A, FUNGAL, METROPOLIS_B -> Blocks.DIRT;
            case ALPINE, OCEAN -> Blocks.STONE;
            case RED_DESERT -> Blocks.RED_SANDSTONE;
            case CRYSTAL -> Blocks.SMOOTH_BASALT;
            case ASH -> Blocks.BASALT;
            case GLACIAL -> Blocks.PACKED_ICE;
            case ECHO -> Blocks.DEEPSLATE;
        }).defaultBlockState();
    }
}
