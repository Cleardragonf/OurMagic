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
        goalSelector.addGoal(2, new RangedBowAttackGoal<>(this, 1.0, 30, 16));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                target -> isWithinRestriction(target.blockPosition())));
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
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, new ItemStack(Items.ARROW), power);
        double x = target.getX() - getX(), z = target.getZ() - getZ();
        double y = target.getY(0.333) - arrow.getY() + Math.sqrt(x*x+z*z)*0.2;
        arrow.shoot(x, y, z, 1.6F, 4.0F);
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
