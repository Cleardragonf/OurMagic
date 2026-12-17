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
    private boolean boostSpent;
    private boolean paidShot;
    private RunicRangedStats.Arrow stats(){return RunicRangedStats.arrow(level().isClientSide?visualStack():ammunition);}
    private static final net.minecraft.network.syncher.EntityDataAccessor<ItemStack> VISUAL=net.minecraft.network.syncher.SynchedEntityData.defineId(RunicArrowEntity.class,net.minecraft.network.syncher.EntityDataSerializers.ITEM_STACK);
    @Override protected void defineSynchedData(){super.defineSynchedData();entityData.define(VISUAL,ItemStack.EMPTY);}
    public ItemStack visualStack(){return entityData.get(VISUAL);}
    private void syncAppearance(){if(!level().isClientSide)entityData.set(VISUAL,ammunition.copy());}
    public RunicArrowEntity(EntityType<? extends RunicArrowEntity> type,Level level){super(type,level);}
    public RunicArrowEntity(Level level,LivingEntity shooter,ItemStack stack){
        this(ModEntities.RUNIC_ARROW.get(),level);
        setOwner(shooter);
        setPos(shooter.getX(),shooter.getEyeY()-.1,shooter.getZ());
        ammunition=stack.copyWithCount(1);syncAppearance();
        setBaseDamage(getBaseDamage()*stats().damage());
        paidShot=shooter instanceof ServerPlayer player&&!player.getAbilities().instabuild&&!(player.getUseItem().getItem() instanceof net.minecraft.world.item.CrossbowItem);
        pickup=shooter instanceof net.minecraft.world.entity.player.Player?Pickup.ALLOWED:Pickup.DISALLOWED;
    }
    @Override public void shoot(double x,double y,double z,float velocity,float inaccuracy){var s=stats();super.shoot(x,y,z,velocity*s.speed(),inaccuracy*s.spread());}
    private boolean eligible(){
        return !level().isClientSide&&paidShot&&pickup==Pickup.ALLOWED&&RunicAssembly.ARROW.valid(ammunition)
            &&getOwner() instanceof ServerPlayer owner&&owner.serverLevel()==level()&&owner.isAlive()&&!owner.isSpectator();
    }
    private void cast(RunicSpellBindings.Trigger trigger,SpellTarget target){
        if(eligible()){
            RunicSpellBindings.activate((ServerPlayer)getOwner(),ammunition,trigger,target);
            // Transient presentation timestamps are not part of the recoverable arrow's identity.
            ammunition.getOrCreateTag().remove("OurMagicArtifactPulse");syncAppearance();
        }
    }
    @Override public void tick(){
        if(!level().isClientSide&&!RunicAssembly.ARROW.valid(ammunition)){discard();return;}
        if(!level().isClientSide&&!paidShot)pickup=Pickup.DISALLOWED;
        super.tick();
        if(!isRemoved()&&!inGround&&!impactSpent&&!isNoGravity()&&!isInWater())setDeltaMovement(getDeltaMovement().add(0,.05-stats().gravity(),0));
        if(eligible()&&!isRemoved()&&!inGround&&!impactSpent&&!boostSpent&&getDeltaMovement().lengthSqr()>.25){
            boostSpent=true;
            if(RunicInscriptions.consume(ammunition,RunicRune.SURGE,40)){
                setDeltaMovement(getDeltaMovement().scale(1.12));hasImpulse=true;syncAppearance();
            }
        }
        if(!level().isClientSide&&!isRemoved()&&!inGround&&!impactSpent&&tickCount%3==0&&eligible()&&RunicInscriptions.awakened(ammunition)&&level() instanceof net.minecraft.server.level.ServerLevel server){
            for(var type:com.ourmagic.magic.energy.MagicEnergyType.values())if(RunicInscriptions.charge(ammunition,type)>0){
                int c=type.color();var dust=new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(((c>>16)&255)/255f,((c>>8)&255)/255f,(c&255)/255f),.65f);
                server.sendParticles(dust,getX(),getY(),getZ(),1,.025,.025,.025,0);
            }
        }
        if(!isRemoved()&&!inGround&&!impactSpent&&tickCount%10==0&&getDeltaMovement().lengthSqr()>.01)
            cast(RunicSpellBindings.Trigger.FLIGHT,SpellTarget.point(position()));
    }
    @Override protected void onHitEntity(EntityHitResult hit){
        // Non-destructive game effects only; no armor-bypass or real-world ballistics model.
        super.onHitEntity(hit);
        if(!level().isClientSide&&!impactSpent){
            impactSpent=true;
            if(hit.getEntity() instanceof LivingEntity living&&living.isAlive()){
                if(eligible()){
                    switch(stats().head()){
                        case BLUNT -> living.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,30,0));
                        case BARBED -> living.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,50,0));
                        case CRESCENT -> living.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS,30,0));
                        default -> {}
                    }
                    if(RunicInscriptions.consume(ammunition,RunicRune.FLAME,30)){living.setSecondsOnFire(3);syncAppearance();}
                }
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
        if(!paidShot||pickup!=Pickup.ALLOWED)return ItemStack.EMPTY;
        RunicInscriptions.pruneCooldowns(ammunition,level().getGameTime());
        return ammunition.copyWithCount(1);
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);
        tag.put("RunicAmmunition",ammunition.save(new CompoundTag()));
        tag.putBoolean("RunicImpactSpent",impactSpent);tag.putBoolean("RunicBoostSpent",boostSpent);tag.putBoolean("RunicPaidShot",paidShot);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);
        ammunition=ItemStack.of(tag.getCompound("RunicAmmunition"));
        if(!ammunition.isEmpty())ammunition.setCount(1);
        impactSpent=tag.getBoolean("RunicImpactSpent");boostSpent=tag.getBoolean("RunicBoostSpent");paidShot=tag.getBoolean("RunicPaidShot");syncAppearance();
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return net.minecraftforge.network.NetworkHooks.getEntitySpawningPacket(this);}
}
