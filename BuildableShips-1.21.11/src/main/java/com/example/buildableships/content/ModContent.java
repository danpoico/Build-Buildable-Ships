package com.example.buildableships.content;

import com.example.buildableships.BuildableShips;
import com.example.buildableships.ship.ShipEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModContent {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BuildableShips.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BuildableShips.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BuildableShips.MOD_ID);

    public static final RegistryObject<Block> SHIP_HELM = BLOCKS.register("ship_helm",
            () -> new ShipHelmBlock(BlockBehaviour.Properties.of().strength(3.0F).sound(SoundType.WOOD)));
    public static final RegistryObject<Item> SHIP_HELM_ITEM = ITEMS.register("ship_helm",
            () -> new BlockItem(SHIP_HELM.get(), new Item.Properties()));

    public static final RegistryObject<EntityType<ShipEntity>> SHIP = ENTITY_TYPES.register("ship",
            () -> EntityType.Builder.of(ShipEntity::new, MobCategory.MISC)
                    .sized(2.0F, 1.5F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BuildableShips.MOD_ID, "ship"))));

    private ModContent() { }
}
