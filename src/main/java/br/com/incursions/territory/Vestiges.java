package br.com.incursions.territory;

import br.com.incursions.IncursionsMod;
import br.com.incursions.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;

/** Estruturas deixadas pelas duas Terras. Cada uma cabe inteira em um chunk. */
final class Vestiges {
    static void build(WorldGenLevel level, ChunkPos cp) {
        long seed = TerritoryMap.seed();
        double roll = TerritoryMap.unit(seed + 30, cp.x, cp.z);
        TerritoryMap.Column c = TerritoryMap.column(cp.getMiddleBlockX(), cp.getMiddleBlockZ());
        Territory t = c.territory();
        if (!c.land() || c.height() <= 63 || c.edge() < 12) return;
        int x = cp.getMinBlockX(), z = cp.getMinBlockZ(), y = c.height();
        if (t == Territory.METROPOLIS_A || t == Territory.METROPOLIS_B) {
            city(level, x, y, z, t == Territory.METROPOLIS_B, roll, seed);
        } else if (roll < 0.03) {
            monument(level, x, y, z, t, seed);
        }
    }

    private static void city(WorldGenLevel level, int x, int y, int z, boolean other, double roll, long seed) {
        for (int i = 0; i < 16; i++) {
            set(level, x + i, y, z, Blocks.GRAY_CONCRETE);
            set(level, x + i, y, z + 1, Blocks.GRAY_CONCRETE);
            set(level, x, y, z + i, Blocks.GRAY_CONCRETE);
            set(level, x + 1, y, z + i, Blocks.GRAY_CONCRETE);
        }
        if (roll > 0.75) return;
        int floors = 2 + (int) (TerritoryMap.unit(seed + 31, x, z) * 8);
        Block wall = other ? Blocks.OXIDIZED_CUT_COPPER : Blocks.STONE_BRICKS;
        Block glass = other ? Blocks.TINTED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS;
        for (int h = -3; h <= floors * 4; h++) {
            for (int dx = 4; dx <= 12; dx++) {
                for (int dz = 4; dz <= 12; dz++) {
                    boolean side = dx == 4 || dx == 12 || dz == 4 || dz == 12;
                    Block b = Blocks.AIR;
                    if (h <= 0 || h % 4 == 0) b = wall;
                    else if (side) b = (h % 4 == 2 && dx % 2 == 0 ^ dz % 2 == 0) ? glass : wall;
                    // Ruína: os andares altos perderam partes
                    if (h > 4 && TerritoryMap.unit(seed + 32 + h, x + dx, z + dz) < 0.12) b = Blocks.AIR;
                    set(level, x + dx, y + h, z + dz, b);
                }
            }
        }
        set(level, x + 8, y + 1, z + 4, Blocks.AIR);
        set(level, x + 8, y + 2, z + 4, Blocks.AIR);
        for (int h = 1; h <= floors * 4; h++) {
            set(level, x + 8, y + h, z + 11, Blocks.STONE);
            level.setBlock(new BlockPos(x + 8, y + h, z + 10),
                    Blocks.LADDER.defaultBlockState(), 2);
        }
        chest(level, new BlockPos(x + 6, y + 1, z + 10), other ? "earth_b" : "earth_a", seed);
    }

    private static void monument(WorldGenLevel level, int x, int y, int z, Territory t, long seed) {
        Block body = switch (t.earth) {
            case 0 -> Blocks.MOSSY_STONE_BRICKS;
            case 1 -> Blocks.POLISHED_BLACKSTONE_BRICKS;
            default -> Blocks.PRISMARINE_BRICKS;
        };
        for (int dx = 5; dx <= 11; dx++) {
            for (int dz = 5; dz <= 11; dz++) {
                for (int h = -3; h <= 0; h++) set(level, x + dx, y + h, z + dz, body);
            }
        }
        for (int h = 1; h <= 12; h++) {
            set(level, x + 5, y + Math.min(h, 7), z + 5, body);
            set(level, x + 11, y + Math.min(h, 5), z + 11, body);
            set(level, x + 8, y + h, z + 8, h == 12 ? ModRegistry.SEAM_BLOCK.get() : body);
        }
        chest(level, new BlockPos(x + 8, y + 1, z + 9), t.earth == 0 ? "earth_a" : "earth_b", seed);
    }

    private static void chest(WorldGenLevel level, BlockPos pos, String table, long seed) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 2);
        if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity container) {
            container.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, IncursionsMod.id("chests/" + table)));
            container.setLootTableSeed(seed ^ pos.asLong());
        }
    }

    private static void set(WorldGenLevel level, int x, int y, int z, Block block) {
        level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), 2);
    }
}
