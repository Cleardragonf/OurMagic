package com.ourmagic.block;
import com.ourmagic.block.entity.SaltBasinEntity;
import com.ourmagic.registry.ModBlockEntities;
import com.ourmagic.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class SaltBasinBlock extends Block implements EntityBlock {
    public static final IntegerProperty STAGE=IntegerProperty.create("stage",0,2);
    private static final VoxelShape SHAPE=Block.box(0,0,0,16,5,16);
    public SaltBasinBlock(Properties properties) { super(properties); registerDefaultState(stateDefinition.any().setValue(STAGE,0)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(STAGE); }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new SaltBasinEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
        return level.isClientSide || type!=ModBlockEntities.SALT_BASIN.get()?null:(world,pos,s,entity)->SaltBasinEntity.tick(world,pos,s,(SaltBasinEntity)entity);
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if(hand!=InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof SaltBasinEntity basin)) return InteractionResult.PASS;
        ItemStack held=player.getItemInHand(hand);
        if(!held.isEmpty() && !held.is(ModItems.SALTWATER_BUCKET.get())) return InteractionResult.PASS;
        if(level.isClientSide) return InteractionResult.SUCCESS;
        if(held.is(ModItems.SALTWATER_BUCKET.get()) && basin.fill()) {
            if(!player.getAbilities().instabuild) player.setItemInHand(hand,new ItemStack(Items.BUCKET));
        } else if(held.isEmpty() && basin.harvest()) {
            ItemStack salt=new ItemStack(ModItems.CULINARY_SALT.get(),4);
            if(!player.getInventory().add(salt)) player.drop(salt,false);
        } else player.displayClientMessage(Component.literal("Salt basin: "+(basin.filled()?basin.progress()*100/SaltBasinEntity.TARGET+"%":"empty")),true);
        return InteractionResult.CONSUME;
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving) {
        if(!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof SaltBasinEntity basin && basin.harvest()) popResource(level,pos,new ItemStack(ModItems.CULINARY_SALT.get(),4));
        super.onRemove(state,level,pos,next,moving);
    }
}
