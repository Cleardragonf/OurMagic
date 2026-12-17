package com.ourmagic.runic;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import java.util.List;
public final class RunicBowItem extends BowItem {
    public RunicBowItem(Properties properties){super(properties);}
    @Override public int getMaxDamage(ItemStack stack){return RunicRangedStats.bow(stack).durability();}
    @Override public boolean isRepairable(ItemStack stack){return false;}
    @Override public boolean isValidRepairItem(ItemStack stack,ItemStack ingredient){return false;}
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack,net.minecraft.world.item.enchantment.Enchantment enchantment){return enchantment!=net.minecraft.world.item.enchantment.Enchantments.MENDING&&super.canApplyAtEnchantingTable(stack,enchantment);}
    @Override public void onUseTick(Level level,net.minecraft.world.entity.LivingEntity entity,ItemStack stack,int remaining){
        if(entity instanceof net.minecraft.server.level.ServerPlayer owner&&remaining%10==0)
            RunicSpellBindings.activate(owner,stack,RunicSpellBindings.Trigger.DRAW,com.ourmagic.magic.spell.shapes.SpellTarget.living(owner));
        super.onUseTick(level,entity,stack,remaining);
    }
    @Override public void releaseUsing(ItemStack bow,Level level,net.minecraft.world.entity.LivingEntity entity,int remaining){
        if(!(entity instanceof net.minecraft.world.entity.player.Player player)||!RunicAssembly.BOW.valid(bow))return;
        boolean creative=player.getAbilities().instabuild;
        boolean infinity=net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.INFINITY_ARROWS,bow)>0;
        ItemStack ammo=player.getProjectile(bow);
        int draw=net.minecraftforge.event.ForgeEventFactory.onArrowLoose(bow,level,player,getUseDuration(bow)-remaining,!ammo.isEmpty()||creative||infinity);
        if(draw<0)return;
        if(ammo.isEmpty()){if(!creative&&!infinity)return;ammo=new ItemStack(Items.ARROW);}
        if(ammo.getItem() instanceof RunicArrowItem&&!RunicAssembly.ARROW.valid(ammo))return;
        var stats=RunicRangedStats.bow(bow);
        float power=RunicRangedStats.power(draw,stats.drawTicks());
        if(power<.1f)return;
        boolean free=creative||(ammo.getItem() instanceof ArrowItem item&&item.isInfinite(ammo,bow,player));
        if(level instanceof net.minecraft.server.level.ServerLevel server){
            ArrowItem item=ammo.getItem() instanceof ArrowItem a?a:(ArrowItem)Items.ARROW;
            var arrow=customArrow(item.createArrow(level,ammo,player));
            arrow.shootFromRotation(player,player.getXRot(),player.getYRot(),0,power*3f*stats.speed(),stats.spread());
            if(power==1)arrow.setCritArrow(true);
            int strength=net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.POWER_ARROWS,bow);
            if(strength>0)arrow.setBaseDamage(arrow.getBaseDamage()+strength*.5+.5);
            int punch=net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.PUNCH_ARROWS,bow);
            if(punch>0)arrow.setKnockback(punch);
            if(net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.FLAMING_ARROWS,bow)>0)arrow.setSecondsOnFire(100);
            if(free)arrow.pickup=net.minecraft.world.entity.projectile.AbstractArrow.Pickup.CREATIVE_ONLY;
            if(!server.addFreshEntity(arrow))return;
            if(player instanceof net.minecraft.server.level.ServerPlayer owner)
                RunicSpellBindings.activate(owner,bow,RunicSpellBindings.Trigger.RELEASE,com.ourmagic.magic.spell.shapes.SpellTarget.living(owner));
            bow.hurtAndBreak(1,player,p->p.broadcastBreakEvent(p.getUsedItemHand()));
            if(!free){ammo.shrink(1);if(ammo.isEmpty())player.getInventory().removeItem(ammo);}
            server.playSound(null,player.getX(),player.getY(),player.getZ(),net.minecraft.sounds.SoundEvents.ARROW_SHOOT,net.minecraft.sounds.SoundSource.PLAYERS,1f,1f/(player.getRandom().nextFloat()*.4f+1.2f)+power*.5f);
            player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
        }
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){
        RunicEquipmentItem.tooltip(RunicAssembly.BOW,stack,lines);
        if(RunicAssembly.BOW.valid(stack)){var s=RunicRangedStats.bow(stack);lines.add(Component.literal(String.format(java.util.Locale.ROOT,"Draw: %.2fs | Velocity: %.0f%% | Spread: %.0f%%",s.drawTicks()/20f,s.speed()*100,s.spread()*100)));}
    }
    @Override public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand){
        if(!RunicAssembly.BOW.valid(player.getItemInHand(hand)))return net.minecraft.world.InteractionResultHolder.fail(player.getItemInHand(hand));
        return super.use(level,player,hand);
    }
}
