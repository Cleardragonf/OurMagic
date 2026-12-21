package com.ourmagic.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.level.Level;

public class CorruptedArcanistEntity extends Evoker {
    public CorruptedArcanistEntity(EntityType<? extends Evoker> type, Level level) { super(type, level); }
    public static AttributeSupplier.Builder createAttributes() {
        return Evoker.createAttributes().add(Attributes.MAX_HEALTH, 32).add(Attributes.MOVEMENT_SPEED, 0.28);
    }
    @Override protected void registerGoals() {
        super.registerGoals();
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, net.minecraft.world.entity.npc.Villager.class, true));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, RunicSentinelEntity.class, true));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, RunicGolemEntity.class, true));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, ArcaneRangerEntity.class, true));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, SpellwardenEntity.class, true));
    }
}
