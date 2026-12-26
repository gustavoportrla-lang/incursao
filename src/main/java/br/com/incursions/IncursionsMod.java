package br.com.incursions;

import br.com.incursions.config.ModConfigs;
import br.com.incursions.network.Net;
import br.com.incursions.registry.ModRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(IncursionsMod.MODID)
public class IncursionsMod {
    public static final String MODID = "incursions";

    public IncursionsMod(FMLJavaModLoadingContext context) {
        ModRegistry.register(context.getModEventBus());
        context.registerConfig(ModConfig.Type.COMMON, ModConfigs.SPEC);
        Net.register();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
