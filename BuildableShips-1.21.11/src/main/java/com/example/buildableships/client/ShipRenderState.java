package com.example.buildableships.client;

import com.example.buildableships.ship.ShipBlock;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import java.util.List;

public final class ShipRenderState extends EntityRenderState {
    public List<ShipBlock> blocks = List.of();
    public float shipYaw;
}
