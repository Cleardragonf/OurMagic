package com.ourmagic.block;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class HangingFruitBlock extends Block {
    public static final IntegerProperty AGE = IntegerProperty.create("age",0,3);
    private final Supplier<Item> fruit;
    public HangingFruitBlock(Properties properties, Supplier<Item> fruit) {
        super(properties); this.fruit=fruit;
        registerDefaultState(stateDefinition.any().setValue(AGE,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(AGE); }
    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.above()).is(BlockTags.LEAVES) || level.getBlockState(pos.above()).getBlock() instanceof LeavesBlock;
    }
    @Override public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction==Direction.UP && !canSurvive(state,level,pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state,direction,neighbor,level,pos,neighborPos);
    }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return Block.box(3,4,3,13,16,13); }
    @Override public boolean isRandomlyTicking(BlockState state) { return state.getValue(AGE)<3; }
    @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if(canSurvive(state,level,pos) && state.getValue(AGE)<3 && level.getRawBrightness(pos,0)>=7 && random.nextInt(5)==0)
            level.setBlock(pos,state.setValue(AGE,state.getValue(AGE)+1),3);
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if(state.getValue(AGE)!=3 || !player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if(!level.isClientSide) {
            level.setBlock(pos,state.setValue(AGE,0),3);
            popResource(level,pos,new ItemStack(fruit.get()));
            level.playSound(null,pos,net.minecraft.sounds.SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,net.minecraft.sounds.SoundSource.BLOCKS,1F,1F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
