package com.ourmagic.runic;

import com.ourmagic.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import java.util.*;

/** Centered, expandable square ritual floor; no forced chunk loads. */
public final class AsuraWorkshopPattern {
    public static final int MIN_RADIUS=3,MAX_RADIUS=11;
    private AsuraWorkshopPattern(){}
    public record Formation(int radius,List<BlockPos> pylons,BlockPos altar,BlockPos engraver){
        public Formation {pylons=List.copyOf(pylons);}
        public int tier(){return pylons.size()>8?3:pylons.size()>4?2:1;}
        public int bufferCapacity(){return pylons.size()*AsuraStationEntity.CAPACITY;}
    }
    public record Validation(Formation formation,String error){public boolean complete(){return formation!=null;}}
    public static Validation validate(Level level,BlockPos center){
        if(!available(level,center)||!level.getBlockState(center).is(ModBlocks.ASURA_PEDESTAL.get()))
            return new Validation(null,"Missing empowerment pedestal");
        Formation found=null;
        for(int r=MIN_RADIUS;r<=MAX_RADIUS;r++){
            Formation f=at(level,center,r);
            if(f!=null){
                if(found!=null)return new Validation(null,"Multiple overlapping ritual formations");
                found=f;
            }
        }
        return found==null?new Validation(null,"Requires 7–23 square ritual floor, four corner pylons, optional symmetric side pylons, one Assembly Altar and one Rune Engraver, clear ritual space"):new Validation(found,"");
    }
    private static boolean available(Level l,BlockPos p){return !l.isOutsideBuildHeight(p)&&l.hasChunkAt(p);}
    private static Formation at(Level l,BlockPos c,int r){
        List<BlockPos> pylons=new ArrayList<>();
        BlockPos altar=null,engraver=null;
        int middle=0,outer=0;
        for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
            BlockPos p=c.offset(x,0,z),floor=p.below();
            if(!available(l,p)||!available(l,floor)||!available(l,p.above())||!available(l,p.above(2)))return null;
            if(!l.getBlockState(floor).is(ModBlocks.ASURA_RITUAL_FLOOR.get()))return null;
            var state=l.getBlockState(p);
            boolean corner=Math.abs(x)==r&&Math.abs(z)==r;
            if(corner){
                if(!state.is(ModBlocks.ASURA_PYLON.get()))return null;
                pylons.add(p);
            }else if(state.is(ModBlocks.ASURA_PYLON.get())){
                boolean perimeter=Math.abs(x)==r||Math.abs(z)==r;
                if(!perimeter||r<5)return null;
                int offset=Math.abs(x)==r?Math.abs(z):Math.abs(x);
                if(offset==0)middle++;
                else if(r>=8&&offset==r/2)outer++;
                else return null;
                pylons.add(p);
            }else if(x==0&&z==0){
                if(!state.is(ModBlocks.ASURA_PEDESTAL.get()))return null;
            }else if(state.is(ModBlocks.RUNIC_ASSEMBLY_ALTAR.get())){
                if(altar!=null||Math.abs(x)!=r&&Math.abs(z)!=r)return null;
                altar=p;
            }else if(state.is(ModBlocks.RUNE_ENGRAVER.get())){
                if(engraver!=null||Math.abs(x)!=r&&Math.abs(z)!=r)return null;
                engraver=p;
            }else if(!state.isAir())return null;
            if(!l.getBlockState(p.above()).isAir()||!l.getBlockState(p.above(2)).isAir())return null;
        }
        if((middle!=0&&middle!=4)||(outer!=0&&outer!=8)||(outer>0&&middle!=4))return null;
        return altar==null||engraver==null?null:new Formation(r,List.copyOf(pylons),altar,engraver);
    }
}
