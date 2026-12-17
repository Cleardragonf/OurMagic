package com.ourmagic.runic;

import com.ourmagic.block.entity.ArcaneBookshelfEntity;
import com.ourmagic.item.GrimoireItem;
import com.ourmagic.item.GuideBookItem;
import com.ourmagic.item.WardBookItem;
import com.ourmagic.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import java.util.*;

/** Read-only, bounded room discovery. No ownership or research is granted by inspection. */
public final class RunicScriptoriumPattern {
    public static final int MAX_HORIZONTAL_RADIUS=12, MAX_VERTICAL_RADIUS=6, MAX_INTERIOR=768;
    public static final int MIN_INTERIOR=12, MIN_SHELVES=2, MIN_BOOKS=4;
    private RunicScriptoriumPattern() {}

    public record Study(int volume,int shelves,int occupied,int magical,int ordinary,int tier,List<BlockPos> shelfPositions) {public Study {shelfPositions=List.copyOf(shelfPositions);}}
    public record Validation(Study study,String error) {
        public boolean complete(){return study!=null;}
    }

    public static Validation validate(Level level,BlockPos controller) {
        if(!level.hasChunkAt(controller)||!level.getBlockState(controller).is(ModBlocks.RUNE_ENGRAVER.get()))
            return new Validation(null,"Missing Rune Engraver");
        var parents=AsuraWorkshopIntegration.parents(level,controller,true);
        if(parents.size()>1)return new Validation(null,"Rune Engraver belongs to multiple Asura formations");
        if(parents.size()==1)return validateAttached(level,parents.get(0));
        return discover(level,controller,controller.above(),null);
    }
    /** The perimeter engraver is the annex portal; ritual-side space is excluded.
     * The annex must have real walls on all other sides, including a real wall along
     * the shared boundary except at the engraver portal. */
    public static Validation validateAttached(Level level,AsuraWorkshopIntegration.Parent parent){
        var controller=parent.formation().engraver();
        return discover(level,controller,controller.relative(parent.outward(controller)),parent);
    }
    private static Validation discover(Level level,BlockPos controller,BlockPos seed,AsuraWorkshopIntegration.Parent parent){
        if(!available(level,seed)||boundary(level,seed))
            return new Validation(null,"Leave open workspace above the Rune Engraver");
        Set<BlockPos> visited=new HashSet<>(), shelves=new HashSet<>(), engravers=new HashSet<>();
        ArrayDeque<BlockPos> queue=new ArrayDeque<>();
        visited.add(seed);queue.add(seed);
        if(parent!=null)engravers.add(controller);
        while(!queue.isEmpty()) {
            BlockPos pos=queue.removeFirst();
            for(Direction d:Direction.values()) {
                BlockPos next=pos.relative(d);
                if(!available(level,next))return new Validation(null,"Study reaches unloaded or unavailable space");
                if(Math.abs(next.getX()-controller.getX())>MAX_HORIZONTAL_RADIUS
                    ||Math.abs(next.getZ()-controller.getZ())>MAX_HORIZONTAL_RADIUS
                    ||Math.abs(next.getY()-controller.getY())>MAX_VERTICAL_RADIUS)
                    return new Validation(null,"Study is open or exceeds the discovery radius");
                BlockState state=level.getBlockState(next);
                if(parent!=null&&!parent.exterior(next,controller)){
                    // The shared portal is one block wide and up to three blocks tall.
                    boolean portal=next.getX()==controller.getX()&&next.getZ()==controller.getZ()&&next.getY()>=controller.getY()&&next.getY()<=controller.getY()+2;
                    if(portal||boundary(level,next))continue;
                    return new Validation(null,"Seal the annex boundary outside the Rune Engraver portal");
                }
                if(state.is(ModBlocks.RUNE_ENGRAVER.get()))engravers.add(next);
                if(level.getBlockEntity(next) instanceof ArcaneBookshelfEntity
                    &&state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                    &&state.getValue(BlockStateProperties.HORIZONTAL_FACING)==d.getOpposite()) shelves.add(next);
                if(boundary(level,next))continue;
                if(visited.add(next)) {
                    if(visited.size()>MAX_INTERIOR)return new Validation(null,"Study is open or exceeds "+MAX_INTERIOR+" interior cells");
                    queue.addLast(next);
                }
            }
        }
        if(engravers.size()!=1||!engravers.contains(controller))
            return new Validation(null,"Requires exactly one Rune Engraver per study");
        if(visited.size()<MIN_INTERIOR)return new Validation(null,"Study needs at least "+MIN_INTERIOR+" interior cells");
        if(shelves.size()<MIN_SHELVES)return new Validation(null,"Requires at least two accessible inward-facing Arcane Bookshelves");
        int magical=0,ordinary=0;
        for(BlockPos p:shelves) {
            if(!(level.getBlockEntity(p) instanceof ArcaneBookshelfEntity shelf))continue;
            for(int i=0;i<6;i++) {
                var book=shelf.book(i);
                if(book.isEmpty())continue;
                if(book.getItem() instanceof AsuranDictionaryItem||AsuranManuscriptItem.word(book)!=null||book.is(Items.ENCHANTED_BOOK)||book.getItem() instanceof GrimoireItem
                    ||book.getItem() instanceof GuideBookItem||book.getItem() instanceof WardBookItem)magical++;
                else ordinary++;
            }
        }
        int occupied=magical+ordinary;
        if(occupied<MIN_BOOKS)return new Validation(null,"Stock accessible shelves with at least four books");
        // Breadth requirements prevent one fully stocked shelf from unlocking a large library tier.
        int tier=shelves.size()>=8&&occupied>=32&&magical>=12?3:
                 shelves.size()>=4&&occupied>=16&&magical>=4?2:1;
        return new Validation(new Study(visited.size(),shelves.size(),occupied,magical,ordinary,tier,new ArrayList<>(shelves)),"");
    }
    private static boolean available(Level level,BlockPos pos) {
        return !level.isOutsideBuildHeight(pos)&&level.hasChunkAt(pos);
    }
    private static boolean boundary(Level level,BlockPos pos) {
        BlockState state=level.getBlockState(pos);
        if(state.getBlock() instanceof DoorBlock||state.getBlock() instanceof TrapDoorBlock)
            return !state.getValue(BlockStateProperties.OPEN);
        return Block.isShapeFullBlock(state.getCollisionShape(level,pos));
    }
}
