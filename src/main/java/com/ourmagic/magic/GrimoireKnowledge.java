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
                    if(learn(destination,"spell:"+spell+":"+requirement.key(),1)) changed++;
        }
        return changed;
    }
    /** Choose one destination explicitly; never merge or synchronize carried books. */
    public static ItemStack researchBook(net.minecraft.world.entity.player.Player player) {
        ItemStack off=player.getOffhandItem(), main=player.getMainHandItem();
        if(off.is(ModItems.GRIMOIRE.get())) return off;
        if(main.is(ModItems.GRIMOIRE.get())) return main;
        return ItemStack.EMPTY;
    }
    public static boolean discovered(ItemStack book,String spell,SpellIngredients.Requirement requirement) {
        return stage(book,"spell:"+spell+":"+requirement.key())>=3;
    }
    public static String hint(String key,int stage) {
        if(key.contains("potion")) return stage>=2?"Try brewing a potion with a related effect.":"Something made through alchemy.";
        if(key.contains("talisman")) return "A magical focus associated with this effect or shape.";
        if(key.contains("blaze")||key.contains("magma")||key.contains("fire")) return stage>=2?"Look for materials in the Nether.":"A material associated with heat.";
        if(key.contains("ender")||key.contains("chorus")) return "A material associated with mysterious travel.";
        if(key.contains("amethyst")||key.contains("echo")||key.contains("prismarine")) return "A crystalline material from the world.";
        if(key.contains("bone")||key.contains("feather")||key.contains("leather")||key.contains("spider")) return "A material obtained from a creature.";
        if(key.contains("iron")||key.contains("gold")||key.contains("copper")||key.contains("redstone")) return "A mineral or crafted material from underground.";
        return stage>=2?"Look for a material that shares a property with this magic.":"Study the effect and try related materials.";
    }
    public static java.util.List<String> studiedSpells(ItemStack book) {
        Set<String> keys=new TreeSet<>();
        for(String entry:entries(book)) if(entry.startsWith("spell:")){
            int end=entry.lastIndexOf(':');
            if(end>6) keys.add(entry.substring(6,end));
        }
        return java.util.List.copyOf(keys);
    }
    public static java.util.List<String> talismans() {
        return java.util.List.of("anchor","seeker","waypoint","mason","stormcall","conflux","sanctuary","beacon","magnet","tide","pulse","lightning");
    }
    public static int talismanSlotStage(ItemStack book,String name,int slot) {
        return stage(book,"talisman:"+name)>=3?3:stage(book,"talisman:"+name+":slot:"+slot);
    }
    public static final int JOURNAL_PAGES=16, JOURNAL_LIMIT=240;
    public static String journal(ItemStack book,int page){
        if(page<0||page>=JOURNAL_PAGES||!book.hasTag())return "";
        return book.getTag().getCompound("OurMagicJournal").getString(Integer.toString(page));
    }
    public static boolean writeJournal(ItemStack book,int page,String value){
        if(!book.is(ModItems.GRIMOIRE.get())||page<0||page>=JOURNAL_PAGES||value.length()>JOURNAL_LIMIT)return false;
        var root=book.getOrCreateTag();
        var notes=root.getCompound("OurMagicJournal");
        if(value.isBlank())notes.remove(Integer.toString(page));else notes.putString(Integer.toString(page),value);
        root.put("OurMagicJournal",notes);
        return true;
    }
    private static final String TARGET = "OurMagicResearchTarget";
    public static String target(ItemStack book) {
        return book.hasTag()?book.getTag().getString(TARGET):"";
    }
    public static boolean select(ItemStack book,boolean talisman,String key) {
        if(!book.is(ModItems.GRIMOIRE.get())||key.length()>256)return false;
        if(talisman?!talismans().contains(key):!SpellRegistry.isValidRecipe(key))return false;
        book.getOrCreateTag().putString(TARGET,(talisman?"talisman:":"spell:")+key);
        return true;
    }
    public static int experiment(ItemStack book,ItemStack sample,net.minecraft.world.level.Level level) {
        if(!book.is(ModItems.GRIMOIRE.get())||sample.isEmpty()||level.isClientSide)return 0;
        String target=target(book);
        if(target.isEmpty())return 0;
        for(String spell:target.startsWith("spell:")?java.util.List.of(target.substring(6)):java.util.List.<String>of()) {
            if(!SpellRegistry.isValidRecipe(spell))continue;
            for(var req:SpellIngredients.requirementsFor(spell)){
                String entry="spell:"+spell+":"+req.key();
                int old=stage(book,entry);
                if(old<3&&req.matches(sample)&&learn(book,entry,old+1))return 1;
            }
        }
        for(String name:target.startsWith("talisman:")?java.util.List.of(target.substring(9)):java.util.List.<String>of()){
            if(!talismans().contains(name))continue;
            if(stage(book,"talisman:"+name)>=3)continue;
            var recipe=level.getRecipeManager().byKey(new net.minecraft.resources.ResourceLocation("ourmagic",name+"_talisman")).orElse(null);
            if(recipe==null)continue;
            var ingredients=com.ourmagic.recipe.HiddenTalismanRecipe.researchIngredients(recipe);
            for(int i=0;i<ingredients.size();i++){
                var ingredient=ingredients.get(i);
                if(ingredient.isEmpty()||!ingredient.test(sample))continue;
                int old=talismanSlotStage(book,name,i);
                if(old>=3)continue;
                if(learn(book,"talisman:"+name+":slot:"+i,old+1)){
                    boolean complete=true;
                    for(int j=0;j<ingredients.size();j++)
                        if(!ingredients.get(j).isEmpty()&&talismanSlotStage(book,name,j)<3)complete=false;
                    if(complete)recordTalisman(book,name);
                    return 1;
                }
            }
        }
        return 0;
    }
    public static boolean recordTalisman(ItemStack book,String name) {
        return talismans().contains(name) && learn(book,"talisman:"+name,3);
    }
    public static ItemStack firstBook(Container inventory) {
        for(int i=0;i<inventory.getContainerSize();i++)
            if(inventory.getItem(i).is(ModItems.GRIMOIRE.get())) return inventory.getItem(i);
        return ItemStack.EMPTY;
    }
    public static void recordSpell(ItemStack book,String spell) {
        for(var requirement:SpellIngredients.requirementsFor(spell)) learn(book,"spell:"+spell+":"+requirement.key(),3);
    }
}
