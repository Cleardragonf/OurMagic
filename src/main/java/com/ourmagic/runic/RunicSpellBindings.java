package com.ourmagic.runic;

import com.ourmagic.magic.*;
import com.ourmagic.item.GrimoireItem;
import com.ourmagic.magic.spell.runtime.*;
import com.ourmagic.magic.spell.shapes.SpellTarget;
import com.ourmagic.wand.WandData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Equipment chooses an explicit event target. Only audited existing recipes are admitted. */
public final class RunicSpellBindings {
    private RunicSpellBindings(){}
    public enum Trigger { HIT, BLOCK, HURT, FALL, MOVE, MINE, CONTACT, CONDITION, DRAW, RELEASE, FLIGHT, IMPACT, ENTITY_HIT, BLOCK_HIT }
    public record Binding(String recipe,Trigger trigger,int minimumConductivity){}
    public static Binding resolve(AsuranLanguage.Expression e,RunicAssembly kind){
        if(e==null||kind==null)return null;
        var element=e.element();var action=e.action();
        if(kind.weapon()&&(action==AsuranLanguage.Word.VARTH||action==AsuranLanguage.Word.VORAK||e.target()==AsuranLanguage.Word.TAER)){
            if(action==AsuranLanguage.Word.VORAK&&element==AsuranLanguage.Word.VAEL)return binding("push@target",Trigger.HIT,5);
            if(action!=AsuranLanguage.Word.VARTH)return null;
            return switch(element){
                case PHEYEER -> binding("fire@target",Trigger.HIT,5);
                case SYRAETH -> binding("lightning@target",Trigger.HIT,7);
                case AETHYR -> binding("missile@target",Trigger.HIT,5);
                case THARUN -> binding("bind@target",Trigger.HIT,5);
                case NOXAR -> binding("lifedrain@target",Trigger.HIT,7);
                default -> null;
            };
        }
        if(kind.tool()&&element==AsuranLanguage.Word.AETHYR&&action==AsuranLanguage.Word.DRAEV)
            return binding("gather@items_self_aoe",Trigger.MINE,5);
        if(kind==RunicAssembly.SHIELD||kind==RunicAssembly.HELMET||kind==RunicAssembly.CHESTPLATE||kind==RunicAssembly.LEGGINGS||kind==RunicAssembly.BOOTS){
            Trigger trigger=kind==RunicAssembly.SHIELD?Trigger.BLOCK:Trigger.HURT;
            if(action==AsuranLanguage.Word.MENDRA&&element==AsuranLanguage.Word.VYRA)return binding("heal@self",trigger,5);
            if(action==AsuranLanguage.Word.KAEL){
                return switch(element){
                    case THARUN -> binding("fortify@self",trigger,5);
                    case PHEYEER -> binding("fireguard@self",trigger,5);
                    case VAEL -> kind==RunicAssembly.HELMET?binding("bubble@self",Trigger.HURT,5):null;
                    case SYRAETH -> kind==RunicAssembly.BOOTS?binding("fallguard@self",Trigger.FALL,5):null;
                    default -> null;
                };
            }
        }
        return null;
    }
    private static Binding binding(String key,Trigger trigger,int conductivity){
        return SpellRegistry.isValidRecipe(key)?new Binding(key,trigger,conductivity):null;
    }
    public static boolean supports(ItemStack stack,AsuranLanguage.Expression expression){
        var k=RunicInscriptions.kind(stack);var b=resolve(expression,k);if(b==null)return false;
        var stats=RunicEquipmentStats.of(k,stack);
        return stats.conductivity()>=b.minimumConductivity()+(expression.modifier()==null?0:2)
            &&stats.capacity()>=expression.capacity();
    }
    public static boolean knows(ItemStack book,Binding b){
        if(b==null)return false;
        var requirements=SpellIngredients.requirementsFor(b.recipe());
        return GrimoireItem.containsSpell(book,b.recipe())||(!requirements.isEmpty()&&requirements.stream().allMatch(r->GrimoireKnowledge.discovered(book,b.recipe(),r)));
    }
    public static int castCost(Binding b,AsuranLanguage.Expression e){
        return Math.max(1,SpellRegistry.get(b.recipe()).manaCost())*(e.modifier()==null?10:15);
    }
    public static int cooldown(Binding b){return Math.max(20,SpellRegistry.get(b.recipe()).cooldownTicks());}
    public static boolean activate(ServerPlayer owner,ItemStack equipment,Trigger trigger,SpellTarget target){
        if(!RunicInscriptions.awakened(equipment)||!owner.isAlive()||owner.isSpectator())return false;
        for(var recipe:RunicInscriptions.recipes(equipment)){
            if(recipe.trigger()!=trigger||!recipe.supports(equipment)||!recipe.condition().matches(owner,equipment,recipe))continue;
            String shape=SpellRegistry.shapeKey(recipe.recipe());
            var actual=shape.equals("target")||shape.equals("target_aoe")||shape.equals("ally_target_aoe")||shape.equals("block")?target:SpellTarget.living(owner);
            if(actual==null)continue;
            if(!RunicEffectAwareness.useful(recipe.recipe(),owner))continue;
            if(shape.equals("block")&&!RunicEnvironmentalTargets.canFreeze(owner,actual,equipment))continue;
            if(shape.equals("target")&&actual.entity().filter(e->e.isAlive()).isEmpty())continue;
            if(!(SpellRegistry.get(recipe.recipe()) instanceof com.ourmagic.magic.spell.BaseSpell spell))continue;
            if(!RunicInscriptions.reserveRecipe(equipment,recipe,owner.serverLevel().getGameTime()))continue;
            var data=new WandData("runic_equipment","Runic equipment",1f,List.of(),0,0);
            var context=new SpellContext(owner.serverLevel(),owner,equipment,data,spell).withoutBeams();
            if(spell.castAt(context,actual)){RunicArtifactFeedback.castRecipe(owner,equipment,recipe,actual.position());return true;}
            RunicInscriptions.refundRecipe(equipment,recipe);
        }
        for(var expression:RunicInscriptions.expressions(equipment)){
            var binding=resolve(expression,RunicInscriptions.kind(equipment));
            if(binding==null||binding.trigger()!=trigger||!supports(equipment,expression))continue;
            var spell=SpellRegistry.get(binding.recipe());
            var actual=SpellRegistry.shapeKey(binding.recipe()).equals("self")?SpellTarget.living(owner):target;
            if(actual==null)continue;
            if(!RunicEffectAwareness.useful(binding.recipe(),owner))continue;
            if(!RunicInscriptions.beginSpell(equipment,expression,castCost(binding,expression),owner.serverLevel().getGameTime(),cooldown(binding)))continue;
            // Synthetic casting context: no wand NBT, player mana, wand XP or manual casting input.
            float power=expression.modifier()==AsuranLanguage.Word.MAGNAR?1.3f:1f;
            var data=new WandData("runic_equipment","Runic equipment",power,List.of(),0,0);
            var context=new SpellContext(owner.serverLevel(),owner,equipment,data,spell).withoutBeams();
            if(expression.modifier()==AsuranLanguage.Word.VELOR)context=context.withCastIteration(0,1,1.35f);
            boolean applied=MagicStatusEffects.tryReflectSpell(context,actual);
            if(!applied)for(var payload:SpellRegistry.payloadEffectsExcluding(binding.recipe(),Set.of()))applied|=payload.apply(context,actual);
            // Charge reserved before effects to prevent recursive damage events from double-casting.
            if(applied){RunicArtifactFeedback.cast(owner,equipment,expression.energyType(),actual.position(),castCost(binding,expression));return true;}
            RunicInscriptions.refundSpell(equipment,expression,castCost(binding,expression));
        }
        return false;
    }
}
