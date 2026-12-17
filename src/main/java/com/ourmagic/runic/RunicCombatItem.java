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
        return ImmutableMultimap.<Attribute,AttributeModifier>builder()
            .put(Attributes.ATTACK_DAMAGE,new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,"Runic damage",s.attack()-1,AttributeModifier.Operation.ADDITION))
            .put(Attributes.ATTACK_SPEED,new AttributeModifier(BASE_ATTACK_SPEED_UUID,"Runic speed",s.speed()-4,AttributeModifier.Operation.ADDITION)).build();
    }
    @Override public boolean hurtEnemy(ItemStack stack,LivingEntity target,LivingEntity attacker){stack.hurtAndBreak(1,attacker,e->e.broadcastBreakEvent(EquipmentSlot.MAINHAND));return true;}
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
        return kind.valid(stack)&&effective(state)?2+RunicEquipmentStats.of(kind,stack).miningLevel()*2:1;
    }
    @Override public boolean isCorrectToolForDrops(ItemStack stack,BlockState state){
        if(!kind.tool()||!kind.valid(stack)||!effective(state))return false;
        int tier=RunicEquipmentStats.of(kind,stack).miningLevel();
        return (!state.is(net.minecraft.tags.BlockTags.NEEDS_DIAMOND_TOOL)||tier>=3)&&(!state.is(net.minecraft.tags.BlockTags.NEEDS_IRON_TOOL)||tier>=2)&&(!state.is(net.minecraft.tags.BlockTags.NEEDS_STONE_TOOL)||tier>=1);
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){RunicEquipmentItem.tooltip(kind,stack,lines);}
}
