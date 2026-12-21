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
        for(int y=h-2;y<=h;y++) {
            int r=y==h?Math.max(1,radius-1):radius;
            for(int x=-r;x<=r;x++) for(int z=-r;z<=r;z++) {
                if(Math.abs(x)+Math.abs(z)>r+1) continue;
                plan.put(pos.offset(x,y,z),foliage);
            }
        }
        for(int y=0;y<h;y++) plan.put(pos.above(y),log.get().defaultBlockState());
        for(BlockPos p:plan.keySet()) {
            if(!level.isInWorldBounds(p) || !level.hasChunkAt(p) || (!p.equals(pos) && !level.isEmptyBlock(p))) return;
        }
        for(var entry:plan.entrySet()) if(entry.getValue().is(log.get())) level.setBlock(entry.getKey(),entry.getValue(),3);
        for(var entry:plan.entrySet()) if(entry.getValue().is(leaves.get())) level.setBlock(entry.getKey(),entry.getValue(),3);
        List<BlockPos> candidates=new ArrayList<>();
        for(var entry:plan.entrySet()) if(entry.getValue().is(leaves.get()) && level.isEmptyBlock(entry.getKey().below())) candidates.add(entry.getKey().below());
        int count=Math.min(candidates.size(),3+random.nextInt(3));
        for(int i=0;i<count;i++) {
            BlockPos p=candidates.remove(random.nextInt(candidates.size()));
            level.setBlock(p,fruit.get().defaultBlockState(),3);
        }
    }
}
