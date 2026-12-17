package com.ourmagic.runic;

import com.ourmagic.magic.GrimoireKnowledge;
import com.ourmagic.item.GrimoireItem;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.*;

/** A reference-only copy of completed linguistic knowledge; never grants spells or personal mana. */
public final class AsuranDictionaryItem extends Item{
    private static final String ENTRIES="AsuranTranslations";
    public AsuranDictionaryItem(Properties properties){super(properties);}
    public static boolean copyFrom(ItemStack dictionary,ItemStack grimoire){
        if(!(dictionary.getItem() instanceof AsuranDictionaryItem)||!(grimoire.getItem() instanceof GrimoireItem))return false;
        Set<String> keys=new TreeSet<>(entries(dictionary));int before=keys.size();
        for(String key:GrimoireKnowledge.entries(grimoire))if(key.startsWith("asuran:")&&GrimoireKnowledge.stage(grimoire,key)==3&&key.length()<=128)keys.add(key);
        if(keys.size()==before||keys.size()>512)return false;
        ListTag list=new ListTag();for(String key:keys)list.add(StringTag.valueOf(key));
        dictionary.getOrCreateTag().put(ENTRIES,list);return true;
    }
    public static Set<String> entries(ItemStack stack){
        if(!(stack.getItem() instanceof AsuranDictionaryItem)||!stack.hasTag())return Set.of();
        var list=stack.getTag().getList(ENTRIES,Tag.TAG_STRING);Set<String> keys=new TreeSet<>();
        for(int i=0;i<Math.min(512,list.size());i++){String key=list.getString(i);if(key.startsWith("asuran:")&&key.length()<=128)keys.add(key);}
        return Collections.unmodifiableSet(keys);
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){
        var entries=entries(stack);lines.add(Component.literal(entries.size()+" completed linguistic entries"));
        for(var word:AsuranLanguage.Word.values())if(entries.contains(word.key()))lines.add(Component.literal(word.meaning+" = ").append(AsuranManuscriptItem.glyphs(word.name())));
        lines.add(Component.literal("Copy completed research at a Rune Engraver; shelve to share translations"));
    }
}
