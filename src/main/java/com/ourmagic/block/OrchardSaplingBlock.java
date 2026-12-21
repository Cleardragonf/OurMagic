package com.ourmagic.block;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

public final class OrchardSaplingBlock extends BushBlock implements BonemealableBlock {
    private final Supplier<Block> log, leaves, fruit;
    private final int height, radius;
    public OrchardSaplingBlock(Properties properties, Supplier<Block> log, Supplier<Block> leaves, Supplier<Block> fruit, int height, int radius) {
        super(properties); this.log=log; this.leaves=leaves; this.fruit=fruit; this.height=height; this.radius=radius;
    }
    @Override public boolean isRandomlyTicking(BlockState state) { return true; }
    @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if(level.getRawBrightness(pos.above(),0)>=9 && random.nextInt(7)==0) grow(level,pos,random);
    }
    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean client) { return true; }
    @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) { return random.nextFloat()<0.45F; }
    @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) { grow(level,pos,random); }
    private void grow(ServerLevel level, BlockPos pos, RandomSource random) {
        int h=height+random.nextInt(2);
        Map<BlockPos,BlockState> plan=new LinkedHashMap<>();
        BlockState foliage=leaves.get().defaultBlockState();
        // A compact crown with asymmetrical lobes supported by real logs.
        int crownY=h-1;
        for(int y=h-2;y<=h;y++) {
            int r=y==h?Math.max(1,radius-1):radius;
            for(int x=-r;x<=r;x++) for(int z=-r;z<=r;z++) {
                if(Math.abs(x)+Math.abs(z)>r+1) continue;
                if(Math.abs(x)+Math.abs(z)>r && random.nextInt(4)==0) continue;
                plan.put(pos.offset(x,y,z),foliage);
            }
        }
        List<net.minecraft.core.Direction> directions=new ArrayList<>(List.of(net.minecraft.core.Direction.NORTH,net.minecraft.core.Direction.SOUTH,net.minecraft.core.Direction.EAST,net.minecraft.core.Direction.WEST));
        for(int i=directions.size()-1;i>0;i--) Collections.swap(directions,i,random.nextInt(i+1));
        int branches=radius==3?3:radius==2?2:1;
        for(int i=0;i<branches;i++) {
            var direction=directions.get(i);
            int length=radius==3?2:1;
            int branchY=crownY-1+(i%2);
            BlockPos base=pos.above(branchY);
            for(int n=1;n<=length;n++) {
                BlockPos branch=base.relative(direction,n);
                BlockState wood=log.get().defaultBlockState();
                if(wood.hasProperty(RotatedPillarBlock.AXIS)) wood=wood.setValue(RotatedPillarBlock.AXIS,direction.getAxis());
                plan.put(branch,wood);
            }
            BlockPos tip=base.relative(direction,length).above();
            for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++) {
                if(Math.abs(dx)+Math.abs(dz)==2 && random.nextBoolean()) continue;
                plan.putIfAbsent(tip.offset(dx,0,dz),foliage);
            }
            plan.putIfAbsent(tip.above(),foliage);
        }
        for(int y=0;y<h;y++) plan.put(pos.above(y),log.get().defaultBlockState());
        for(BlockPos p:plan.keySet()) {
            if(!level.isInWorldBounds(p) || !level.hasChunkAt(p) || (!p.equals(pos) && !level.isEmptyBlock(p))) return;
        }
        for(var entry:plan.entrySet()) if(entry.getValue().is(log.get())) level.setBlock(entry.getKey(),entry.getValue(),3);
        for(var entry:plan.entrySet()) if(entry.getValue().is(leaves.get())) level.setBlock(entry.getKey(),entry.getValue(),3);
        List<BlockPos> candidates=new ArrayList<>();
        for(var entry:plan.entrySet()) if(entry.getValue().is(leaves.get()) && level.isEmptyBlock(entry.getKey().below()) && entry.getKey().getY()>=pos.getY()+3 && entry.getKey().below().getY()<=pos.getY()+h-1) candidates.add(entry.getKey().below());
        int count=Math.min(candidates.size(),3+random.nextInt(3));
        for(int i=0;i<count;i++) {
            BlockPos p=candidates.remove(random.nextInt(candidates.size()));
            level.setBlock(p,fruit.get().defaultBlockState(),3);
        }
    }
}
