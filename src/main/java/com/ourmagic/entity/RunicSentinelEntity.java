package com.ourmagic.entity;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

public class RunicSentinelEntity extends PathfinderMob {
    private int shieldCooldown;
    public RunicSentinelEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.ARMOR, 4);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Goal() {
            private int ticks;
            { setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK)); }
            @Override public boolean canUse() {
                LivingEntity enemy = getTarget();
                return shieldCooldown == 0 && enemy != null && canAttack(enemy)
                        && distanceToSqr(enemy) <= 16 && hasLineOfSight(enemy)
                        && getOffhandItem().is(Items.SHIELD);
            }
            @Override public boolean canContinueToUse() {
                return ticks < 24 && getTarget() != null && getTarget().isAlive()
                        && distanceToSqr(getTarget()) <= 25 && getOffhandItem().is(Items.SHIELD);
            }
            @Override public boolean requiresUpdateEveryTick() { return true; }
            @Override public void start() {
                ticks = 0;
                getNavigation().stop();
                startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
            }
            @Override public void tick() {
                ticks++;
                if (getTarget() != null) getLookControl().setLookAt(getTarget(), 30, 30);
            }
            @Override public void stop() {
                stopUsingItem();
                shieldCooldown = 80;
            }
        });
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(3, new com.ourmagic.magic.village.VillagePatrolGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                target -> !(target instanceof Creeper) && isWithinRestriction(target.blockPosition())));
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && shieldCooldown > 0) shieldCooldown--;
    }

    @Override public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST)
                && level() instanceof net.minecraft.server.level.ServerLevel server) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                    target.getX(), target.getY()+target.getBbHeight()*0.5, target.getZ(), 12, 0.3, 0.4, 0.3, 0.08);
        }
        return hit;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return target instanceof Monster && !(target instanceof Creeper)
                && isWithinRestriction(target.blockPosition()) && super.canAttack(target);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            MobSpawnType reason, @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        var result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        restrictTo(blockPosition(), 24);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        setDropChance(EquipmentSlot.OFFHAND, 0);
        return result;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (hasRestriction()) tag.putLong("VillageHome", getRestrictCenter().asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("VillageHome")) restrictTo(BlockPos.of(tag.getLong("VillageHome")), 24);
    }
}
