package com.ourmagic.magic;

import com.ourmagic.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.Container;
import java.util.Set;
import java.util.TreeSet;

/** Knowledge is owned by a single ItemStack, never by a player capability. */
public final class GrimoireKnowledge {
    private static final String TAG = "OurMagicResearch";
    private GrimoireKnowledge() {}
    public static Set<String> entries(ItemStack book) {
        if (!book.hasTag()) return Set.of();
        return java.util.Collections.unmodifiableSet(new TreeSet<>(book.getTag().getCompound(TAG).getAllKeys()));
    }
    public static int stage(ItemStack book, String key) {
        return book.hasTag() ? Math.max(0, Math.min(3, book.getTag().getCompound(TAG).getInt(key))) : 0;
    }
    public static boolean learn(ItemStack book, String key, int stage) {
        if (!book.is(ModItems.GRIMOIRE.get()) || key.isBlank() || key.length()>256 || stage<=stage(book,key)) return false;
        CompoundTag root=book.getOrCreateTag(), research=root.getCompound(TAG);
        research.putInt(key,Math.min(3,stage)); root.put(TAG,research); return true;
    }
    public static int copy(ItemStack source, ItemStack destination) {
        if (source==destination || !destination.is(ModItems.GRIMOIRE.get())) return 0;
        int changed=0;
        if(source.is(ModItems.GRIMOIRE.get())) {
            for(String key:entries(source)) if(learn(destination,key,stage(source,key))) changed++;
        } else if(ArcaneKnowledgeBook.isKnowledgeBook(source)) {
            for(String spell:ArcaneKnowledgeBook.spellKeys(source))
                for(var requirement:SpellIngredients.requirementsFor(spell))
                    if(learn(destination,"spell:"+requirement.key(),1)) changed++;
        }
        return changed;
    }
    public static ItemStack firstBook(Container inventory) {
        for(int i=0;i<inventory.getContainerSize();i++)
            if(inventory.getItem(i).is(ModItems.GRIMOIRE.get())) return inventory.getItem(i);
        return ItemStack.EMPTY;
    }
    public static void recordSpell(ItemStack book,String spell) {
        for(var requirement:SpellIngredients.requirementsFor(spell)) learn(book,"spell:"+requirement.key(),3);
    }
}
