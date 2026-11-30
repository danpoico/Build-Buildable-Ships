package com.example.buildableships.ship;

import com.example.buildableships.content.ModContent;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

public final class ShipEntity extends Entity implements Container, MenuProvider {
    private static final int CARGO_SIZE = 54;
    private static final Codec<List<ShipBlock>> BLOCKS_CODEC = ShipBlock.CODEC.listOf();
    private static final Codec<List<ItemStack>> CARGO_CODEC = ItemStack.OPTIONAL_CODEC.listOf();
    private static final EntityDataAccessor<String> SHIP_BLOCKS_SYNC = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.STRING);
    private List<ShipBlock> shipBlocks = new ArrayList<>();
    private final NonNullList<ItemStack> cargo = NonNullList.withSize(CARGO_SIZE, ItemStack.EMPTY);
    private int sailBlocks;
    private float hullIntegrity = 100.0F;
    private float damageRemainder;
    private double forwardSpeed;

    public ShipEntity(EntityType<?> type, Level level) { super(type, level); }

    public void setShipData(List<ShipBlock> blocks, List<ItemStack> contents, int sails) {
        this.shipBlocks = new ArrayList<>(blocks);
        this.sailBlocks = sails;
        int slot = 0;
        for (ItemStack stack : contents) {
            if (slot >= cargo.size()) break;
            cargo.set(slot++, stack.copy());
        }
        syncShipBlocks();
    }

    public List<ShipBlock> getShipBlocks() { return shipBlocks; }
    public int getSailBlocks() { return sailBlocks; }
    public float getHullIntegrity() { return hullIntegrity; }

    public String getVesselClass() {
        if (shipBlocks.size() <= 24) return "Raft";
        if (shipBlocks.size() < 90) return "Cutter";
        if (shipBlocks.size() < 300) return sailBlocks >= 8 ? "Caravel" : "Cargo vessel";
        return sailBlocks >= 20 ? "Galleon" : "Large transport";
    }

    @Override protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < 8;
    }

    @Override protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scaleFactor) {
        if (shipBlocks.isEmpty()) return super.getPassengerAttachmentPoint(passenger, dimensions, scaleFactor);
        int minX = shipBlocks.stream().mapToInt(ShipBlock::x).min().orElse(0);
        int maxX = shipBlocks.stream().mapToInt(ShipBlock::x).max().orElse(0);
        int minZ = shipBlocks.stream().mapToInt(ShipBlock::z).min().orElse(0);
        int maxZ = shipBlocks.stream().mapToInt(ShipBlock::z).max().orElse(0);
        int deckY = shipBlocks.stream().mapToInt(ShipBlock::y).max().orElse(0);
        int seat = Math.max(0, getPassengers().indexOf(passenger));
        double centerX = (minX + maxX) / 2.0 + 0.5;
        double centerZ = (minZ + maxZ) / 2.0 + 0.5;
        double x = centerX + (seat == 0 ? 0.0 : ((seat % 2 == 0) ? -0.7 : 0.7));
        double z = centerZ + ((seat / 2) - 1) * 1.1;
        z = Math.max(minZ + 0.5, Math.min(maxZ + 0.5, z));
        return new Vec3(x, deckY + 1.0, z);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SHIP_BLOCKS_SYNC, "");
    }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SHIP_BLOCKS_SYNC.equals(key)) {
            String encoded = entityData.get(SHIP_BLOCKS_SYNC);
            if (!encoded.isEmpty()) shipBlocks = decodeShipBlocks(encoded);
        }
    }

    private void syncShipBlocks() {
        if (entityData != null) entityData.set(SHIP_BLOCKS_SYNC, encodeShipBlocks(shipBlocks));
    }

    private static String encodeShipBlocks(List<ShipBlock> blocks) {
        try {
            ByteArrayOutputStream compressed = new ByteArrayOutputStream();
            try (DataOutputStream out = new DataOutputStream(new DeflaterOutputStream(compressed))) {
                out.writeInt(blocks.size());
                for (ShipBlock block : blocks) {
                    out.writeByte(block.x());
                    out.writeByte(block.y());
                    out.writeByte(block.z());
                    out.writeInt(Block.getId(block.state()));
                }
            }
            return Base64.getEncoder().encodeToString(compressed.toByteArray());
        } catch (IOException exception) {
            throw new IllegalStateException("Could not encode ship blocks", exception);
        }
    }

    private static List<ShipBlock> decodeShipBlocks(String encoded) {
        try {
            byte[] compressed = Base64.getDecoder().decode(encoded);
            try (DataInputStream in = new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(compressed)))) {
                int size = Math.max(0, Math.min(in.readInt(), 3000));
                List<ShipBlock> decoded = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    int x = in.readUnsignedByte();
                    int y = in.readUnsignedByte();
                    int z = in.readUnsignedByte();
                    int stateId = in.readInt();
                    decoded.add(new ShipBlock(x, y, z, Block.stateById(stateId)));
                }
                return decoded;
            }
        } catch (IOException | IllegalArgumentException exception) {
            return new ArrayList<>();
        }
    }

    @Override protected void readAdditionalSaveData(ValueInput input) {
        shipBlocks = input.read("ship_blocks", BLOCKS_CODEC).orElse(new ArrayList<>());
        syncShipBlocks();
        List<ItemStack> loaded = input.read("cargo", CARGO_CODEC).orElse(List.of());
        for (int i = 0; i < cargo.size(); i++) cargo.set(i, i < loaded.size() ? loaded.get(i) : ItemStack.EMPTY);
        sailBlocks = input.getIntOr("sails", 0);
        hullIntegrity = input.getFloatOr("hull", 100.0F);
        forwardSpeed = input.getDoubleOr("speed", 0.0D);
    }

    @Override protected void addAdditionalSaveData(ValueOutput output) {
        output.store("ship_blocks", BLOCKS_CODEC, shipBlocks);
        output.store("cargo", CARGO_CODEC, new ArrayList<>(cargo));
        output.putInt("sails", sailBlocks);
        output.putFloat("hull", hullIntegrity);
        output.putDouble("speed", forwardSpeed);
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        Player pilot = getPassengers().stream().filter(Player.class::isInstance).map(Player.class::cast).findFirst().orElse(null);
        Vec3 velocity = getDeltaMovement();
        if (pilot != null) {
            setYRot(pilot.getYRot());
            double massFactor = 1.0D / (1.0D + shipBlocks.size() * 0.0008D);
            double sailFactor = 1.0D + Math.min(sailBlocks, 64) * 0.025D;
            double wind = 0.75D + 0.25D * Math.sin(level().getDayTime() / 2400.0D);
            double throttle = pilot.isSprinting() ? 0.028D : 0.014D;
            forwardSpeed = Math.min(0.34D, forwardSpeed * 0.985D + throttle * massFactor * sailFactor * wind);
            Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot()).scale(forwardSpeed);
            velocity = new Vec3(forward.x, velocity.y, forward.z);
        } else {
            forwardSpeed *= 0.96D;
            velocity = new Vec3(velocity.x * 0.96D, velocity.y, velocity.z * 0.96D);
        }

        int wetBottomBlocks = 0;
        int bottomBlocks = 0;
        BlockPos base = blockPosition();
        for (ShipBlock block : shipBlocks) {
            if (block.y() != 0) continue;
            bottomBlocks++;
            if (level().getFluidState(base.offset(block.x(), -1, block.z())).is(net.minecraft.tags.FluidTags.WATER)) wetBottomBlocks++;
        }
        boolean water = bottomBlocks > 0 && wetBottomBlocks >= Math.max(1, bottomBlocks / 4);
        double vertical = water ? velocity.y * 0.78D : Math.max(-0.12D, velocity.y - 0.04D);
        setDeltaMovement(velocity.x, vertical, velocity.z);
        move(MoverType.SELF, getDeltaMovement());

        if (horizontalCollision && tickCount % 20 == 0) damageHull(2.0F);
        if (hullIntegrity <= 0.0F) disassemble((ServerLevel) level(), true);
    }

    private void damageHull(float amount) {
        hullIntegrity = Math.max(0.0F, hullIntegrity - amount);
        damageRemainder += amount;
        if (damageRemainder >= 20.0F && !shipBlocks.isEmpty()) {
            damageRemainder = 0.0F;
            int index = getRandom().nextInt(shipBlocks.size());
            ShipBlock lost = shipBlocks.remove(index);
            syncShipBlocks();
            BlockPos dropPos = blockPosition();
            if (level() instanceof ServerLevel server) Block.popResource(server, dropPos, new ItemStack(lost.state().getBlock()));
        }
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isRemoved() || amount <= 0) return false;
        damageHull(amount * 2.0F);
        return true;
    }

    @Override public boolean hurtClient(DamageSource source) { return true; }

    @Override public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (player.isCrouching()) {
            disassemble((ServerLevel) level(), false);
            return InteractionResult.CONSUME;
        }
        if (player.getVehicle() != this) {
            player.startRiding(this);
        } else {
            player.openMenu(this);
        }
        return InteractionResult.CONSUME;
    }

    public void disassemble(ServerLevel server, boolean wrecked) {
        if (isRemoved()) return;
        BlockPos origin = blockPosition();
        List<BlockPos> chestPositions = new ArrayList<>();
        for (ShipBlock block : shipBlocks) {
            double yaw = Math.toRadians(getYRot());
            int rotatedX = (int) Math.round(block.x() * Math.cos(yaw) - block.z() * Math.sin(yaw));
            int rotatedZ = (int) Math.round(block.x() * Math.sin(yaw) + block.z() * Math.cos(yaw));
            int quarterTurns = Math.floorMod(Math.round(getYRot() / 90.0F), 4);
            Rotation rotation = switch (quarterTurns) {
                case 1 -> Rotation.CLOCKWISE_90;
                case 2 -> Rotation.CLOCKWISE_180;
                case 3 -> Rotation.COUNTERCLOCKWISE_90;
                default -> Rotation.NONE;
            };
            BlockState restoredState = block.state().rotate(rotation);
            BlockPos target = origin.offset(rotatedX, block.y(), rotatedZ);
            if (!server.getBlockState(target).isAir() && !server.getFluidState(target).is(net.minecraft.tags.FluidTags.WATER)) {
                Block.popResource(server, target, new ItemStack(restoredState.getBlock()));
                continue;
            }
            server.setBlock(target, restoredState, 3);
            if (restoredState.is(Blocks.CHEST) || restoredState.is(Blocks.TRAPPED_CHEST)) chestPositions.add(target);
        }
        if (wrecked) {
            for (ItemStack stack : cargo) if (!stack.isEmpty()) Block.popResource(server, origin, stack.copy());
        } else {
            int slot = 0;
            for (BlockPos chestPos : chestPositions) {
                BlockEntity be = server.getBlockEntity(chestPos);
                if (be instanceof Container container) {
                    for (int i = 0; i < container.getContainerSize() && slot < cargo.size(); i++) {
                        if (cargo.get(slot).isEmpty()) { slot++; continue; }
                        container.setItem(i, cargo.get(slot++).copy());
                    }
                    container.setChanged();
                }
            }
            while (slot < cargo.size()) {
                ItemStack stack = cargo.get(slot++);
                if (!stack.isEmpty()) Block.popResource(server, origin, stack.copy());
            }
        }
        ejectPassengers();
        discard();
    }

    @Override public AABB getBoundingBoxForCulling() {
        double radius = 18.0D;
        return new AABB(getX() - radius, getY() - 8, getZ() - radius, getX() + radius, getY() + 12, getZ() + radius);
    }

    // Shared ship hold: all chest blocks aboard access the same 54-slot cargo hold.
    @Override public int getContainerSize() { return CARGO_SIZE; }
    @Override public boolean isEmpty() { return cargo.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return slot >= 0 && slot < cargo.size() ? cargo.get(slot) : ItemStack.EMPTY; }
    @Override public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot >= cargo.size() || amount <= 0) return ItemStack.EMPTY;
        ItemStack stack = cargo.get(slot);
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = stack.split(amount);
        setChanged();
        return result;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot >= cargo.size()) return ItemStack.EMPTY;
        ItemStack result = cargo.get(slot);
        cargo.set(slot, ItemStack.EMPTY);
        return result;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= cargo.size()) return;
        cargo.set(slot, stack);
        if (!stack.isEmpty() && stack.getCount() > stack.getMaxStackSize()) stack.setCount(stack.getMaxStackSize());
        setChanged();
    }
    @Override public void setChanged() { }
    @Override public boolean stillValid(Player player) { return isAlive() && player.distanceToSqr(this) <= 64.0D; }
    @Override public void clearContent() { for (int i = 0; i < cargo.size(); i++) cargo.set(i, ItemStack.EMPTY); }
    @Override public Component getName() { return Component.literal(getVesselClass()); }
    @Override public Component getDisplayName() { return Component.translatable("container.buildableships.cargo"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return ChestMenu.threeRows(id, inventory, this); }
}
