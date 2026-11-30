package com.example.buildableships.ship;

import com.example.buildableships.content.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;

import java.util.*;

public final class ShipAssembler {
    private static final int MAX_BLOCKS = 3000;
    private static final int MAX_XZ = 32;
    private static final int MAX_Y = 16;

    private ShipAssembler() { }

    public static boolean assemble(Level level, BlockPos helmPos, Player owner) {
        if (!(level instanceof ServerLevel serverLevel)) return false;

        List<BlockPos> positions = collectConnected(level, helmPos);
        positions.removeIf(p -> level.getBlockState(p).isAir());
        if (positions.size() < 2 || positions.size() > MAX_BLOCKS) return false;

        int minX = positions.stream().mapToInt(BlockPos::getX).min().orElse(helmPos.getX());
        int minY = positions.stream().mapToInt(BlockPos::getY).min().orElse(helmPos.getY());
        int minZ = positions.stream().mapToInt(BlockPos::getZ).min().orElse(helmPos.getZ());
        int maxX = positions.stream().mapToInt(BlockPos::getX).max().orElse(helmPos.getX());
        int maxY = positions.stream().mapToInt(BlockPos::getY).max().orElse(helmPos.getY());
        int maxZ = positions.stream().mapToInt(BlockPos::getZ).max().orElse(helmPos.getZ());
        if (maxX - minX + 1 > MAX_XZ || maxZ - minZ + 1 > MAX_XZ || maxY - minY + 1 > MAX_Y) return false;

        double cx = minX;
        double cy = minY;
        double cz = minZ;
        List<ShipBlock> blocks = new ArrayList<>();
        List<ItemStack> cargo = new ArrayList<>();
        int sailBlocks = 0;

        for (BlockPos pos : positions) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            blocks.add(new ShipBlock(pos.getX() - minX, pos.getY() - minY, pos.getZ() - minZ, state));
            if (state.is(BlockTags.WOOL)) sailBlocks++;
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof Container container) {
                for (int slot = 0; slot < container.getContainerSize(); slot++) {
                    ItemStack stack = container.getItem(slot);
                    if (!stack.isEmpty()) cargo.add(stack.copy());
                }
            }
        }

        if (cargo.size() > 54) return false; // refuse rather than silently lose items
        ShipEntity ship = new ShipEntity(ModContent.SHIP.get(), serverLevel);
        ship.setPos(cx, cy, cz);
        ship.setShipData(blocks, cargo, sailBlocks);
        if (!serverLevel.addFreshEntity(ship)) return false;

        for (BlockPos pos : positions) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        return true;
    }

    private static List<BlockPos> collectConnected(Level level, BlockPos start) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        List<BlockPos> result = new ArrayList<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty() && result.size() <= MAX_BLOCKS) {
            BlockPos pos = queue.removeFirst();
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()) continue;
            result.add(pos.immutable());
            for (BlockPos next : List.of(pos.north(), pos.south(), pos.east(), pos.west(), pos.above(), pos.below())) {
                if (Math.abs(next.getX() - start.getX()) > MAX_XZ || Math.abs(next.getZ() - start.getZ()) > MAX_XZ
                        || Math.abs(next.getY() - start.getY()) > MAX_Y) continue;
                if (seen.add(next)) queue.addLast(next);
            }
        }
        return result;
    }
}
