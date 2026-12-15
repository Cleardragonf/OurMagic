package com.ourmagic.magic.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/** Shared dimensions of the horizontal ritual portal, independent of the chalk radius. */
public final class RitualPortalGeometry {
    public static final double HALF_WIDTH=1.5;
    public static final double SURFACE_Y=.045;
    private RitualPortalGeometry(){}
    public static AABB entrance(BlockPos center){
        return new AABB(center.getX()+.5-HALF_WIDTH,center.getY()-.05,center.getZ()+.5-HALF_WIDTH,
                center.getX()+.5+HALF_WIDTH,center.getY()+1.25,center.getZ()+.5+HALF_WIDTH);
    }
}
