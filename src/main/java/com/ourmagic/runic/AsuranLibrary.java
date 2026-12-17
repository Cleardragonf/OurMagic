package com.ourmagic.runic;

import com.ourmagic.magic.GrimoireKnowledge;
import com.ourmagic.item.GrimoireItem;
import com.ourmagic.block.entity.ArcaneBookshelfEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.*;

/** Temporary reference view, not transferable knowledge. Only validated, accessible shelves count. */
public final class AsuranLibrary {
    private AsuranLibrary(){}
    public static ItemStack reference(Level level,RunicScriptoriumPattern.Validation validation,ItemStack personal){
        ItemStack view=personal.copy();
        if(!validation.complete())return view;
        for(var pos:validation.study().shelfPositions()){
            if(!level.hasChunkAt(pos)||!(level.getBlockEntity(pos) instanceof ArcaneBookshelfEntity shelf))continue;
            for(int i=0;i<6;i++){
                var book=shelf.book(i);
                if(book.getItem() instanceof AsuranDictionaryItem){
                    for(String key:AsuranDictionaryItem.entries(book))GrimoireKnowledge.learn(view,key,3);
                    continue;
                }
                if(!(book.getItem() instanceof GrimoireItem))continue;
                // Complete entries only. Partial research from distinct books cannot be pooled.
                for(String key:GrimoireKnowledge.entries(book))
                    if(GrimoireKnowledge.stage(book,key)==3)GrimoireKnowledge.learn(view,key,3);
                for(String spell:GrimoireItem.spellKeys(book))
                    if(com.ourmagic.magic.SpellRegistry.isValidRecipe(spell))GrimoireKnowledge.recordSpell(view,spell);
            }
        }
        return view;
    }
    public record Translation(String canonical,List<String> missing,boolean grammarValid){
        public boolean valid(){return missing.isEmpty()&&grammarValid;}
    }
    public static Translation translate(String input,ItemStack view){
        if(input==null||input.length()>128||input.isBlank())return new Translation("",List.of(),false);
        List<String> result=new ArrayList<>(),missing=new ArrayList<>();
        for(String token:input.strip().split(" +")){
            AsuranLanguage.Word found=null;
            for(var word:AsuranLanguage.Word.values())if(word.name().equalsIgnoreCase(token)||word.meaning.equalsIgnoreCase(token)){found=word;break;}
            if(found==null){missing.add(token);result.add("?");continue;}
            if(GrimoireKnowledge.stage(view,found.key())<3){missing.add(token);result.add("?");continue;}
            boolean letters=true;
            for(char c:found.name().toCharArray())if(GrimoireKnowledge.stage(view,AsuranLanguage.letterKey(c))<3){letters=false;break;}
            if(!letters){missing.add(token);result.add("?");continue;}
            result.add(found.name());
        }
        String canonical=String.join(" ",result);
        return new Translation(canonical,List.copyOf(missing),AsuranLanguage.parse(canonical).isPresent());
    }
}
