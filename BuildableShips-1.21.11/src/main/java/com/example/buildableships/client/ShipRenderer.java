package com.example.buildableships.client;

import com.example.buildableships.ship.ShipBlock;
import com.example.buildableships.ship.ShipEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.CameraRenderState;

public final class ShipRenderer extends EntityRenderer<ShipEntity, ShipRenderState> {
    public ShipRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public ShipRenderState createRenderState() { return new ShipRenderState(); }

    @Override public void extractRenderState(ShipEntity ship, ShipRenderState state, float partialTick) {
        super.extractRenderState(ship, state, partialTick);
        state.blocks = ListCopy.copy(ship.getShipBlocks());
        state.shipYaw = ship.getYRot(partialTick);
    }

    @Override public void submit(ShipRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                 CameraRenderState cameraState) {
        super.submit(state, pose, collector, cameraState);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-state.shipYaw));
        for (ShipBlock block : state.blocks) {
            pose.pushPose();
            pose.translate(block.x(), block.y(), block.z());
            collector.submitBlock(pose, block.state(), 0x00F000F0, 0, 0);
            pose.popPose();
        }
        pose.popPose();
    }

    private static final class ListCopy {
        private static java.util.List<ShipBlock> copy(java.util.List<ShipBlock> source) {
            return java.util.List.copyOf(source);
        }
    }
}
