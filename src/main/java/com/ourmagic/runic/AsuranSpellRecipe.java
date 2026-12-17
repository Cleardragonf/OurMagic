package com.ourmagic.runic;

import com.ourmagic.magic.*;
import com.ourmagic.magic.energy.MagicEnergyType;
import com.ourmagic.item.GrimoireItem;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Lossless recipe inscription. Registry remains authoritative for composition and shape. */
public record AsuranSpellRecipe(String recipe, RunicSpellBindings.Trigger trigger, MagicEnergyType element,AsuranCondition condition) {
    public AsuranSpellRecipe(String recipe,RunicSpellBindings.Trigger trigger,MagicEnergyType element){this(recipe,trigger,element,AsuranCondition.ALWAYS);}
    // Explicitly audited payloads only: no world editing, summoning, wards or player-mana shields.
    private static final Set<String> PAYLOADS=Set.of("push","fire","lightning","missile","bind","lifedrain","heal","fortify","fireguard","bubble","fallguard","agility","regenerate","blind","stun","gravity","echo","cleanse","reflect","anchor","levitate","curse","hex","silence","reveal","blastguard","gather","frost");
    private static final Set<String> SHAPES=Set.of("target","self","target_aoe","aoe","ally_aoe","ally_target_aoe","items_self_aoe","block");
    private static final Map<String,String> WORDS=Map.ofEntries(
        Map.entry("push","VORAK"),Map.entry("fire","PHEYEER"),Map.entry("lightning","SYRAETH"),Map.entry("missile","AETHYR"),Map.entry("bind","KETHAR"),Map.entry("lifedrain","NOXAR DRAEV"),Map.entry("heal","MENDRA"),Map.entry("fortify","KAEL"),Map.entry("fireguard","PHEYEER KAEL"),Map.entry("bubble","VAEL KAEL"),Map.entry("fallguard","SYRAETH KAEL"),Map.entry("agility","RAEVAN"),Map.entry("regenerate","VYRA VELOR"),Map.entry("blind","NETHAR"),Map.entry("stun","KORATH"),Map.entry("gravity","THARUN DRETH"),Map.entry("echo","ETHREN"),Map.entry("cleanse","SAEL"),Map.entry("reflect","ETHRA"),Map.entry("anchor","THARUN KETHAR"),Map.entry("levitate","AELOR"),Map.entry("curse","NOXAR"),Map.entry("hex","NOXAR MAGNAR"),Map.entry("silence","SILRA"),Map.entry("reveal","LUMAR"),Map.entry("blastguard","THARUN KAEL"),Map.entry("gather","AETHYR DRAEV"),Map.entry("frost","KRYTH"),Map.entry("block","KARN"),
        Map.entry("target","TAER"),Map.entry("self","SELUN"),Map.entry("target_aoe","TAER ORAETH"),Map.entry("aoe","SELUN ORAETH"),Map.entry("ally_aoe","SELUN ALYRA ORAETH"),Map.entry("ally_target_aoe","TAER ALYRA ORAETH"),Map.entry("items_self_aoe","SELUN ITHRA ORAETH"));
    public static Optional<AsuranSpellRecipe> parse(String raw){
        if(raw==null||raw.length()>256)return Optional.empty();
        String[] fields=raw.strip().toLowerCase(Locale.ROOT).split(" +",4);
        if(fields.length<3||!fields[0].matches("[a-z_]+(\\+[a-z_]+){0,2}@[a-z_]+"))return Optional.empty();
        try{
            var trigger=RunicSpellBindings.Trigger.valueOf(fields[1].toUpperCase(Locale.ROOT));
            var element=MagicEnergyType.valueOf(fields[2].toUpperCase(Locale.ROOT));
            var condition=AsuranCondition.parse(fields.length==4?fields[3]:"");if(condition==null)return Optional.empty();
            var payloads=SpellRegistry.payloadParts(fields[0]);var shape=SpellRegistry.shapeKey(fields[0]);
            if(payloads.isEmpty()||!PAYLOADS.containsAll(payloads)||!SHAPES.contains(shape)||!SpellRegistry.isValidRecipe(fields[0]))return Optional.empty();
            if(shape.equals("items_self_aoe")&&trigger!=RunicSpellBindings.Trigger.MINE)return Optional.empty();
            if((shape.equals("target")||shape.equals("target_aoe")||shape.equals("ally_target_aoe"))&&trigger!=RunicSpellBindings.Trigger.HIT&&trigger!=RunicSpellBindings.Trigger.BLOCK&&trigger!=RunicSpellBindings.Trigger.HURT&&trigger!=RunicSpellBindings.Trigger.ENTITY_HIT&&trigger!=RunicSpellBindings.Trigger.IMPACT&&!(trigger==RunicSpellBindings.Trigger.FLIGHT&&shape.equals("target_aoe"))&&!(trigger==RunicSpellBindings.Trigger.BLOCK_HIT&&shape.equals("target_aoe")))return Optional.empty();
            if(!rangedShape(trigger,shape,payloads))return Optional.empty();
            if(trigger==RunicSpellBindings.Trigger.CONDITION&&(condition.kind()==AsuranCondition.Kind.ALWAYS||!shape.equals("self")))return Optional.empty();
            if(trigger==RunicSpellBindings.Trigger.CONDITION&&!Set.of("heal","regenerate","fireguard","bubble","fortify","cleanse","agility","fallguard","blastguard").containsAll(payloads))return Optional.empty();
            if(shape.equals("block")){
                if(!payloads.equals(List.of("frost")))return Optional.empty();
                if(trigger!=RunicSpellBindings.Trigger.MOVE&&trigger!=RunicSpellBindings.Trigger.FALL&&trigger!=RunicSpellBindings.Trigger.MINE&&trigger!=RunicSpellBindings.Trigger.CONTACT&&trigger!=RunicSpellBindings.Trigger.IMPACT&&trigger!=RunicSpellBindings.Trigger.BLOCK_HIT)return Optional.empty();
            }else if(trigger==RunicSpellBindings.Trigger.MOVE||trigger==RunicSpellBindings.Trigger.CONTACT)return Optional.empty();
            return Optional.of(new AsuranSpellRecipe(fields[0],trigger,element,condition));
        }catch(IllegalArgumentException e){return Optional.empty();}
    }
    // Ranged spells are intentionally limited to audited origins. No implicit look-ray targeting.
    private static boolean rangedShape(RunicSpellBindings.Trigger trigger,String shape,List<String> payloads){
        return switch(trigger){
            case DRAW,RELEASE -> shape.equals("self")&&Set.of("heal","regenerate","fireguard","bubble","fortify","cleanse","agility","fallguard","blastguard").containsAll(payloads);
            case FLIGHT -> shape.equals("target_aoe")&&Set.of("fire","frost","bind","blind","stun","push").containsAll(payloads);
            case ENTITY_HIT -> shape.equals("target")||shape.equals("target_aoe")||shape.equals("ally_target_aoe");
            case BLOCK_HIT -> shape.equals("block")||shape.equals("target_aoe");
            case IMPACT -> shape.equals("target")||shape.equals("target_aoe")||shape.equals("ally_target_aoe")||shape.equals("block");
            default -> true;
        };
    }
    public String key(){return recipe+" "+trigger.name().toLowerCase(Locale.ROOT)+" "+element.name().toLowerCase(Locale.ROOT)+condition.suffix();}
    public String text(){
        String prefix=switch(element){case FIRE->"PHEYEER";case WATER->"VAEL";case EARTH->"THARUN";case STORM->"SYRAETH";case LIFE->"VYRA";case DARK->"NOXAR";default->"AETHYR";};
        String when=switch(trigger){case HIT->"VARTH";case BLOCK->"KAEL";case HURT->"RHAEN";case FALL->"FALRA";case MINE->"THARAK";case MOVE->"RAEVAN";case CONTACT->"TOVRA";case CONDITION->"DRAKEL";case DRAW->"TALREN";case RELEASE->"VELTHAR";case FLIGHT->"AELRA";case IMPACT->"KORVA";case ENTITY_HIT->"TAER KORVA";case BLOCK_HIT->"KARN KORVA";};
        String energy=String.join(" EN ",RunicEnergyProfile.elements(this).stream().map(AsuranSpellRecipe::elementWord).toList());
        return energy+" "+String.join(" EN ",SpellRegistry.payloadParts(recipe).stream().map(WORDS::get).toList())+" "+WORDS.get(SpellRegistry.shapeKey(recipe))+" "+when+condition.glyphs();
    }
    private static String elementWord(MagicEnergyType type){return switch(type){case FIRE->"PHEYEER";case WATER->"VAEL";case EARTH->"THARUN";case STORM->"SYRAETH";case LIFE->"VYRA";case DARK->"NOXAR";default->"AETHYR";};}
    public int tier(){return SpellRegistry.payloadParts(recipe).size()>1||condition.kind()!=AsuranCondition.Kind.ALWAYS?3:2;}
    public int capacity(){return (condition.complexity()*8)+16+SpellRegistry.payloadParts(recipe).size()*12+ (SpellRegistry.shapeKey(recipe).contains("aoe")?12:0)+(int)Math.ceil(SpellRegistry.get(recipe).maxManaCost()/4.0);}
    public int cost(){return Math.max(1,SpellRegistry.get(recipe).manaCost())*10;}
    public int reservoir(){return Math.max(capacity()*20,cost()*3);}
    public int awakening(){return capacity()*55;}
    public boolean accepts(RunicAssembly k){
        if(k==null)return false;
        return switch(trigger){
            case DRAW,RELEASE->k==RunicAssembly.BOW;
            case FLIGHT,IMPACT,ENTITY_HIT,BLOCK_HIT->k==RunicAssembly.ARROW;
            case HIT->k.weapon();
            case BLOCK->k==RunicAssembly.SHIELD;
            case HURT->k==RunicAssembly.HELMET||k==RunicAssembly.CHESTPLATE||k==RunicAssembly.LEGGINGS||k==RunicAssembly.BOOTS;
            case FALL->k==RunicAssembly.BOOTS;
            case MINE->k.tool();
            case MOVE->k==RunicAssembly.BOOTS;
            case CONTACT->k.weapon()||k.tool();
            case CONDITION->k==RunicAssembly.HELMET||k==RunicAssembly.CHESTPLATE||k==RunicAssembly.LEGGINGS||k==RunicAssembly.BOOTS;
            default->false;
        };
    }
    public boolean supports(ItemStack stack){
        var kind=RunicInscriptions.kind(stack);if(!accepts(kind)||!rangedShape(trigger,SpellRegistry.shapeKey(recipe),SpellRegistry.payloadParts(recipe)))return false;
        var stats=RunicEquipmentStats.of(kind,stack);
        return stats.capacity()>=capacity()&&stats.conductivity()>=Math.min(10,4+SpellRegistry.payloadParts(recipe).size()+ (SpellRegistry.shapeKey(recipe).contains("aoe")?1:0));
    }
    public boolean known(ItemStack book){
        if(!RunicSpellBindings.knows(book,new RunicSpellBindings.Binding(recipe,trigger,0)))return false;
        // Individual recipe terminology is researched as a separate lexicon entry.
        for(String part:terms())if(GrimoireKnowledge.stage(book,"asuran:recipe:"+part)<3)return false;
        for(char c:text().toCharArray())if(c>='A'&&c<='Z'&&GrimoireKnowledge.stage(book,AsuranLanguage.letterKey(c))<3)return false;
        return true;
    }
    public List<String> terms(){
        List<String> result=new ArrayList<>(SpellRegistry.payloadParts(recipe));
        result.add("shape:"+SpellRegistry.shapeKey(recipe));result.add("trigger:"+trigger.name().toLowerCase(Locale.ROOT));for(var type:RunicEnergyProfile.elements(this))result.add("element:"+type.serializedName());result.addAll(condition.terms());return result;
    }
    /** Study exact researched spell with original ingredients, three stages per terminology set. */
    public boolean study(ItemStack book){
        if(!RunicSpellBindings.knows(book,new RunicSpellBindings.Binding(recipe,trigger,0)))return false;
        boolean changed=false;
        for(String term:terms()){
            String key="asuran:recipe:"+term;int stage=GrimoireKnowledge.stage(book,key);
            if(stage<3)changed|=GrimoireKnowledge.learn(book,key,stage+1);
        }
        if(changed)for(char c:text().toCharArray())if(c>='A'&&c<='Z')GrimoireKnowledge.learn(book,AsuranLanguage.letterKey(c),3);
        return changed;
    }
}
