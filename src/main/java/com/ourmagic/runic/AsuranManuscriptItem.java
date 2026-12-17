package com.ourmagic.runic;
import com.ourmagic.magic.GrimoireKnowledge;
import com.ourmagic.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.*;

public final class AsuranManuscriptItem extends Item {
    public AsuranManuscriptItem(Properties p){super(p);}
    public static ItemStack create(RandomSource random){
        var words=AsuranLanguage.Word.values();
        var stack=new ItemStack(ModItems.ASURAN_MANUSCRIPT.get());
        stack.getOrCreateTag().putString("AsuranWord",words[random.nextInt(words.length)].name());
        return stack;
    }
    public static AsuranLanguage.Word word(ItemStack stack){
        if(!stack.is(ModItems.ASURAN_MANUSCRIPT.get())||!stack.hasTag())return null;
        try{return AsuranLanguage.Word.valueOf(stack.getTag().getString("AsuranWord"));}catch(IllegalArgumentException e){return null;}
    }
    public static Component glyphs(String text){
        return Component.literal(text).withStyle(s->s.withFont(new ResourceLocation("ourmagic","asuran")));
    }
    public static String translate(ItemStack book,AsuranLanguage.Word word){
        if(word==null)return "Blank manuscript";
        if(GrimoireKnowledge.stage(book,word.key())>=3)return word.meaning;
        StringBuilder result=new StringBuilder();
        for(char c:word.name().toCharArray())result.append(GrimoireKnowledge.stage(book,AsuranLanguage.letterKey(c))>=3?c:'?');
        return result.toString();
    }
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){
        var word=word(stack);
        if(word==null){lines.add(Component.literal("Unwritten fragment"));return;}
        lines.add(glyphs(word.name()));
        lines.add(Component.literal("Study at a Scriptorium with a Grimoire"));
    }
}
