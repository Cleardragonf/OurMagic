package com.ourmagic.client;

import com.ourmagic.runic.*;
import com.ourmagic.magic.energy.MagicEnergyType;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Read-only visual snapshot, derived from validated inscriptions and actual elemental charge. */
public final class AsuranSurfaceWriting {
    private AsuranSurfaceWriting(){}
    public record Line(String text,int color,boolean luminous){}
    public static List<Line> lines(ItemStack stack){
        if(!RunicInscriptions.valid(stack))return List.of();
        boolean awakened=RunicInscriptions.awakened(stack);
        List<Line> result=new ArrayList<>();
        for(var expression:RunicInscriptions.expressions(stack))
            result.add(line(stack,expression.text(),expression.energyType(),awakened));
        for(var recipe:RunicInscriptions.recipes(stack)){
            boolean ready=RunicEnergyProfile.costs(stack,recipe).entrySet().stream().allMatch(e->RunicInscriptions.charge(stack,e.getKey())>=e.getValue());
            result.add(line(stack,shortText(recipe.text()),recipe.element(),awakened&&ready));
        }
        return List.copyOf(result);
    }
    private static String shortText(String text){
        String[] words=text.split(" ");StringBuilder b=new StringBuilder();
        for(String word:words){if(b.length()+word.length()+1>18)break;if(b.length()>0)b.append(' ');b.append(word);}
        return b.toString();
    }
    private static Line line(ItemStack stack,String text,MagicEnergyType type,boolean awakened){
        int charge=RunicInscriptions.charge(stack,type),max=RunicInscriptions.maxCharge(stack,type);
        if(!awakened||max<=0)return new Line(text,0x514958,false);
        var level=net.minecraft.client.Minecraft.getInstance().level;
        long age=level==null||!stack.hasTag()||!stack.getTag().getCompound("OurMagicArtifactPulse").contains(type.serializedName())?Long.MAX_VALUE:level.getGameTime()-stack.getTag().getCompound("OurMagicArtifactPulse").getLong(type.serializedName());
        float pulse=age>=0&&age<16?1-age/16f:0;
        if(charge<=0&&pulse==0)return new Line(text,0x514958,false);
        float f=.45f+.55f*charge/max;
        int c=type.color();
        int r=(int)(((c>>16)&255)*f),g=(int)(((c>>8)&255)*f),b=(int)((c&255)*f);
        r=(int)(r+(255-r)*pulse*.8f);g=(int)(g+(255-g)*pulse*.8f);b=(int)(b+(255-b)*pulse*.8f);
        return new Line(text,(r<<16)|(g<<8)|b,true);
    }
    public static List<String> slots(RunicAssembly kind){
        return switch(kind){
            case BOW,ARROW -> List.of("channel");
            case SWORD -> List.of("blade.channel");
            case PICKAXE -> List.of("head");
            case AXE,SHOVEL,HOE,DAGGER,GREATSWORD,WARHAMMER,SPEAR -> List.of("channel");
            case HELMET,CHESTPLATE,LEGGINGS -> List.of("channel");
            case BOOTS -> List.of("left_shell","right_shell");
            case SHIELD -> List.of("face");
            default -> List.of();
        };
    }
}
