package com.ourmagic.entity;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.*;
import org.jetbrains.annotations.Nullable;

public class RunicGolemEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> SLAM = SynchedEntityData.defineId(RunicGolemEntity.class, EntityDataSerializers.INT);
    private int recovery;
    public RunicGolemEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }
    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 80)
                .add(Attributes.MOVEMENT_SPEED, 0.20).add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 24);
    }
    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SLAM, 0);
    }
    public int slamTicks() { return entityData.get(SLAM); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true) {
            @Override protected void checkAndPerformAttack(LivingEntity target, double distance) {
                if (distance <= getAttackReachSqr(target) && recovery == 0 && slamTicks() == 0 && canAttack(target)) {
                    entityData.set(SLAM, 16);
                    getNavigation().stop();
                }
            }
        });
        goalSelector.addGoal(3, new com.ourmagic.magic.village.VillagePatrolGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.65));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                target -> !(target instanceof Creeper) && isWithinRestriction(target.blockPosition())));
    }
    @Override public boolean canAttack(LivingEntity target) {
        return target instanceof Monster && !(target instanceof Creeper)
                && isWithinRestriction(target.blockPosition()) && super.canAttack(target);
    }
    // Iron Golem-inspired launch: the slam can throw monsters upward, while
    // villagers, players, and allied guardians are never valid attack targets.
    @Override public boolean doHurtTarget(Entity entity) {
        if (!(entity instanceof Monster monster) || !canAttack(monster)) return false;
        boolean hit = super.doHurtTarget(monster);
        if (hit) monster.setDeltaMovement(monster.getDeltaMovement().add(0, 0.32, 0));
        return hit;
    }
    @Override public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (recovery > 0) recovery--;
        int ticks = slamTicks();
        if (ticks > 0) {
            getNavigation().stop();
            entityData.set(SLAM, ticks - 1);
            if (ticks == 6) {
                for (Monster enemy : level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(2.5),
                        e -> canAttack(e) && distanceToSqr(e) <= 12.25 && hasLineOfSight(e))) {
                    if (doHurtTarget(enemy)) enemy.knockback(0.7, getX() - enemy.getX(), getZ() - enemy.getZ());
                }
                if (level() instanceof net.minecraft.server.level.ServerLevel server) {
                    for (int i=0;i<24;i++) {
                        double angle = i * Math.PI / 12;
                        server.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                                getX()+Math.cos(angle)*2.5, getY()+0.15, getZ()+Math.sin(angle)*2.5,
                                1, 0, 0, 0, 0);
                    }
                    server.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, getX(), getY()+0.2, getZ(), 20, 1.2, 0.1, 1.2, 0.03);
                }
                playSound(net.minecraft.sounds.SoundEvents.IRON_GOLEM_ATTACK, 1, 0.7F);
                recovery = 30;
            }
        }
    }
    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            MobSpawnType reason, @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        var result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        restrictTo(blockPosition(), 24);
        return result;
    }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (hasRestriction()) tag.putLong("VillageHome", getRestrictCenter().asLong());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("VillageHome")) restrictTo(BlockPos.of(tag.getLong("VillageHome")), 24);
    }
}
