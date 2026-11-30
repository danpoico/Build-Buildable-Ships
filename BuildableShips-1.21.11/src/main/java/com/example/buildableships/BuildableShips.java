package com.example.buildableships;

import com.example.buildableships.content.ModContent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(BuildableShips.MOD_ID)
public final class BuildableShips {
    public static final String MOD_ID = "buildableships";

    public BuildableShips(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();
        ModContent.BLOCKS.register(modBus);
        ModContent.ITEMS.register(modBus);
        ModContent.ENTITY_TYPES.register(modBus);
    }
}
