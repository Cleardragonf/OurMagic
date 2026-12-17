package com.ourmagic.runic;

import com.ourmagic.magic.energy.MagicEnergyType;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.joml.Vector3f;

/** Presentation only: never spends or restores charge. */
public final class RunicArtifactFeedback {
    private RunicArtifactFeedback(){}
    public static Vec3 origin(ServerPlayer owner,ItemStack stack){
        var kind=RunicInscriptions.kind(stack);
        if(kind==null)return owner.getEyePosition();
        var p=owner.position();
        double h=owner.getBbHeight();
        return switch(kind){
            case HELMET->p.add(0,h*.9,0);
            case CHESTPLATE->p.add(0,h*.67,0);
            case LEGGINGS->p.add(0,h*.35,0);
            case BOOTS->p.add(0,.12,0);
            default->{
                var forward=owner.getLookAngle();
                var side=new Vec3(forward.z,0,-forward.x).normalize();
                boolean off=owner.getOffhandItem()==stack;
                boolean right=owner.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT;
                yield p.add(0,h*.65,0).add(forward.scale(.45)).add(side.scale((right!=off?.32:-.32)));
            }
        };
    }
    public static void castRecipe(ServerPlayer owner,ItemStack stack,AsuranSpellRecipe recipe,Vec3 target){
        var costs=RunicEnergyProfile.costs(stack,recipe);
        for(var entry:costs.entrySet())cast(owner,stack,entry.getKey(),target,entry.getValue());
    }
    public static void cast(ServerPlayer owner,ItemStack stack,MagicEnergyType type,Vec3 target,int cost){
        long now=owner.serverLevel().getGameTime();
        var pulse=stack.getOrCreateTag().getCompound("OurMagicArtifactPulse");
        pulse.putLong(type.serializedName(),now);stack.getOrCreateTag().put("OurMagicArtifactPulse",pulse);
        var level=owner.serverLevel();var start=origin(owner,stack);
        int c=type.color();var dust=new DustParticleOptions(new Vector3f(((c>>16)&255)/255f,((c>>8)&255)/255f,(c&255)/255f),.9f);
        level.sendParticles(dust,start.x,start.y,start.z,12,.14,.14,.14,.025);
        if(RunicInscriptions.kind(stack)==RunicAssembly.BOOTS){
            level.sendParticles(dust,start.x-.13,start.y,start.z,5,.07,.04,.07,.01);
            level.sendParticles(dust,start.x+.13,start.y,start.z,5,.07,.04,.07,.01);
        }
        if(target!=null&&start.distanceToSqr(target)>1&&start.distanceToSqr(target)<1024){
            int steps=Math.min(24,Math.max(4,(int)start.distanceTo(target)*3));
            for(int i=1;i<=steps;i++){var p=start.lerp(target,i/(double)steps);level.sendParticles(dust,p.x,p.y,p.z,1,0,0,0,0);}
        }
        if(RunicInscriptions.charge(stack,type)<cost){
            owner.displayClientMessage(net.minecraft.network.chat.Component.literal(stack.getHoverName().getString()+" — "+type.displayName()+" charge too low for this spell"),true);
            level.playSound(null,owner.blockPosition(),SoundEvents.AMETHYST_BLOCK_HIT,SoundSource.PLAYERS,.45f,.65f);
        }else level.playSound(null,owner.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.3f,1.35f);
        owner.getInventory().setChanged();
        owner.containerMenu.broadcastChanges();
    }
}
