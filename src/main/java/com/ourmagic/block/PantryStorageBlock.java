package com.ourmagic.block;

import com.ourmagic.block.entity.PantryStorageEntity;
import com.ourmagic.registry.ModBlocks;
import com.ourmagic.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class PantryStorageBlock extends Block implements EntityBlock {
    private final boolean shelf;
    public PantryStorageBlock(Properties properties, boolean shelf) { super(properties); this.shelf=shelf; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shelf ? Block.box(1,0,1,15,15,15) : Block.box(0,0,0,16,16,16);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PantryStorageEntity(pos,state); }

    public boolean shelf(){return shelf;}
    private boolean valid(ItemStack stack) {
        if(stack.isEmpty())return false;
        var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        if(id==null)return false;
        if(id.getNamespace().equals("minecraft"))
            return java.util.Set.of("apple","carrot","potato","beetroot","wheat","bread","egg","pumpkin","melon_slice","sweet_berries","glow_berries","bowl","mushroom_stew","rabbit_stew","beetroot_soup","cooked_beef","cooked_chicken","cooked_porkchop","cooked_cod","cooked_salmon","brown_mushroom","red_mushroom").contains(id.getPath());
        if(!id.getNamespace().equals("ourmagic"))return false;
        return stack.isEdible() || id.getPath().matches("(chopped_|dried_)?(basil|rosemary|mint|ginger|garlic|chili_pepper)")
            || java.util.Set.of("tomato","onion","cabbage","lettuce","corn","cucumber","pear","cherry","peach","orange","lemon","apple_slices","carrot_slices","potato_slices","beetroot_slices","bread_slices").contains(id.getPath());
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if(hand!=InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof PantryStorageEntity pantry))return InteractionResult.PASS;
        if(!level.isClientSide){
            ItemStack held=player.getItemInHand(hand);
            if(state.is(ModBlocks.KITCHEN_BASIN.get())&&held.is(net.minecraft.world.item.Items.WATER_BUCKET)){
                if(pantry.fillBasin()&&!player.getAbilities().instabuild)player.setItemInHand(hand,new ItemStack(net.minecraft.world.item.Items.BUCKET));
            }else if(state.is(ModBlocks.KITCHEN_BASIN.get())&&held.is(net.minecraft.world.item.Items.BUCKET)){
                if(pantry.drainBasin()){
                    if(!player.getAbilities().instabuild)held.shrink(1);
                    ItemStack water=new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET);
                    if(!player.getInventory().add(water))player.drop(water,false);
                }
            }else if(held.isEmpty()){
                ItemStack taken=pantry.take();
                if(!taken.isEmpty()&&!player.getInventory().add(taken))player.drop(taken,false);
            }else if(valid(held)||(state.getBlock()!=ModBlocks.PANTRY_CABINET.get()&&state.getBlock()!=ModBlocks.PANTRY_SHELF.get()&&(held.isEdible()||held.is(ModItems.KITCHEN_KNIFE.get())||held.is(ModItems.WOODEN_SPOON.get())||held.is(ModItems.FLOUR.get())||held.is(ModItems.CULINARY_SALT.get())||held.is(ModItems.GROUND_SPICE.get())||held.is(net.minecraft.world.item.Items.BOWL)||held.is(net.minecraft.world.item.Items.WATER_BUCKET)||held.is(net.minecraft.world.item.Items.BUCKET)))){
                int inserted=pantry.insert(held,player.isShiftKeyDown());
                if(inserted>0 && !player.getAbilities().instabuild)held.shrink(inserted);
                else if(inserted==0)player.displayClientMessage(Component.translatable("message.ourmagic.pantry_storage.full"),true);
            }else player.displayClientMessage(Component.translatable("message.ourmagic.pantry_storage.hint"),true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving){
        if(!state.is(next.getBlock())&&!level.isClientSide&&level.getBlockEntity(pos) instanceof PantryStorageEntity pantry){
            ItemStack stack;
            while(!(stack=pantry.take()).isEmpty())Block.popResource(level,pos,stack);
        }
        super.onRemove(state,level,pos,next,moving);
    }
}

