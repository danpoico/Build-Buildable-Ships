package com.example.buildableships.content;

import com.example.buildableships.ship.ShipAssembler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class ShipHelmBlock extends Block {
    public ShipHelmBlock(Properties properties) { super(properties); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        boolean created = ShipAssembler.assemble(level, pos, player);
        return created ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }
}
