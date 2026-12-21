package com.ourmagic.cooking;

import com.ourmagic.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraftforge.registries.ForgeRegistries;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Experimental recipes are identified by the unordered exact ingredient IDs, never by a client-supplied name. */
public final class ExperimentalCuisine {
    private ExperimentalCuisine(){}
    public static final int EARLY=ExperimentalTiming.EARLY, IDEAL=ExperimentalTiming.IDEAL, BURNT=ExperimentalTiming.BURNT;
    public static final String INGREDIENTS="ExperimentalIngredients";
    private static TagKey<Item> tag(String path){return TagKey.create(Registries.ITEM,new ResourceLocation("ourmagic","experimental/"+path));}
    private static final TagKey<Item> PROTEIN=tag("protein"),VEGETABLE=tag("vegetable"),BASE=tag("base");
    public static boolean allows(ItemStack s){return s.is(PROTEIN)||s.is(VEGETABLE)||s.is(BASE);}
    public static boolean valid(List<ItemStack> inputs){
        int protein=0,veg=0,base=0;Set<ResourceLocation> unique=new HashSet<>();
        if(inputs.size()!=3)return false;
        for(ItemStack s:inputs){
            if(s.isEmpty()||!allows(s)||!unique.add(ForgeRegistries.ITEMS.getKey(s.getItem())))return false;
            if(s.is(PROTEIN))protein++;else if(s.is(VEGETABLE))veg++;else base++;
        }
        return protein<=1&&base<=1&&veg>=1&&(protein==1||veg>=2);
    }
    private static List<String> ids(List<ItemStack> inputs){return inputs.stream().map(s->ForgeRegistries.ITEMS.getKey(s.getItem()).toString()).sorted().toList();}
    public static ResourceLocation recipeId(List<ItemStack> inputs){
        try{return new ResourceLocation("ourmagic","experiment/"+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(String.join("\n",ids(inputs)).getBytes(StandardCharsets.UTF_8))));}
        catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    public static ItemStack meal(List<ItemStack> inputs){
        ItemStack result=new ItemStack(ModItems.EXPERIMENTAL_STEW.get());CompoundTag tag=result.getOrCreateTag();ListTag ingredients=new ListTag();
        for(String id:ids(inputs))ingredients.add(StringTag.valueOf(id));tag.put(INGREDIENTS,ingredients);
        tag.putBoolean("ExperimentalProtein",inputs.stream().anyMatch(s->s.is(PROTEIN)));
        tag.putBoolean("ExperimentalRich",inputs.stream().anyMatch(s->s.is(ModItems.STOCK_BASE.get())||s.is(ModItems.MARINATED_BEEF.get())));
        for(ItemStack s:inputs){MealSeasoning seasoning=MealSeasoning.fromIngredient(s);if(seasoning!=null){seasoning.write(result);break;}}
        return result;
    }
    public static net.minecraft.network.chat.Component ingredientNames(ListTag list){
        var names=net.minecraft.network.chat.Component.empty();
        for(int i=0;i<Math.min(3,list.size());i++){ResourceLocation id=ResourceLocation.tryParse(list.getString(i));if(id==null)continue;Item item=ForgeRegistries.ITEMS.getValue(id);if(item==null)continue;if(i>0)names.append(", ");names.append(new ItemStack(item).getHoverName());}
        return names;
    }
}
