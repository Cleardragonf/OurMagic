package com.ourmagic.entity;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import net.minecraft.network.syncher.*;

public class CorruptedGolemEntity extends Raider {
    private static final EntityDataAccessor<Integer> SLAM = SynchedEntityData.defineId(CorruptedGolemEntity.class, EntityDataSerializers.INT);
    private int recovery;
    public CorruptedGolemEntity(EntityType<? extends Raider> type, Level level) { super(type, level); }
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,80)
            .add(Attributes.MOVEMENT_SPEED,0.19).add(Attributes.ATTACK_DAMAGE,10)
            .add(Attributes.ARMOR,8).add(Attributes.KNOCKBACK_RESISTANCE,0.8).add(Attributes.FOLLOW_RANGE,32);
    }
    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(SLAM,0); }
    public int slamTicks() { return entityData.get(SLAM); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(2,new MeleeAttackGoal(this,1.0,true) {
            @Override protected void checkAndPerformAttack(LivingEntity target,double distance) {
                if (distance <= getAttackReachSqr(target) && recovery == 0 && slamTicks() == 0 && canAttack(target))
                    entityData.set(SLAM,16);
            }
        });
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,0.65));
        goalSelector.addGoal(6,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,LivingEntity.class,10,true,false,CorruptedGolemEntity::victim));
    }
    @Override public void applyRaidBuffs(int wave, boolean unused) {}
    @Override public net.minecraft.sounds.SoundEvent getCelebrateSound() {
        return net.minecraft.sounds.SoundEvents.IRON_GOLEM_ATTACK;
    }
    private static boolean victim(LivingEntity e) {
        return e instanceof net.minecraft.world.entity.npc.Villager || e instanceof net.minecraft.world.entity.player.Player
            || e instanceof RunicSentinelEntity || e instanceof RunicGolemEntity || e instanceof ArcaneRangerEntity
            || e instanceof SpellwardenEntity || e instanceof net.minecraft.world.entity.animal.IronGolem;
    }
    @Override public boolean canAttack(LivingEntity e) { return victim(e) && super.canAttack(e); }
    @Override public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (recovery > 0) recovery--;
        int ticks = slamTicks();
        if (ticks <= 0) return;
        getNavigation().stop();
        entityData.set(SLAM,ticks-1);
        if (ticks == 6) {
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(2.5),
                    e -> canAttack(e) && distanceToSqr(e) <= 12.25 && hasLineOfSight(e))) {
                if (doHurtTarget(e)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0,0.32,0));
                    e.knockback(0.7,getX()-e.getX(),getZ()-e.getZ());
                }
            }
            if (level() instanceof net.minecraft.server.level.ServerLevel server)
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL,getX(),getY()+0.2,getZ(),30,1.2,0.2,1.2,0.08);
            playSound(net.minecraft.sounds.SoundEvents.IRON_GOLEM_ATTACK,1,0.7F);
            recovery = 30;
        }
    }
}
