package com.ourmagic.runic;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.network.chat.Component;
import java.util.List;
public final class RunicCombatItem extends Item {
    private final RunicAssembly kind;
    public RunicCombatItem(RunicAssembly kind,Properties p){super(p.durability(1));this.kind=kind;}
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack,net.minecraft.world.item.enchantment.Enchantment enchantment){
        return enchantment!=net.minecraft.world.item.enchantment.Enchantments.MENDING&&super.canApplyAtEnchantingTable(stack,enchantment);
    }
    @Override public boolean isValidRepairItem(ItemStack stack,ItemStack ingredient){return false;}
    @Override public boolean isRepairable(ItemStack stack){return false;}
    @Override public int getMaxDamage(ItemStack stack){return RunicEquipmentStats.of(kind,stack).durability();}
    @Override public Multimap<Attribute,AttributeModifier> getAttributeModifiers(EquipmentSlot slot,ItemStack stack){
        if(slot!=EquipmentSlot.MAINHAND||!kind.valid(stack))return super.getAttributeModifiers(slot,stack);
        var s=RunicEquipmentStats.of(kind,stack);
        var modifiers=ImmutableMultimap.<Attribute,AttributeModifier>builder()
            .put(Attributes.ATTACK_DAMAGE,new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,"Runic damage",s.attack()-1,AttributeModifier.Operation.ADDITION))
            .put(Attributes.ATTACK_SPEED,new AttributeModifier(BASE_ATTACK_SPEED_UUID,"Runic speed",s.speed()-4,AttributeModifier.Operation.ADDITION));
        if(kind==RunicAssembly.SPEAR)modifiers.put(net.minecraftforge.common.ForgeMod.ENTITY_REACH.get(),new AttributeModifier(java.util.UUID.fromString("2df4f5e5-fd76-4c3c-a670-a88d97f8cbf3"),"Runic spear reach",0.75,AttributeModifier.Operation.ADDITION));
        if(kind==RunicAssembly.DAGGER)modifiers.put(Attributes.MOVEMENT_SPEED,new AttributeModifier(java.util.UUID.fromString("6b3534ab-e55a-4917-a3d4-62374e70242b"),"Runic dagger mobility",.05,AttributeModifier.Operation.MULTIPLY_TOTAL));
        return modifiers.build();
    }
    @Override public boolean hurtEnemy(ItemStack stack,LivingEntity target,LivingEntity attacker){if(!attacker.level().isClientSide&&kind.valid(stack))RunicEquipmentBehaviors.afterHit(kind,stack,target,attacker);
        stack.hurtAndBreak(1,attacker,e->e.broadcastBreakEvent(EquipmentSlot.MAINHAND));return true;}
    @Override public boolean mineBlock(ItemStack stack,Level level,BlockState state,BlockPos pos,LivingEntity entity){
        if(!level.isClientSide&&state.getDestroySpeed(level,pos)!=0)stack.hurtAndBreak(1,entity,e->e.broadcastBreakEvent(EquipmentSlot.MAINHAND));return true;
    }
    private boolean effective(BlockState state){
        return switch(kind){
            case PICKAXE -> state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE);
            case AXE -> state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE);
            case SHOVEL -> state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL);
            case HOE -> state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_HOE);
            default -> false;
        };
    }
    @Override public float getDestroySpeed(ItemStack stack,BlockState state){
        return kind.valid(stack)&&effective(state)?RunicEquipmentBehaviors.miningSpeed(kind,stack):1;
    }
    @Override public boolean isCorrectToolForDrops(ItemStack stack,BlockState state){
        if(!kind.tool()||!kind.valid(stack)||!effective(state))return false;
        int tier=RunicEquipmentStats.of(kind,stack).miningLevel();
        return (!state.is(net.minecraft.tags.BlockTags.NEEDS_DIAMOND_TOOL)||tier>=3)&&(!state.is(net.minecraft.tags.BlockTags.NEEDS_IRON_TOOL)||tier>=2)&&(!state.is(net.minecraft.tags.BlockTags.NEEDS_STONE_TOOL)||tier>=1);
    }
    @Override public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context){
        return kind.valid(context.getItemInHand())?RunicEquipmentBehaviors.useTool(kind,context):net.minecraft.world.InteractionResult.PASS;
    }
    @Override public boolean canPerformAction(ItemStack stack,net.minecraftforge.common.ToolAction action){
        if(!kind.valid(stack))return false;
        return switch(kind){
            case AXE->net.minecraftforge.common.ToolActions.DEFAULT_AXE_ACTIONS.contains(action);
            case SHOVEL->net.minecraftforge.common.ToolActions.DEFAULT_SHOVEL_ACTIONS.contains(action);
            case HOE->net.minecraftforge.common.ToolActions.DEFAULT_HOE_ACTIONS.contains(action);
            case PICKAXE->net.minecraftforge.common.ToolActions.DEFAULT_PICKAXE_ACTIONS.contains(action);
            default->false;
        };
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){RunicEquipmentItem.tooltip(kind,stack,lines);if(kind.valid(stack))lines.add(Component.literal(RunicEquipmentBehaviors.description(kind,stack)));}
}
