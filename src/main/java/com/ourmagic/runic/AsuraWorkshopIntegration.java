package com.ourmagic.runic;

import com.ourmagic.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import java.util.*;

/** Read-only physical attachment discovery. Never loads chunks, transfers resources or changes ownership. */
public final class AsuraWorkshopIntegration {
    private AsuraWorkshopIntegration(){}
    public record Parent(BlockPos center,AsuraWorkshopPattern.Formation formation){
        public Direction outward(BlockPos station){
            int r=formation.radius(),x=station.getX()-center.getX(),z=station.getZ()-center.getZ();
            if(x==r)return Direction.EAST;if(x==-r)return Direction.WEST;
            if(z==r)return Direction.SOUTH;if(z==-r)return Direction.NORTH;
            throw new IllegalArgumentException("Station outside perimeter");
        }
        public boolean inside(BlockPos p){
            return Math.abs(p.getX()-center.getX())<=formation.radius()&&Math.abs(p.getZ()-center.getZ())<=formation.radius();
        }
        public boolean exterior(BlockPos p,BlockPos station){
            Direction d=outward(station);
            return (p.getX()-station.getX())*d.getStepX()+(p.getZ()-station.getZ())*d.getStepZ()>0;
        }
    }
    public record Forge(BlockPos core,RunicForgePattern.Chamber chamber){}
    public record Expansions(Forge forge,RunicScriptoriumPattern.Validation scriptorium,String forgeStatus){
        public String description(){
            return "Runic Forge: "+forgeStatus+" | Runic Scriptorium: "+(scriptorium.complete()?"attached tier "+scriptorium.study().tier()+" ("+scriptorium.study().occupied()+" books)":scriptorium.error());
        }
    }
    private static boolean available(Level l,BlockPos p){return !l.isOutsideBuildHeight(p)&&l.hasChunkAt(p);}
    /** A station can belong only to one complete parent. */
    public static List<Parent> parents(Level l,BlockPos station,boolean engraver){
        List<Parent> found=new ArrayList<>();
        for(int r=AsuraWorkshopPattern.MIN_RADIUS;r<=AsuraWorkshopPattern.MAX_RADIUS;r++){
            for(int i=-r+1;i<r;i++)for(BlockPos c:List.of(station.offset(r,0,i),station.offset(-r,0,i),station.offset(i,0,r),station.offset(i,0,-r))){
                if(!available(l,c)||!l.getBlockState(c).is(ModBlocks.ASURA_PEDESTAL.get()))continue;
                var result=AsuraWorkshopPattern.validate(l,c);
                if(result.complete()&&(engraver?result.formation().engraver():result.formation().altar()).equals(station))
                    found.add(new Parent(c,result.formation()));
            }
        }
        return List.copyOf(new LinkedHashSet<>(found));
    }
    /** Forge outer wall must touch the outward face of the Assembly Altar.
     * Its controller can occupy any legal wall position in the existing crucible pattern. */
    public static List<Forge> forges(Level l,Parent parent){
        BlockPos altar=parent.formation().altar(),contact=altar.relative(parent.outward(altar));
        if(!available(l,contact))return List.of();
        List<Forge> found=new ArrayList<>();
        int limit=RunicForgePattern.MAX_SIDE+1;
        for(int x=-limit;x<=limit;x++)for(int z=-limit;z<=limit;z++){
            BlockPos core=contact.offset(x,0,z);
            if(!parent.exterior(core,altar)||!available(l,core)||!l.getBlockState(core).is(ModBlocks.ARCANE_CRUCIBLE.get()))continue;
            var validation=RunicForgePattern.validate(l,core);if(!validation.complete())continue;
            var c=validation.chamber();
            int x0=c.min().getX()-1,x1=c.max().getX()+1,z0=c.min().getZ()-1,z1=c.max().getZ()+1;
            if(contact.getX()<x0||contact.getX()>x1||contact.getZ()<z0||contact.getZ()>z1)continue;
            if(contact.getX()!=x0&&contact.getX()!=x1&&contact.getZ()!=z0&&contact.getZ()!=z1)continue;
            if(!parent.exterior(new BlockPos(x0,altar.getY(),z0),altar)||!parent.exterior(new BlockPos(x1,altar.getY(),z1),altar))continue;
            found.add(new Forge(core,c));
        }
        return List.copyOf(found);
    }
    public static Expansions inspect(Level l,Parent parent){
        var f=forges(l,parent);
        var study=RunicScriptoriumPattern.validateAttached(l,parent);
        return new Expansions(f.size()==1?f.get(0):null,study,f.isEmpty()?"optional / not attached":f.size()>1?"ambiguous connection":"attached ("+f.get(0).chamber().capacityMb()+" mB)");
    }
    public static String forgeParentStatus(Level l,BlockPos core,RunicForgePattern.Chamber chamber){
        // Inspect altar candidates directly along the four exterior walls, not all nearby pedestals.
        int x0=chamber.min().getX()-1,x1=chamber.max().getX()+1,z0=chamber.min().getZ()-1,z1=chamber.max().getZ()+1,y=core.getY();
        Set<BlockPos> candidates=new HashSet<>();
        for(int x=x0;x<=x1;x++){candidates.add(new BlockPos(x,y,z0-1));candidates.add(new BlockPos(x,y,z1+1));}
        for(int z=z0;z<=z1;z++){candidates.add(new BlockPos(x0-1,y,z));candidates.add(new BlockPos(x1+1,y,z));}
        Set<Parent> owners=new HashSet<>();
        for(var altar:candidates){
            if(!available(l,altar)||!l.getBlockState(altar).is(ModBlocks.RUNIC_ASSEMBLY_ALTAR.get()))continue;
            for(var parent:parents(l,altar,false)){
                var matches=forges(l,parent);
                if(matches.size()==1&&matches.get(0).core().equals(core))owners.add(parent);
            }
        }
        return owners.size()==1?"Attached Asura Workshop at "+owners.iterator().next().center().toShortString():owners.isEmpty()?"Standalone Runic Forge":"Ambiguous Asura attachment; operating standalone";
    }
}
