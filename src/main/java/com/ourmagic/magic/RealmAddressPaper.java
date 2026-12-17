package com.ourmagic.magic;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.server.level.ServerPlayer;
import com.ourmagic.magic.ritual.RealmCreation;

/** A reusable vanilla paper carrying a structured realm address, independent of its display name. */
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
    public static ItemStack create(ResourceLocation id){
        if(!allowed(id))throw new IllegalArgumentException("Not a realm address");
        ItemStack paper=new ItemStack(Items.PAPER);
        paper.getOrCreateTag().putString(KEY,id.toString());
        paper.setHoverName(Component.literal("Realm Address").withStyle(ChatFormatting.AQUA));
        return paper;
    }
    public static void give(ServerPlayer player,ResourceLocation id){
        ItemStack paper=create(id);
        if(!player.getInventory().add(paper))player.drop(paper,false);
        player.getInventory().setChanged();
    }
}
