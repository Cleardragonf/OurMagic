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
    public boolean needsVillageMana() { return mana <= 55; }
    public void restoreVillageMana() { mana = Math.min(60, mana + 5); }
    public int castingTicks() { return entityData.get(CAST); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Goal() {
            private LivingEntity patient;
            private int ticks;
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
            @Override public boolean canUse() {
                if (cooldown > 0 || mana < 12) return false;
                patient = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8),
                        e -> e.isAlive() && (e instanceof net.minecraft.world.entity.npc.Villager
                                || e instanceof RunicSentinelEntity || e instanceof SpellwardenEntity
                                || e instanceof ArcaneRangerEntity || e instanceof RunicGolemEntity)
                                && distanceToSqr(e) <= 64
                                && e.getHealth() <= e.getMaxHealth() - 6 && hasLineOfSight(e))
                        .stream().min(java.util.Comparator.comparingDouble(e -> e.getHealth() / e.getMaxHealth())).orElse(null);
                return patient != null;
            }
            @Override public boolean canContinueToUse() {
                return patient != null && patient.isAlive() && distanceToSqr(patient) <= 64
                        && hasLineOfSight(patient) && mana >= 12 && cooldown == 0 && ticks < 20;
            }
            @Override public void start() { ticks = 0; getNavigation().stop(); }
            @Override public void tick() {
                if (patient == null) return;
                getLookControl().setLookAt(patient, 30, 30);
                entityData.set(CAST, -(++ticks));
                if (ticks >= 20 && level() instanceof ServerLevel server && patient.isAlive()
                        && hasLineOfSight(patient) && distanceToSqr(patient) <= 64 && mana >= 12) {
                    mana -= 12;
                    patient.heal(6);
                    server.sendParticles(ParticleTypes.HEART, patient.getX(), patient.getY() + 1,
                            patient.getZ(), 6, 0.3, 0.4, 0.3, 0);
                    cooldown = 60;
                }
            }
            @Override public void stop() { patient = null; entityData.set(CAST, 0); }
            @Override public boolean requiresUpdateEveryTick() { return true; }
        });
        goalSelector.addGoal(2, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
            @Override public boolean canUse() { return getTarget() instanceof Monster && getTarget().isAlive(); }
            @Override public void tick() {
                LivingEntity target = getTarget();
                if (target == null) return;
                getLookControl().setLookAt(target, 30, 30);
                double range = com.ourmagic.magic.village.VillageDefensivePosition.elevated(SpellwardenEntity.this) ? 324 : 144;
                if (distanceToSqr(target) > range || !hasLineOfSight(target)) {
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
        goalSelector.addGoal(3, new com.ourmagic.magic.village.VillagePatrolGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true));
    }
    @Override public boolean canAttack(LivingEntity target) {
        return target instanceof Monster && isWithinRestriction(target.blockPosition()) && super.canAttack(target);
    }
    @Override public void aiStep() {
        super.aiStep();
        if (!level().isClientSide) {
            if (cooldown > 0) cooldown--;
            if (cooldown == 0 && mana >= 15 && getHealth() <= getMaxHealth() * 0.4F) {
                mana -= 15;
                addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 100, 0));
                cooldown = 100;
                entityData.set(CAST, 0);
                if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 1, getZ(), 24, 0.5, 0.8, 0.5, 0.1);
            }
            if (castingTicks() != 0 && tickCount % 4 == 0 && level() instanceof ServerLevel server) {
                double angle = tickCount * 0.25;
                for (int side : new int[]{-1,1}) {
                    server.sendParticles(castingTicks() < 0 ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.ENCHANT,
                            getX()+side*Math.cos(angle)*0.65, getY()+1.3,
                            getZ()+side*Math.sin(angle)*0.65, 2, 0.08, 0.08, 0.08, 0.02);
                }
            }
            if (tickCount % 20 == 0 && mana < 60) mana++;
        }
    }
    @Override public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, MobSpawnType reason,
            @org.jetbrains.annotations.Nullable SpawnGroupData data, @org.jetbrains.annotations.Nullable CompoundTag tag) {
        var result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        restrictTo(blockPosition(), 24);
        setItemSlot(EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(com.ourmagic.registry.ModItems.WAND.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        return result;
    }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("VillageMana", mana);
        if (hasRestriction()) tag.putLong("VillageHome", getRestrictCenter().asLong());
        tag.putInt("CastCooldown", cooldown);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("VillageMana")) mana = Math.max(0, Math.min(60, tag.getInt("VillageMana")));
        cooldown = Math.max(0, tag.getInt("CastCooldown"));
        if (tag.contains("VillageHome")) restrictTo(net.minecraft.core.BlockPos.of(tag.getLong("VillageHome")), 24);
    }
}
