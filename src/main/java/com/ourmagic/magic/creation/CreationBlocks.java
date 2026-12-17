package com.ourmagic.magic.creation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import java.util.*;

/** Placement plans use vanilla state selection, not raw default states. */
public final class CreationBlocks {
    private CreationBlocks() {}
    public record Cell(BlockPos pos, BlockState state) {}
    public static List<Cell> placement(Level level, Player player, BlockPos pos, Block block, Direction preferredFace) {
        if (forbidden(block)) return List.of();
        if (liquid(block)) {
            if (!level.getBlockState(pos).isAir() || block==Blocks.WATER&&level.dimensionType().ultraWarm()) return List.of();
            return List.of(new Cell(pos,block.defaultBlockState()));
        }
        if (!(block.asItem() instanceof BlockItem item) || item.getBlock()!=block || !level.getBlockState(pos).isAir()) return List.of();
        ItemStack stack=new ItemStack(item);
        List<Direction> faces=new ArrayList<>();
        faces.add(preferredFace);
        for(Direction dir:Direction.values())if(!faces.contains(dir))faces.add(dir);
        for(Direction face:faces){
            BlockPos support=pos.relative(face.getOpposite());
            Vec3 hit=Vec3.atCenterOf(support).add(face.getStepX()*.5,face.getStepY()*.5,face.getStepZ()*.5);
            // Explicit target: a synthetic hit on the selected supporting face.
            BlockPlaceContext ctx=new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,new BlockHitResult(hit,face,support,false)){
                @Override public BlockPos getClickedPos(){return pos;}
                @Override public boolean replacingClickedOnBlock(){return false;}
            };
            BlockState state=block.getStateForPlacement(ctx);
            if(state==null||!state.canSurvive(level,pos)||!level.isUnobstructed(state,pos,CollisionContext.of(player)))continue;
            List<Cell> cells=new ArrayList<>();
            cells.add(new Cell(pos,state));
            if(block instanceof DoorBlock || block instanceof DoublePlantBlock){
                if(!state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF))continue;
                cells.set(0,new Cell(pos,state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.LOWER)));
                cells.add(new Cell(pos.above(),state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.UPPER)));
            }else if(block instanceof BedBlock){
                Direction facing=state.getValue(BlockStateProperties.HORIZONTAL_FACING);
                cells.set(0,new Cell(pos,state.setValue(BlockStateProperties.BED_PART,BedPart.FOOT)));
                cells.add(new Cell(pos.relative(facing),state.setValue(BlockStateProperties.BED_PART,BedPart.HEAD)));
            }
            if(cells.stream().allMatch(c->level.hasChunkAt(c.pos())&&!level.isOutsideBuildHeight(c.pos())&&level.getWorldBorder().isWithinBounds(c.pos())&&level.getBlockState(c.pos()).isAir()&&level.isUnobstructed(c.state(),c.pos(),CollisionContext.of(player))))return List.copyOf(cells);
        }
        return List.of();
    }
    public static List<BlockPos> breakCells(Level level, BlockPos pos, BlockState state){
        BlockPos partner=null;
        if(state.getBlock() instanceof DoorBlock||state.getBlock() instanceof DoublePlantBlock)
            partner=state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF)==DoubleBlockHalf.LOWER?pos.above():pos.below();
        else if(state.getBlock() instanceof BedBlock){
            Direction dir=state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            partner=pos.relative(state.getValue(BlockStateProperties.BED_PART)==BedPart.FOOT?dir:dir.getOpposite());
        }
        if(partner!=null&&level.hasChunkAt(partner)&&level.getBlockState(partner).is(state.getBlock()))return List.of(pos,partner);
        return List.of(pos);
    }
    public static ItemStack harvestTool(Player player,BlockState state){
        if(!state.requiresCorrectToolForDrops())return ItemStack.EMPTY;
        ItemStack best=ItemStack.EMPTY;
        float speed=0;
        for(int i=0;i<player.getInventory().items.size();i++){
            ItemStack stack=player.getInventory().items.get(i);
            if(stack.isCorrectToolForDrops(state)&&stack.getDestroySpeed(state)>speed){best=stack;speed=stack.getDestroySpeed(state);}
        }
        return best;
    }
    public static boolean safeEntity(BlockState state){
        return !forbidden(state.getBlock());
    }
    public static boolean forbidden(Block block){
        return block instanceof CommandBlock || block==Blocks.STRUCTURE_BLOCK || block==Blocks.JIGSAW || block==Blocks.MOVING_PISTON;
    }
    public static boolean liquid(Block block){return block==Blocks.WATER||block==Blocks.LAVA;}
    public static boolean sourceLiquid(BlockState state){return liquid(state.getBlock())&&state.getFluidState().isSource();}
    public static net.minecraft.world.item.Item materialItem(Block block){
        if(block==Blocks.WATER)return net.minecraft.world.item.Items.WATER_BUCKET;
        if(block==Blocks.LAVA)return net.minecraft.world.item.Items.LAVA_BUCKET;
        return block.asItem();
    }
    public static ItemStack bucketResult(Block block){
        return new ItemStack(materialItem(block));
    }
}
