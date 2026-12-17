package com.ourmagic.runic;

import com.ourmagic.registry.ModEntities;
import com.ourmagic.magic.spell.shapes.SpellTarget;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;

/** A fired arrow owns exactly one serialized equipment stack; never references inventory ammunition. */
public final class RunicArrowEntity extends AbstractArrow {
    private ItemStack ammunition=ItemStack.EMPTY;
    private boolean impactSpent;
    public RunicArrowEntity(EntityType<? extends RunicArrowEntity> type,Level level){super(type,level);}
    public RunicArrowEntity(Level level,LivingEntity shooter,ItemStack stack){
        this(ModEntities.RUNIC_ARROW.get(),level);
        setOwner(shooter);
        setPos(shooter.getX(),shooter.getEyeY()-.1,shooter.getZ());
        ammunition=stack.copyWithCount(1);
        pickup=shooter instanceof net.minecraft.world.entity.player.Player?Pickup.ALLOWED:Pickup.DISALLOWED;
    }
    private boolean eligible(){
        return !level().isClientSide&&pickup==Pickup.ALLOWED&&RunicAssembly.ARROW.valid(ammunition)
            &&getOwner() instanceof ServerPlayer owner&&owner.serverLevel()==level()&&owner.isAlive()&&!owner.isSpectator();
    }
    private void cast(RunicSpellBindings.Trigger trigger,SpellTarget target){
        if(eligible()){
            RunicSpellBindings.activate((ServerPlayer)getOwner(),ammunition,trigger,target);
            // Transient presentation timestamps are not part of the recoverable arrow's identity.
            ammunition.getOrCreateTag().remove("OurMagicArtifactPulse");
        }
    }
    @Override public void tick(){
        if(!level().isClientSide&&!RunicAssembly.ARROW.valid(ammunition)){discard();return;}
        super.tick();
        if(!isRemoved()&&!inGround&&!impactSpent&&tickCount%10==0&&getDeltaMovement().lengthSqr()>.01)
            cast(RunicSpellBindings.Trigger.FLIGHT,SpellTarget.point(position()));
    }
    @Override protected void onHitEntity(EntityHitResult hit){
        super.onHitEntity(hit);
        if(!level().isClientSide&&!impactSpent){
            impactSpent=true;
            if(hit.getEntity() instanceof LivingEntity living&&living.isAlive()){
                var target=SpellTarget.living(living);
                cast(RunicSpellBindings.Trigger.ENTITY_HIT,target);
                cast(RunicSpellBindings.Trigger.IMPACT,target);
            }
        }
    }
    @Override protected void onHitBlock(BlockHitResult hit){
        super.onHitBlock(hit);
        if(!level().isClientSide&&!impactSpent){
            impactSpent=true;
            var target=SpellTarget.block(hit.getBlockPos());
            cast(RunicSpellBindings.Trigger.BLOCK_HIT,target);
            cast(RunicSpellBindings.Trigger.IMPACT,target);
        }
    }
    @Override protected ItemStack getPickupItem(){
        if(pickup!=Pickup.ALLOWED)return ItemStack.EMPTY;
        RunicInscriptions.pruneCooldowns(ammunition,level().getGameTime());
        return ammunition.copyWithCount(1);
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);
        tag.put("RunicAmmunition",ammunition.save(new CompoundTag()));
        tag.putBoolean("RunicImpactSpent",impactSpent);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);
        ammunition=ItemStack.of(tag.getCompound("RunicAmmunition"));
        if(!ammunition.isEmpty())ammunition.setCount(1);
        impactSpent=tag.getBoolean("RunicImpactSpent");
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return net.minecraftforge.network.NetworkHooks.getEntitySpawningPacket(this);}
}
