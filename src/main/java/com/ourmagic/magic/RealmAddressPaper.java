package com.ourmagic.magic;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.server.level.ServerPlayer;
import com.ourmagic.magic.ritual.RealmCreation;

/** A reusable vanilla paper carrying a structured realm address, independent of its display name. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=com.ourmagic.OurMagic.MOD_ID)
public final class RealmAddressPaper {
    private static final String KEY="OurMagicRealmAddress";
    private RealmAddressPaper(){}
    public static boolean isAddressPaper(ItemStack stack){
        return stack.is(Items.PAPER)&&stack.hasTag()&&stack.getTag().contains(KEY);
    }
    public static boolean allowed(ResourceLocation id){
        return id!=null&&(RealmCreation.isRealm(id)||id.toString().equals("minecraft:overworld")||id.toString().equals("ourmagic:arcane_realm"));
    }
    public static ResourceLocation address(ItemStack stack){
        if(!isAddressPaper(stack))return null;
        var id=ResourceLocation.tryParse(stack.getTag().getString(KEY));
        return allowed(id)?id:null;
    }
    /** Resolve the same structured or legacy named paper accepted by gateways. */
    public static ResourceLocation heldAddress(ItemStack stack){
        if(isAddressPaper(stack))return address(stack);
        if(stack.is(Items.PAPER)&&stack.hasCustomHoverName()){
            var id=ResourceLocation.tryParse(stack.getHoverName().getString());
            if(allowed(id))return id;
        }
        return null;
    }
    public static ItemStack create(ResourceLocation id){
        if(!allowed(id))throw new IllegalArgumentException("Not a realm address");
        ItemStack paper=new ItemStack(Items.PAPER);
        paper.getOrCreateTag().putString(KEY,id.toString());
        paper.setHoverName(Component.literal("Realm Address").withStyle(ChatFormatting.AQUA));
        return paper;
    }
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void tooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent event){
        if(!isAddressPaper(event.getItemStack()))return;
        var id=address(event.getItemStack());
        event.getToolTip().add(Component.literal(id==null?"Invalid realm address":id.toString()).withStyle(ChatFormatting.DARK_AQUA));
        event.getToolTip().add(Component.literal("Hold in offhand when activating a Realm Gateway").withStyle(ChatFormatting.GRAY));
    }
    public static void give(ServerPlayer player,ResourceLocation id){
        ItemStack paper=create(id);
        if(!player.getInventory().add(paper))player.drop(paper,false);
        player.getInventory().setChanged();
    }
}
