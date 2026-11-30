package com.example.buildableships.ship;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.block.state.BlockState;

public record ShipBlock(int x, int y, int z, BlockState state) {
    public static final Codec<ShipBlock> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("x").forGetter(ShipBlock::x),
            Codec.INT.fieldOf("y").forGetter(ShipBlock::y),
            Codec.INT.fieldOf("z").forGetter(ShipBlock::z),
            BlockState.CODEC.fieldOf("state").forGetter(ShipBlock::state)
    ).apply(instance, ShipBlock::new));
}
