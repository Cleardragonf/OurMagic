package com.ourmagic.runic;

import com.ourmagic.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Bounded, read-only discovery of an open-top rectangular crucible. */
public final class RunicForgePattern {
    public static final int MAX_SIDE = 8, MAX_HEIGHT = 8;
    private RunicForgePattern() {}
    public record Chamber(BlockPos min, BlockPos max, int heaters, int stabilizers, int drains) {
        public int width() { return max.getX()-min.getX()+1; }
        public int depth() { return max.getZ()-min.getZ()+1; }
        public int height() { return max.getY()-min.getY()+1; }
        public int volume() { return width()*depth()*height(); }
        public int capacityMb() { return volume()*1000; }
    }
    public record Validation(Chamber chamber, String error) {
        public boolean complete() { return chamber != null; }
    }
    private static final class Invalid extends RuntimeException {
        Invalid(String reason) { super(reason); }
    }
    private static BlockState read(Level level, BlockPos p) {
        if (level.isOutsideBuildHeight(p) || !level.hasChunkAt(p))
            throw new Invalid("Unavailable position: "+p.toShortString());
        return level.getBlockState(p);
    }
    private static boolean wall(BlockState s) {
        return s.is(ModBlocks.RUNIC_FORGE_BRICKS.get()) || s.is(ModBlocks.RUNIC_GLASS.get())
            || s.is(ModBlocks.ARCANE_CRUCIBLE.get()) || s.is(ModBlocks.CRUCIBLE_DRAIN.get())
            || s.is(ModBlocks.ARCANE_HEATING_CORE.get()) || s.is(ModBlocks.RUNIC_STABILIZER.get());
    }
    private static int edge(Level l, BlockPos seed, Direction dir) {
        for (int n=1;n<=MAX_SIDE;n++) {
            BlockState s=read(l,seed.relative(dir,n));
            if (!s.isAir()) {
                if (!wall(s)) throw new Invalid("Unexpected chamber obstruction");
                return n-1;
            }
        }
        throw new Invalid("Missing wall or chamber exceeds maximum size");
    }
    public static Validation validate(Level level, BlockPos core) {
        if (!readSafeCore(level,core)) return new Validation(null,"Missing crucible controller");
        Chamber found=null;
        String error="Place the controller in the lowest wall layer, facing an empty chamber.";
        for (Direction inward : Direction.Plane.HORIZONTAL) {
            try {
                Chamber c=discover(level,core,inward);
                if (found!=null) return new Validation(null,"Controller borders multiple chambers");
                found=c;
            } catch (Invalid e) { if (found==null) error=e.getMessage(); }
        }
        return found==null?new Validation(null,error):new Validation(found,"");
    }
    private static boolean readSafeCore(Level l,BlockPos p) {
        return !l.isOutsideBuildHeight(p)&&l.hasChunkAt(p)&&l.getBlockState(p).is(ModBlocks.ARCANE_CRUCIBLE.get());
    }
    private static Chamber discover(Level l,BlockPos core,Direction inward) {
        BlockPos seed=core.relative(inward);
        if (!read(l,seed).isAir()) throw new Invalid("Chamber must be empty");
        int x0=seed.getX()-edge(l,seed,Direction.WEST), x1=seed.getX()+edge(l,seed,Direction.EAST);
        int z0=seed.getZ()-edge(l,seed,Direction.NORTH), z1=seed.getZ()+edge(l,seed,Direction.SOUTH);
        int y0=seed.getY();
        if(x1-x0+1<2||z1-z0+1<2||x1-x0+1>MAX_SIDE||z1-z0+1>MAX_SIDE)
            throw new Invalid("Interior width and depth must be 2–8 blocks");
        int heaters=0,stabilizers=0,drains=0,controllers=0;
        for(int x=x0-1;x<=x1+1;x++) for(int z=z0-1;z<=z1+1;z++) {
            BlockState s=read(l,new BlockPos(x,y0-1,z));
            if(s.is(ModBlocks.ARCANE_HEATING_CORE.get())) heaters++;
            else if(!s.is(ModBlocks.RUNIC_FORGE_BRICKS.get())) throw new Invalid("Incomplete floor at "+new BlockPos(x,y0-1,z).toShortString());
        }
        int height=0;
        for(int y=y0;y<=y0+MAX_HEIGHT;y++) {
            int present=0, perimeter=0;
            for(int x=x0-1;x<=x1+1;x++) for(int z=z0-1;z<=z1+1;z++) {
                BlockPos p=new BlockPos(x,y,z); BlockState s=read(l,p);
                boolean border=x==x0-1||x==x1+1||z==z0-1||z==z1+1;
                if(!border) { if(!s.isAir()) throw new Invalid("Interior obstruction at "+p.toShortString()); continue; }
                perimeter++;
                if(wall(s)) {
                    present++;
                    if(s.is(ModBlocks.ARCANE_CRUCIBLE.get())) controllers++;
                    if(s.is(ModBlocks.ARCANE_HEATING_CORE.get())) heaters++;
                    if(s.is(ModBlocks.RUNIC_STABILIZER.get())) stabilizers++;
                    if(s.is(ModBlocks.CRUCIBLE_DRAIN.get())) drains++;
                } else if(!s.isAir()) throw new Invalid("Invalid wall block at "+p.toShortString());
            }
            if(present==0) break;
            if(present!=perimeter) throw new Invalid("Incomplete wall layer at Y="+y);
            if(y==y0+MAX_HEIGHT) throw new Invalid("Chamber exceeds maximum height");
            height++;
        }
        if(height<1||controllers!=1||heaters<1) throw new Invalid("Requires complete walls, exactly one controller and at least one heating core");
        return new Chamber(new BlockPos(x0,y0,z0),new BlockPos(x1,y0+height-1,z1),heaters,stabilizers,drains);
    }
}
