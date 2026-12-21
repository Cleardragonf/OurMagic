package com.ourmagic.block;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class FruitLeavesBlock extends LeavesBlock {
    public static final IntegerProperty FRUIT = IntegerProperty.create("fruit",0,3);
    private final Supplier<Item> produce;
    public FruitLeavesBlock(Properties properties, Supplier<Item> produce) {
        super(properties);
        this.produce=produce;
        registerDefaultState(defaultBlockState().setValue(FRUIT,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FRUIT);
    }
    @Override public boolean isRandomlyTicking(BlockState state) { return super.isRandomlyTicking(state) || state.getValue(FRUIT)<3; }
    @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state,level,pos,random);
        BlockState current=level.getBlockState(pos);
        if(current.is(this) && current.getValue(DISTANCE)<7 && current.getValue(FRUIT)<3 && level.getRawBrightness(pos,0)>=9 && random.nextInt(5)==0)
            level.setBlock(pos,current.setValue(FRUIT,current.getValue(FRUIT)+1),3);
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if(state.getValue(FRUIT)!=3 || !player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if(!level.isClientSide) {
            level.setBlock(pos,state.setValue(FRUIT,0),3);
            popResource(level,pos,new ItemStack(produce.get(),1+level.random.nextInt(2)));
            level.playSound(null,pos,SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,SoundSource.BLOCKS,1F,1F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
