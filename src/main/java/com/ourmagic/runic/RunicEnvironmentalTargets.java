package com.ourmagic.runic;

import com.ourmagic.magic.spell.shapes.SpellTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Bounded, loaded, applicable block targets. No forced loading or arbitrary look-ray casting. */
public final class RunicEnvironmentalTargets {
    private RunicEnvironmentalTargets(){}
    public static boolean canFreeze(ServerPlayer owner,SpellTarget target,ItemStack equipment){
        if(target==null||target.block().isEmpty()||owner.isSpectator()||!owner.getAbilities().mayBuild)return false;
        BlockPos p=target.block().get();var level=owner.serverLevel();
        return level.hasChunkAt(p)&&level.getWorldBorder().isWithinBounds(p)&&owner.distanceToSqr(Vec3.atCenterOf(p))<=36
            &&level.mayInteract(owner,p)&&owner.mayUseItemAt(p,Direction.UP,equipment)
            &&level.getBlockState(p).is(Blocks.WATER)&&level.getFluidState(p).isSource()
            &&level.getBlockState(p.above()).isAir()&&level.isUnobstructed(Blocks.FROSTED_ICE.defaultBlockState(),p,net.minecraft.world.phys.shapes.CollisionContext.empty());
    }
    public static SpellTarget waterAhead(ServerPlayer owner,ItemStack equipment){
        var motion=owner.getDeltaMovement();
        var direction=new Vec3(motion.x,0,motion.z);
        if(direction.lengthSqr()<.0004)direction=new Vec3(owner.getLookAngle().x,0,owner.getLookAngle().z);
        direction=direction.normalize();
        for(double distance:new double[]{1.1,.55,0}){
            var at=owner.position().add(direction.scale(distance));
            BlockPos p=BlockPos.containing(at.x,owner.getY()-.25,at.z);
            var target=SpellTarget.block(p);
            if(canFreeze(owner,target,equipment))return target;
        }
        return null;
    }
}
