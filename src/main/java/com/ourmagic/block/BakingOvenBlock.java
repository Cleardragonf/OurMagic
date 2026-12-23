package com.ourmagic.block;
import com.ourmagic.block.entity.BakingOvenEntity;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.ForgeHooks;

public final class BakingOvenBlock extends Block implements EntityBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public BakingOvenBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT,false).setValue(OPEN,false).setValue(FACING,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(LIT,FACING,OPEN); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite()); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new BakingOvenEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != ModBlockEntities.BAKING_OVEN.get()) return null;
        return (world,pos,s,entity) -> BakingOvenEntity.tick(world,pos,s,(BakingOvenEntity)entity);
    }
    private static void give(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) player.drop(stack,false);
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof BakingOvenEntity oven)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        if(held.is(com.ourmagic.registry.ModItems.WOODEN_SPOON.get())){
            if(player.isShiftKeyDown()){player.displayClientMessage(Component.literal("Heat: "+oven.batch.cycleHeat()),true);oven.sync();return InteractionResult.CONSUME;}
            level.setBlock(pos,state.cycle(OPEN),3);
            level.playSound(null,pos,net.minecraft.sounds.SoundEvents.WOODEN_DOOR_OPEN,net.minecraft.sounds.SoundSource.BLOCKS,.5F,1F);
            return InteractionResult.CONSUME;
        }
        if(state.is(com.ourmagic.registry.ModBlocks.ENCHANTED_OVEN.get())&&held.is(com.ourmagic.registry.ModItems.CULINARY_FOCUS.get())&&player instanceof net.minecraft.server.level.ServerPlayer sp){
            if(oven.batch.fuel()<=com.ourmagic.cooking.BakingBatch.MAX_FUEL-400&&com.ourmagic.cooking.CulinaryMagic.spend(sp,8)){oven.batch.addFuel(400);oven.sync();}
            else player.displayClientMessage(Component.literal("Enchanted oven: not enough mana or heat storage is full"),true);
            return InteractionResult.CONSUME;
        }
        if (held.isEmpty()) {
            ItemStack result = player.isShiftKeyDown() ? oven.batch.cancel() : oven.batch.takeOutput();
            give(player,result);
            player.displayClientMessage(Component.literal("Oven: "+oven.batch.elapsed()+"/"+oven.batch.duration()+" ticks; fuel "+oven.batch.fuel()),true);
         } else {
            var recipe = level.getRecipeManager().getRecipeFor(com.ourmagic.recipe.ModRecipeSerializers.BAKING_TYPE.get(),new SimpleContainer(held.copy()),level);
            if (recipe.isPresent()) {
                var baking = recipe.get();
                ItemStack reserved = held.copy();
                reserved.setCount(baking.count());
                if (oven.batch.begin(baking.getId(),player.getUUID(),reserved,baking.getResultItem(level.registryAccess()),baking.ticks())) held.shrink(baking.count());
                oven.sync();
                return InteractionResult.CONSUME;
            }
            int burn = ForgeHooks.getBurnTime(held,RecipeType.SMELTING);
            if (oven.batch.addFuel(burn) && !player.getAbilities().instabuild) {
                ItemStack remainder = held.getCraftingRemainingItem();
                held.shrink(1);
                give(player,remainder);
            }
        }
        oven.sync();
        return InteractionResult.CONSUME;
    }
    @Override public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if(!state.getValue(LIT))return;
        Direction front=state.getValue(FACING);
        double x=pos.getX()+.5+front.getStepX()*.43;
        double z=pos.getZ()+.5+front.getStepZ()*.43;
        if(random.nextInt(2)==0)level.addParticle(net.minecraft.core.particles.ParticleTypes.FLAME,x+(random.nextDouble()-.5)*.12,pos.getY()+.23,z+(random.nextDouble()-.5)*.12,0,.015,0);
        if(random.nextInt(4)==0)level.addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE,x,pos.getY()+.52,z,0,.025,0);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof BakingOvenEntity oven) {
            popResource(level,pos,oven.batch.cancel());
            popResource(level,pos,oven.batch.takeOutput());
        }
        super.onRemove(state,level,pos,next,moving);
    }
}

