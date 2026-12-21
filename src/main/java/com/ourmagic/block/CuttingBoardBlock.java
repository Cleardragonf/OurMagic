package com.ourmagic.block;
import com.ourmagic.block.entity.CuttingBoardEntity;
import com.ourmagic.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import com.ourmagic.recipe.ModRecipeSerializers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CuttingBoardBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(1, 0, 2, 15, 2, 14);
    public CuttingBoardBlock(Properties properties) { super(properties); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CuttingBoardEntity(pos,state); }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    private static ItemStack cut(Level level, ItemStack input) {
        if (input.isEmpty()) return ItemStack.EMPTY;
        SimpleContainer container = new SimpleContainer(input.copyWithCount(1));
        return level.getRecipeManager().getRecipeFor(ModRecipeSerializers.CUTTING_TYPE.get(), container, level)
                .map(recipe -> recipe.assemble(container, level.registryAccess())).orElse(ItemStack.EMPTY);
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof CuttingBoardEntity board)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (board.contents().isEmpty() && !cut(level, held).isEmpty()) {
                board.setContents(held.copyWithCount(1));
                if (!player.getAbilities().instabuild) held.shrink(1);
            } else if (held.is(ModItems.KITCHEN_KNIFE.get()) && board.contents().getCount() == 1 && !cut(level, board.contents()).isEmpty()) {
                board.setContents(cut(level, board.contents()));
                if (!player.getAbilities().instabuild) held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
                if(level instanceof net.minecraft.server.level.ServerLevel server)server.sendParticles(new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM,board.contents()),pos.getX()+.5,pos.getY()+.2,pos.getZ()+.5,6,.12,.04,.12,.04);
                level.playSound(null,pos,SoundEvents.WOOD_HIT,SoundSource.BLOCKS,0.8F,1.2F);
                if(level instanceof net.minecraft.server.level.ServerLevel server)
                    server.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,pos.getX()+.5,pos.getY()+.22,pos.getZ()+.5,4,.12,.02,.12,.03);
            } else if (held.isEmpty() && !board.contents().isEmpty()) {
                ItemStack result = board.contents().copy();
                board.setContents(ItemStack.EMPTY);
                if (!player.getInventory().add(result)) player.drop(result,false);
            } else player.displayClientMessage(Component.translatable("message.ourmagic.cutting_board.hint"),true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!state.is(replacement.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof CuttingBoardEntity board) {
            Block.popResource(level,pos,board.contents().copy());
            board.setContents(ItemStack.EMPTY);
        }
        super.onRemove(state,level,pos,replacement,moving);
    }
}
