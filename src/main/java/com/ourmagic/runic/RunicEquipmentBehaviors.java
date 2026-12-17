package com.ourmagic.runic;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.Direction;

/** Bounded gameplay roles using vanilla/Forge interactions, separate from magical charge. */
public final class RunicEquipmentBehaviors {
    private RunicEquipmentBehaviors(){}
    private static final ThreadLocal<Boolean> SECONDARY=ThreadLocal.withInitial(()->false);
    public static boolean secondaryAttack(){return SECONDARY.get();}
    public static void afterHit(RunicAssembly kind,ItemStack stack,LivingEntity target,LivingEntity attacker){
        if(SECONDARY.get()||!(attacker instanceof Player player)||player.isSpectator()||!target.isAlive())return;
        if(kind==RunicAssembly.WARHAMMER){
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,25,0));
        }else if(kind==RunicAssembly.GREATSWORD){
            // Only nearby hostile mobs, never allies or bystanders. Secondary damage does not trigger equipment spells.
            var nearby=attacker.level().getEntitiesOfClass(Monster.class,target.getBoundingBox().inflate(1.25),
                mob->mob!=target&&mob.isAlive()&&!attacker.isAlliedTo(mob)&&attacker.hasLineOfSight(mob)&&attacker.distanceToSqr(mob)<=9);
            nearby.sort(java.util.Comparator.comparingDouble(attacker::distanceToSqr));
            SECONDARY.set(true);
            try{
                float damage=(float)Math.min(3,RunicEquipmentStats.of(kind,stack).attack()*.3);
                for(int i=0;i<Math.min(3,nearby.size());i++)nearby.get(i).hurt(attacker.damageSources().playerAttack(player),damage);
            }finally{SECONDARY.set(false);}
        }
    }
    public static float miningSpeed(RunicAssembly kind,ItemStack stack){
        var stats=RunicEquipmentStats.of(kind,stack);
        double hardness=0,stability=0;int n=0;
        for(var piece:kind.pieces(stack)){
            if(!(piece.slot().contains("tip")||piece.slot().equals("edge")))continue;
            var material=RunicMaterialStats.of(piece.metal());hardness+=material.hardness();stability+=material.stability();n++;
        }
        return (float)Math.max(2,Math.min(10,2+stats.miningLevel()*1.5+(hardness+stability)/Math.max(1,n)*.18));
    }
    public static InteractionResult useTool(RunicAssembly kind,UseOnContext ctx){
        Player player=ctx.getPlayer();var level=ctx.getLevel();var pos=ctx.getClickedPos();var stack=ctx.getItemInHand();
        if(player==null||player.isSpectator()||!player.getAbilities().mayBuild||!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,ctx.getClickedFace(),stack))return InteractionResult.PASS;
        BlockState state=level.getBlockState(pos),next=null;
        ToolAction action=null;
        if(kind==RunicAssembly.AXE){
            for(var candidate:new ToolAction[]{ToolActions.AXE_STRIP,ToolActions.AXE_SCRAPE,ToolActions.AXE_WAX_OFF}){
                next=state.getToolModifiedState(ctx,candidate,true);
                if(next!=null){action=candidate;break;}
            }
        }else if(kind==RunicAssembly.SHOVEL&&ctx.getClickedFace()!=Direction.DOWN&&level.getBlockState(pos.above()).isAir()){
            action=ToolActions.SHOVEL_FLATTEN;next=state.getToolModifiedState(ctx,action,true);
        }else if(kind==RunicAssembly.HOE&&ctx.getClickedFace()!=Direction.DOWN&&level.getBlockState(pos.above()).isAir()){
            // Rooted dirt has a special vanilla drop transaction; leave it to vanilla tools until implemented.
            if(state.is(Blocks.ROOTED_DIRT))return InteractionResult.PASS;
            action=ToolActions.HOE_TILL;next=state.getToolModifiedState(ctx,action,true);
        }
        if(next==null||next.equals(state))return InteractionResult.PASS;
        if(!level.isClientSide){
            // Forge modification hook is invoked once for the actual action after simulation.
            next=state.getToolModifiedState(ctx,action,false);
            if(next==null||next.equals(state))return InteractionResult.PASS;
            if(!level.setBlock(pos,next,11))return InteractionResult.FAIL;
            var sound=kind==RunicAssembly.HOE?SoundEvents.HOE_TILL:kind==RunicAssembly.SHOVEL?SoundEvents.SHOVEL_FLATTEN:
                action==ToolActions.AXE_SCRAPE?SoundEvents.AXE_SCRAPE:action==ToolActions.AXE_WAX_OFF?SoundEvents.AXE_WAX_OFF:SoundEvents.AXE_STRIP;
            level.playSound(null,pos,sound,SoundSource.BLOCKS,1,1);
            stack.hurtAndBreak(1,player,p->p.broadcastBreakEvent(ctx.getHand()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    public static String description(RunicAssembly kind,ItemStack stack){
        return switch(kind){
            case DAGGER->"Quick attacks | +5% held movement speed";
            case GREATSWORD->"Sweeping strike | Up to 3 nearby hostile mobs";
            case WARHAMMER->"Heavy impact | Brief Slowness";
            case SPEAR->"Extended melee reach | +0.75 blocks";
            case AXE->"Strip, scrape and unwax | Mining speed "+String.format(java.util.Locale.ROOT,"%.1f",miningSpeed(kind,stack));
            case SHOVEL->"Flatten paths | Mining speed "+String.format(java.util.Locale.ROOT,"%.1f",miningSpeed(kind,stack));
            case HOE->"Till soil | Mining speed "+String.format(java.util.Locale.ROOT,"%.1f",miningSpeed(kind,stack));
            case PICKAXE->"Material mining tier "+RunicEquipmentStats.of(kind,stack).miningLevel()+" | Speed "+String.format(java.util.Locale.ROOT,"%.1f",miningSpeed(kind,stack));
            default->"Balanced melee equipment";
        };
    }
}
