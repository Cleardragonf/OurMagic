package com.ourmagic.magic.creation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import java.util.*;

/** Shared, side-neutral targeting and voxel geometry. */
public final class CreationGeometry {
    private CreationGeometry() {}
    public static final double TARGET_RANGE = 24;
    public static List<BlockPos> target(Player p, CreationSpell spell, float partialTick) {
        Vec3 eye=p.getEyePosition(partialTick);
        BlockHitResult hit=p.level().clip(new ClipContext(eye,eye.add(p.getViewVector(partialTick).scale(TARGET_RANGE)),ClipContext.Block.OUTLINE,spell.operation().equals("dig")?ClipContext.Fluid.ANY:ClipContext.Fluid.NONE,p));
        if(hit.getType()!=HitResult.Type.BLOCK) return List.of();
        Direction facing=spell.direction().equals("player_facing")?p.getDirection():Direction.byName(spell.direction());
        if(facing==null) return List.of();
        BlockPos anchor=spell.operation().equals("dig")?hit.getBlockPos():hit.getBlockPos().relative(hit.getDirection());
        return geometry(spell,anchor,facing);
    }
    public static List<BlockPos> geometry(CreationSpell s,BlockPos anchor,Direction facing) {
        int w=Math.abs(s.width()),h=Math.abs(s.height()),d=Math.abs(s.depth());
        Direction right=facing.getClockWise();
        List<BlockPos> result=new ArrayList<>();
        for(int y=0;y<h;y++) for(int z=0;z<d;z++) for(int x=0;x<w;x++){
            double nx=(2*x+1-w)/(double)w,ny=(2*y+1-h)/(double)h,nz=(2*z+1-d)/(double)d;
            if(s.shape().equals("sphere") && nx*nx+ny*ny+nz*nz>1 || s.shape().equals("cylinder") && nx*nx+nz*nz>1) continue;
            if(s.shape().equals("hollow") && x>0 && x<w-1 && y>0 && y<h-1 && z>0 && z<d-1) continue;
            int dx=x*Integer.signum(s.width()),dy=y*Integer.signum(s.height()),dz=z*Integer.signum(s.depth());
            result.add(anchor.relative(right,dx).above(dy).relative(facing,dz));
        }
        return List.copyOf(result);
    }
}
