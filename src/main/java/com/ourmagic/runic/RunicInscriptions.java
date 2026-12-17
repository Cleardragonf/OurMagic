package com.ourmagic.runic;

import com.ourmagic.magic.GrimoireKnowledge;
import com.ourmagic.magic.energy.MagicEnergyType;
import com.ourmagic.registry.ModItems;
import net.minecraft.nbt.*;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Separate root data: never mutates the fused Components compound. */
public final class RunicInscriptions {
    private static final String TAG="OurMagicRunes", RUNES="Inscriptions", AWAKENED="Awakened", CHARGE="Charge", WORDS="Asuran";
    private RunicInscriptions(){}
    public static RunicAssembly kind(ItemStack stack){
        for(var k:RunicAssembly.values())if(stack.is(ModItems.RUNIC_EQUIPMENT.get(k).get())&&k.valid(stack))return k;
        return null;
    }
    private static CompoundTag data(ItemStack stack){return stack.hasTag()?stack.getTag().getCompound(TAG):new CompoundTag();}
    public static List<RunicRune> runes(ItemStack stack){
        var list=data(stack).getList(RUNES,Tag.TAG_STRING);
        var result=new LinkedHashSet<RunicRune>();
        for(int i=0;i<list.size();i++){var rune=RunicRune.byId(list.getString(i));if(rune!=null)result.add(rune);}
        return List.copyOf(result);
    }
    public static List<AsuranLanguage.Expression> expressions(ItemStack stack){
        var tags=data(stack).getList(WORDS,Tag.TAG_STRING);
        var result=new LinkedHashMap<String,AsuranLanguage.Expression>();
        for(int i=0;i<tags.size();i++)AsuranLanguage.parse(tags.getString(i)).ifPresent(e->result.put(e.text(),e));
        return List.copyOf(result.values());
    }
    public static List<AsuranSpellRecipe> recipes(ItemStack stack){
        var tags=data(stack).getList("SpellRecipes",Tag.TAG_STRING);
        var result=new LinkedHashMap<String,AsuranSpellRecipe>();
        for(int i=0;i<tags.size();i++)AsuranSpellRecipe.parse(tags.getString(i)).ifPresent(r->result.put(r.key(),r));
        return List.copyOf(result.values());
    }
    public static String engraveRecipe(ItemStack equipment,ItemStack book,AsuranSpellRecipe recipe,int tier){
        if(!recipe.supports(equipment)||tier<recipe.tier()||!recipe.known(book))return "Missing spell knowledge, literacy, conductivity or study tier";
        if(hasInscriptions(equipment)&&!valid(equipment))return "Invalid existing inscriptions";
        if(recipes(equipment).contains(recipe))return "Recipe already inscribed";
        if(used(equipment)+recipe.capacity()>RunicEquipmentStats.of(kind(equipment),equipment).capacity())return "Insufficient rune capacity";
        var d=data(equipment);var list=d.getList("SpellRecipes",Tag.TAG_STRING);list.add(StringTag.valueOf(recipe.key()));d.put("SpellRecipes",list);
        d.putBoolean(AWAKENED,false);equipment.getOrCreateTag().put(TAG,d);return "Inscribed dormant "+recipe.text();
    }
    public static int used(ItemStack stack){return runes(stack).stream().mapToInt(r->r.capacity).sum()+expressions(stack).stream().mapToInt(AsuranLanguage.Expression::capacity).sum()+recipes(stack).stream().mapToInt(AsuranSpellRecipe::capacity).sum();}
    public static boolean hasInscriptions(ItemStack stack){return data(stack).contains(RUNES)||data(stack).contains(WORDS)||data(stack).contains("SpellRecipes");}
    public static String engraveExpression(ItemStack equipment,ItemStack book,String text,int tier){
        var expression=AsuranLanguage.parse(text).orElse(null);var k=kind(equipment);
        if(expression==null||!expression.accepts(k))return "Invalid or incompatible Asuran expression";
        if(tier<expression.tier()||!expression.known(book))return "Missing Asuran knowledge or study tier";
        if(expression.action()!=null){
            var binding=RunicSpellBindings.resolve(expression,k);
            if(binding==null)return "No compatible equipment spell for this phrase";
            if(!RunicSpellBindings.supports(equipment,expression))return "Equipment conductivity too low for bound spell";
            if(!RunicSpellBindings.knows(book,binding))return "Research the original spell: "+binding.recipe();
        }
        if(hasInscriptions(equipment)&&!valid(equipment))return "Invalid existing inscriptions";
        if(expressions(equipment).stream().anyMatch(e->e.text().equals(expression.text())))return "Expression already inscribed";
        if(used(equipment)+expression.capacity()>RunicEquipmentStats.of(k,equipment).capacity())return "Insufficient rune capacity";
        var d=data(equipment);var list=d.getList(WORDS,Tag.TAG_STRING);list.add(StringTag.valueOf(expression.text()));d.put(WORDS,list);
        d.putBoolean(AWAKENED,false);equipment.getOrCreateTag().put(TAG,d);
        return "Inscribed dormant "+expression.text();
    }
    public static boolean awakened(ItemStack stack){return valid(stack)&&data(stack).getBoolean(AWAKENED);}
    public static boolean valid(ItemStack stack){
        var k=kind(stack);if(k==null)return false;
        var list=data(stack).getList(RUNES,Tag.TAG_STRING);var runes=runes(stack);
        var words=expressions(stack);var raw=data(stack).getList(WORDS,Tag.TAG_STRING);
        var spells=recipes(stack);
        return spells.size()==data(stack).getList("SpellRecipes",Tag.TAG_STRING).size()&&spells.stream().allMatch(r->r.supports(stack))&&(!runes.isEmpty()||!words.isEmpty()||!spells.isEmpty())&&runes.size()==list.size()&&words.size()==raw.size()
            &&words.stream().allMatch(e->e.accepts(k))&&runes.stream().allMatch(r->r.accepts(k))
            &&used(stack)<=RunicEquipmentStats.of(k,stack).capacity();
    }
    public static String knowledgeKey(RunicRune rune){return "rune:"+rune.id;}
    public static String engrave(ItemStack equipment,ItemStack grimoire,RunicRune rune,int libraryTier){
        var k=kind(equipment);
        if(k==null||!rune.accepts(k))return "Rune incompatible with equipment";
        if(GrimoireKnowledge.stage(grimoire,knowledgeKey(rune))<3)return "Rune not discovered in this Grimoire";
        if(libraryTier<rune.tier)return "Requires library tier "+rune.tier;
        if(runes(equipment).contains(rune))return "Rune already inscribed";
        if(hasInscriptions(equipment)&&!valid(equipment))return "Invalid existing inscriptions";
        if(used(equipment)+rune.capacity>RunicEquipmentStats.of(k,equipment).capacity())return "Insufficient rune capacity";
        var d=data(equipment);var list=d.getList(RUNES,Tag.TAG_STRING);
        list.add(StringTag.valueOf(rune.id));d.put(RUNES,list);
        // New inscriptions require a fresh awakening. Existing charge is retained, bounded by the new capacity.
        d.putBoolean(AWAKENED,false);equipment.getOrCreateTag().put(TAG,d);
        return "Inscribed dormant "+rune.id;
    }
    public static int maxCharge(ItemStack stack,MagicEnergyType type){
        if(!valid(stack))return 0;
        return runes(stack).stream().filter(r->r.element==type).mapToInt(r->r.capacity*20).sum()+expressions(stack).stream().filter(e->e.energyType()==type).mapToInt(e->e.capacity()*20).sum()+recipes(stack).stream().mapToInt(r->RunicEnergyProfile.reservoir(stack,r,type)).sum();
    }
    public static int charge(ItemStack stack,MagicEnergyType type){
        return Math.max(0,Math.min(maxCharge(stack,type),data(stack).getCompound(CHARGE).getInt(type.serializedName())));
    }
    public static Map<MagicEnergyType,Integer> requirements(ItemStack stack){
        var result=new EnumMap<MagicEnergyType,Integer>(MagicEnergyType.class);
        if(!valid(stack))return result;
        var k=kind(stack);var stats=RunicEquipmentStats.of(k,stack);
        double conductivity=Math.max(1,stats.conductivity());
        boolean awakened=awakened(stack);
        for(var rune:runes(stack)){
            if(!awakened){
                boolean affinity=k.pieces(stack).stream().anyMatch(p->(p.part()==RunicPart.RUNIC_CHANNEL||p.part()==RunicPart.RUNIC_FOCUS)
                    &&RunicMaterialStats.of(p.metal()).affinity().equals(rune.element.serializedName()));
                int cost=(int)Math.ceil(rune.energy*(1.25-conductivity*0.045)*(affinity?0.85:1));
                result.merge(rune.element,Math.max(1,cost),Integer::sum);
            }
        }
        if(!awakened)for(var expression:expressions(stack)){
            boolean affinity=k.pieces(stack).stream().anyMatch(p->(p.part()==RunicPart.RUNIC_CHANNEL||p.part()==RunicPart.RUNIC_FOCUS)
                &&RunicMaterialStats.of(p.metal()).affinity().equals(expression.energyType().serializedName()));
            int cost=(int)Math.ceil(expression.energy()*(1.25-conductivity*0.045)*(affinity?0.85:1));
            result.merge(expression.energyType(),Math.max(1,cost),Integer::sum);
        }
        if(!awakened)for(var recipe:recipes(stack))RunicEnergyProfile.awakening(stack,recipe).forEach((type,amount)->result.merge(type,amount,Integer::sum));
        for(var type:MagicEnergyType.values()){
            int missing=maxCharge(stack,type)-charge(stack,type);
            if(missing>0)result.merge(type,missing,Integer::sum);
        }
        if(k==RunicAssembly.ARROW&&stack.getCount()>1)
            result.replaceAll((type,cost)->Math.multiplyExact(cost,stack.getCount()));
        return result;
    }
    /** Remove only expired timers; active cooldowns and per-arrow charge remain part of stack identity. */
    public static void pruneCooldowns(ItemStack stack,long now){
        if(!stack.hasTag())return;
        var d=data(stack);var times=d.getCompound("SpellCooldowns");
        for(String key:new java.util.ArrayList<>(times.getAllKeys()))if(times.getLong(key)<=now)times.remove(key);
        if(times.isEmpty()&&d.contains("SpellCooldowns"))d.remove("SpellCooldowns");
        else if(!times.isEmpty())d.put("SpellCooldowns",times);
        if(stack.getTag().contains(TAG))stack.getTag().put(TAG,d);
        stack.getTag().remove("OurMagicArtifactPulse");
    }
    static void finishEmpowerment(ItemStack stack){
        if(!valid(stack))return;
        var d=data(stack);var charge=new CompoundTag();
        for(var type:MagicEnergyType.values()){int max=maxCharge(stack,type);if(max>0)charge.putInt(type.serializedName(),max);}
        d.put(CHARGE,charge);d.putBoolean(AWAKENED,true);stack.getOrCreateTag().put(TAG,d);
    }
    public static boolean reserveRecipe(ItemStack stack,AsuranSpellRecipe recipe,long now){
        if(!awakened(stack)||!recipes(stack).contains(recipe))return false;
        var costs=RunicEnergyProfile.costs(stack,recipe);
        if(costs.entrySet().stream().anyMatch(e->charge(stack,e.getKey())<e.getValue()))return false;
        var d=data(stack);var times=d.getCompound("SpellCooldowns");
        if(times.getLong(recipe.key())>now)return false;
        var c=d.getCompound(CHARGE);costs.forEach((type,cost)->c.putInt(type.serializedName(),charge(stack,type)-cost));
        times.putLong(recipe.key(),now+Math.max(20,com.ourmagic.magic.SpellRegistry.get(recipe.recipe()).cooldownTicks()));
        d.put("SpellCooldowns",times);d.put(CHARGE,c);stack.getOrCreateTag().put(TAG,d);return true;
    }
    public static void refundRecipe(ItemStack stack,AsuranSpellRecipe recipe){
        var d=data(stack);var c=d.getCompound(CHARGE);var times=d.getCompound("SpellCooldowns");
        RunicEnergyProfile.costs(stack,recipe).forEach((type,cost)->c.putInt(type.serializedName(),Math.min(maxCharge(stack,type),charge(stack,type)+cost)));
        times.remove(recipe.key());d.put("SpellCooldowns",times);d.put(CHARGE,c);stack.getOrCreateTag().put(TAG,d);
    }
    public static boolean beginSpell(ItemStack stack,AsuranLanguage.Expression expression,int cost,long now,int cooldown){
        if(cost<=0||!awakened(stack)||!expressions(stack).contains(expression)||charge(stack,expression.energyType())<cost)return false;
        var d=data(stack);var times=d.getCompound("SpellCooldowns");
        if(times.getLong(expression.text())>now)return false;
        var c=d.getCompound(CHARGE);c.putInt(expression.energyType().serializedName(),charge(stack,expression.energyType())-cost);
        times.putLong(expression.text(),now+Math.max(1,cooldown));d.put("SpellCooldowns",times);d.put(CHARGE,c);stack.getOrCreateTag().put(TAG,d);return true;
    }
    public static void refundSpell(ItemStack stack,AsuranLanguage.Expression expression,int cost){
        var d=data(stack);var c=d.getCompound(CHARGE);var times=d.getCompound("SpellCooldowns");
        c.putInt(expression.energyType().serializedName(),Math.min(maxCharge(stack,expression.energyType()),charge(stack,expression.energyType())+cost));
        times.remove(expression.text());d.put("SpellCooldowns",times);d.put(CHARGE,c);stack.getOrCreateTag().put(TAG,d);
    }
    /** Server-side ability consumers must call only after verifying the gameplay action. */
    public static boolean consume(ItemStack stack,RunicRune rune,int amount){
        if(amount<=0||!awakened(stack)||!runes(stack).contains(rune)||charge(stack,rune.element)<amount)return false;
        var d=data(stack);var c=d.getCompound(CHARGE);c.putInt(rune.element.serializedName(),charge(stack,rune.element)-amount);
        d.put(CHARGE,c);stack.getOrCreateTag().put(TAG,d);return true;
    }
}
