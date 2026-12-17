package com.ourmagic.runic;

import com.ourmagic.OurMagic;
import com.ourmagic.magic.spell.shapes.SpellTarget;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;

/** Automatic equipment casting, never player mana or casting input. */
@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID)
public final class RunicEquipmentSpellEvents {
    private static final ThreadLocal<Boolean> CASTING=ThreadLocal.withInitial(()->false);
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void hurt(LivingHurtEvent event){
        if(CASTING.get()||RunicEquipmentBehaviors.secondaryAttack()||event.isCanceled()||event.getAmount()<=0)return;
        CASTING.set(true);
        try{
            if(event.getSource().getEntity() instanceof ServerPlayer owner
                &&event.getSource().getDirectEntity()==owner&&event.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
                &&RunicInscriptions.kind(owner.getMainHandItem())!=null&&RunicInscriptions.kind(owner.getMainHandItem()).weapon())
                RunicSpellBindings.activate(owner,owner.getMainHandItem(),RunicSpellBindings.Trigger.HIT,SpellTarget.living(event.getEntity()));
            if(event.getEntity() instanceof ServerPlayer owner){
                for(var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){
                    var stack=owner.getItemBySlot(slot);
                    if(RunicInscriptions.kind(stack)==null)continue;
                    if(RunicSpellBindings.activate(owner,stack,RunicSpellBindings.Trigger.HURT,event.getSource().getEntity() instanceof net.minecraft.world.entity.LivingEntity attacker?SpellTarget.living(attacker):null))break;
                }
            }
        }finally{CASTING.set(false);}
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void block(ShieldBlockEvent event){
        if(CASTING.get()||event.isCanceled()||event.getBlockedDamage()<=0||!(event.getEntity() instanceof ServerPlayer owner))return;
        var shield=owner.getUseItem();if(RunicInscriptions.kind(shield)!=RunicAssembly.SHIELD)return;
        CASTING.set(true);try{RunicSpellBindings.activate(owner,shield,RunicSpellBindings.Trigger.BLOCK,event.getDamageSource().getEntity() instanceof net.minecraft.world.entity.LivingEntity attacker?SpellTarget.living(attacker):null);}finally{CASTING.set(false);}
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void mine(BlockEvent.BreakEvent event){
        if(CASTING.get()||event.isCanceled()||!(event.getPlayer() instanceof ServerPlayer owner)||owner.isCreative())return;
        var tool=owner.getMainHandItem();
        if((RunicInscriptions.kind(tool)==null||!RunicInscriptions.kind(tool).tool())||!tool.isCorrectToolForDrops(event.getState()))return;
        CASTING.set(true);try{RunicSpellBindings.activate(owner,tool,RunicSpellBindings.Trigger.MINE,SpellTarget.block(event.getPos()));}finally{CASTING.set(false);}
        // Gather uses already-existing dropped entities; the just-mined block's drops may not exist yet.
        var drops=owner.serverLevel().getEntitiesOfClass(ItemEntity.class,new AABB(event.getPos()).inflate(3),e->e.isAlive()&&!e.hasPickUpDelay());
        CASTING.set(true);try{
            for(var drop:drops)if(RunicSpellBindings.activate(owner,tool,RunicSpellBindings.Trigger.MINE,SpellTarget.entity(drop)))break;
        }finally{CASTING.set(false);}
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void contact(net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock event){
        if(CASTING.get()||event.isCanceled()||!(event.getEntity() instanceof ServerPlayer owner))return;
        if(event.getAction()!=net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action.START)return;
        var stack=owner.getMainHandItem();var k=RunicInscriptions.kind(stack);
        if(k==null||(!k.weapon()&&!k.tool()))return;
        CASTING.set(true);try{RunicSpellBindings.activate(owner,stack,RunicSpellBindings.Trigger.CONTACT,SpellTarget.block(event.getPos()));}finally{CASTING.set(false);}
    }
    @SubscribeEvent
    public static void move(net.minecraftforge.event.TickEvent.PlayerTickEvent event){
        if(event.phase!=net.minecraftforge.event.TickEvent.Phase.END||CASTING.get()||!(event.player instanceof ServerPlayer owner)||owner.isSpectator() )return;
        if(owner.tickCount%10==0){
            CASTING.set(true);
            try{
                for(var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){
                    var item=owner.getItemBySlot(slot);
                    if(RunicInscriptions.kind(item)!=null&&RunicSpellBindings.activate(owner,item,RunicSpellBindings.Trigger.CONDITION,SpellTarget.living(owner)))break;
                }
            }finally{CASTING.set(false);}
        }
        if(owner.getAbilities().flying||owner.tickCount%2!=0||owner.getDeltaMovement().horizontalDistanceSqr()<.0004)return;
        var boots=owner.getItemBySlot(EquipmentSlot.FEET);
        if(RunicInscriptions.kind(boots)!=RunicAssembly.BOOTS||!RunicInscriptions.awakened(boots))return;
        var target=RunicEnvironmentalTargets.waterAhead(owner,boots);if(target==null)return;
        CASTING.set(true);try{RunicSpellBindings.activate(owner,boots,RunicSpellBindings.Trigger.MOVE,target);}finally{CASTING.set(false);}
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void fall(net.minecraftforge.event.entity.living.LivingFallEvent event){
        if(CASTING.get()||event.isCanceled()||event.getDistance()<3||!(event.getEntity() instanceof ServerPlayer owner))return;
        CASTING.set(true);try{RunicSpellBindings.activate(owner,owner.getItemBySlot(EquipmentSlot.FEET),RunicSpellBindings.Trigger.FALL,SpellTarget.block(owner.blockPosition().below()));}finally{CASTING.set(false);}
    }
}
