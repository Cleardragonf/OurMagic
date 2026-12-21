package com.ourmagic.entity;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.syncher.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import java.util.EnumSet;

public class SpellwardenEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> CAST = SynchedEntityData.defineId(SpellwardenEntity.class, EntityDataSerializers.INT);
    private int mana = 60;
    private int cooldown;
    public SpellwardenEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }
    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 24);
    }
    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CAST, 0);
    }
    public int castingTicks() { return entityData.get(CAST); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
            @Override public boolean canUse() { return getTarget() instanceof Monster && getTarget().isAlive(); }
            @Override public void tick() {
                LivingEntity target = getTarget();
                if (target == null) return;
                getLookControl().setLookAt(target, 30, 30);
                if (distanceToSqr(target) > 144 || !hasLineOfSight(target)) {
                    entityData.set(CAST, 0);
                    getNavigation().moveTo(target, 0.9);
                    return;
                }
                getNavigation().stop();
                if (cooldown > 0 || mana < 8) return;
                int ticks = castingTicks() + 1;
                entityData.set(CAST, ticks);
                if (ticks >= 20) {
                    if (level() instanceof ServerLevel server && canAttack(target) && hasLineOfSight(target)) {
                        mana -= 8;
                        target.hurt(damageSources().magic(), 5);
                        Vec3 from = getEyePosition(), to = target.getEyePosition();
                        for (int i = 0; i <= 12; i++) {
                            Vec3 p = from.lerp(to, i / 12.0);
                            server.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                        }
                    }
                    cooldown = 40;
                    entityData.set(CAST, 0);
                }
            }
            @Override public void stop() { entityData.set(CAST, 0); }
            @Override public boolean requiresUpdateEveryTick() { return true; }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true));
    }
    @Override public boolean canAttack(LivingEntity target) {
        return target instanceof Monster && super.canAttack(target);
    }
    @Override public void aiStep() {
        super.aiStep();
        if (!level().isClientSide) {
            if (cooldown > 0) cooldown--;
            if (tickCount % 20 == 0 && mana < 60) mana++;
        }
    }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("VillageMana", mana);
        tag.putInt("CastCooldown", cooldown);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("VillageMana")) mana = Math.max(0, Math.min(60, tag.getInt("VillageMana")));
        cooldown = Math.max(0, tag.getInt("CastCooldown"));
    }
}
