package com.ourmagic.entity;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

public class ArcaneRangerEntity extends PathfinderMob implements RangedAttackMob {
    public ArcaneRangerEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }
    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 32)
                .add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.FOLLOW_RANGE, 28)
                .add(Attributes.ARMOR, 2);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new GuardianBowGoal());
        goalSelector.addGoal(3, new com.ourmagic.magic.village.VillagePatrolGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                target -> isWithinRestriction(target.blockPosition())));
    }
    // Skeleton-inspired bow movement, without inheriting hostile Monster AI.
    private final class GuardianBowGoal extends Goal {
        private int visibleTicks, cooldown, strafeTicks;
        private boolean clockwise, backwards;
        GuardianBowGoal() { setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() {
            return getTarget() != null && canAttack(getTarget()) && getMainHandItem().is(Items.BOW);
        }
        @Override public boolean canContinueToUse() { return canUse(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { setAggressive(true); }
        @Override public void stop() {
            setAggressive(false);
            stopUsingItem();
            getNavigation().stop();
            visibleTicks = strafeTicks = cooldown = 0;
        }
        @Override public void tick() {
            LivingEntity enemy = getTarget();
            if (enemy == null) return;
            double distance = distanceToSqr(enemy);
            boolean visible = hasLineOfSight(enemy);
            if (visible != (visibleTicks > 0)) visibleTicks = 0;
            visibleTicks += visible ? 1 : -1;
            boolean elevated = com.ourmagic.magic.village.VillageDefensivePosition.elevated(ArcaneRangerEntity.this);
            double range = elevated ? 576 : 256;
            if (elevated && visible && distance <= range) {
                getNavigation().stop();
                getMoveControl().strafe(0,0);
                strafeTicks = 0;
            } else if (distance <= range && visibleTicks >= 20) {
                getNavigation().stop();
                strafeTicks++;
                if (strafeTicks >= 20) {
                    if (getRandom().nextFloat() < 0.3F) clockwise = !clockwise;
                    if (getRandom().nextFloat() < 0.3F) backwards = !backwards;
                    strafeTicks = 0;
                }
                if (distance > 192) backwards = false;
                else if (distance < 64) backwards = true;
                getMoveControl().strafe(backwards ? -0.5F : 0.5F, clockwise ? 0.5F : -0.5F);
            } else {
                getNavigation().moveTo(enemy, 1.0);
                strafeTicks = 0;
            }
            getLookControl().setLookAt(enemy, 30, 30);
            if (cooldown > 0) cooldown--;
            if (isUsingItem()) {
                if (visibleTicks < -20) stopUsingItem();
                else if (visible && getTicksUsingItem() >= 20) {
                    int draw = getTicksUsingItem();
                    stopUsingItem();
                    performRangedAttack(enemy, BowItem.getPowerForTime(draw));
                    cooldown = 30;
                }
            } else if (cooldown == 0 && visible && distance <= range) {
                startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
            }
        }
    }
    @Override public boolean canAttack(LivingEntity target) {
        return target instanceof Monster && isWithinRestriction(target.blockPosition()) && super.canAttack(target);
    }
    @Override public void performRangedAttack(LivingEntity target, float power) {
        if (level().isClientSide || !canAttack(target) || !hasLineOfSight(target)) return;
        // Do not release a shot through a nearby friendly entity.
        var from = getEyePosition();
        var to = target.getBoundingBox().getCenter();
        var bounds = new net.minecraft.world.phys.AABB(from, to).inflate(0.5);
        for (LivingEntity ally : level().getEntitiesOfClass(LivingEntity.class, bounds,
                e -> e != this && e != target && !(e instanceof Monster))) {
            if (ally.getBoundingBox().inflate(0.4).clip(from, to).isPresent()) return;
        }
        boolean empowered = level() instanceof net.minecraft.server.level.ServerLevel server
                && getPersistentData().contains("OurMagicBarracks")
                && com.ourmagic.magic.ward.WorldWards.supplyVillageGuardian(server,
                    BlockPos.of(getPersistentData().getLong("OurMagicBarracks")).offset(5,0,3), blockPosition(), 30);
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, new ItemStack(Items.ARROW), power);
        double x = target.getX() - getX(), z = target.getZ() - getZ();
        double y = target.getY(0.333) - arrow.getY() + Math.sqrt(x*x+z*z)*0.2;
        arrow.shoot(x, y, z, 1.6F, 4.0F);
        if (empowered) {
            arrow.setBaseDamage(arrow.getBaseDamage()+1.5);
            arrow.setCritArrow(true);
            if (level() instanceof net.minecraft.server.level.ServerLevel server)
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                        getX(), getEyeY(), getZ(), 10, 0.2, 0.2, 0.2, 0.06);
        }
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        level().addFreshEntity(arrow);
        playSound(net.minecraft.sounds.SoundEvents.ARROW_SHOOT, 1, 1);
    }
    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            MobSpawnType reason, @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        var result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        restrictTo(blockPosition(), 24);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        setDropChance(EquipmentSlot.MAINHAND, 0);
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
