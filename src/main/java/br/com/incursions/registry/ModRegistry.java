package br.com.incursions.registry;

import br.com.incursions.IncursionsMod;
import br.com.incursions.client.SecondEarthEntity;
import br.com.incursions.territory.BattleworldBiomeSource;
import br.com.incursions.territory.BattleworldChunkGenerator;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRegistry {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, IncursionsMod.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, IncursionsMod.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, IncursionsMod.MODID);
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, IncursionsMod.MODID);
    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES = DeferredRegister.create(Registries.BIOME_SOURCE, IncursionsMod.MODID);

    public static final RegistryObject<Block> SHARD_ORE = block("reality_shard_ore", 3.0F, 5, SoundType.DEEPSLATE);
    public static final RegistryObject<Block> SEAM_BLOCK = block("seam_block", 2.0F, 12, SoundType.AMETHYST);
    public static final RegistryObject<Item> SHARD = ITEMS.register("reality_shard", () -> new Item(
            new Item.Properties().setId(ResourceKey.create(Registries.ITEM, IncursionsMod.id("reality_shard")))));
    private static final RegistryObject<Item> ORE_ITEM = blockItem("reality_shard_ore", SHARD_ORE);
    private static final RegistryObject<Item> SEAM_ITEM = blockItem("seam_block", SEAM_BLOCK);

    /** Entidade puramente visual, criada apenas no cliente. */
    public static final RegistryObject<EntityType<SecondEarthEntity>> SECOND_EARTH = ENTITIES.register("second_earth",
            () -> EntityType.Builder.<SecondEarthEntity>of(SecondEarthEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).noSave().noSummon()
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, IncursionsMod.id("second_earth"))));

    static {
        GENERATORS.register("battleworld", () -> BattleworldChunkGenerator.CODEC);
        BIOME_SOURCES.register("territories", () -> BattleworldBiomeSource.CODEC);
    }

    private static RegistryObject<Block> block(String name, float strength, int light, SoundType sound) {
        return BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, IncursionsMod.id(name)))
                .strength(strength).requiresCorrectToolForDrops().lightLevel(s -> light).sound(sound)));
    }

    private static RegistryObject<Item> blockItem(String name, RegistryObject<Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, IncursionsMod.id(name))).useBlockDescriptionPrefix()));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        GENERATORS.register(bus);
        BIOME_SOURCES.register(bus);
        bus.addListener(ModRegistry::creativeTab);
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(new ItemStack(ORE_ITEM.get()));
            event.accept(new ItemStack(SEAM_ITEM.get()));
            event.accept(new ItemStack(SHARD.get()));
        }
    }

    private ModRegistry() {}
}
