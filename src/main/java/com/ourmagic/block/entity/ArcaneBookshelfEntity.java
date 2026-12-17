package com.ourmagic.block.entity;

import com.ourmagic.item.GrimoireItem;
import com.ourmagic.item.GuideBookItem;
import com.ourmagic.item.WardBookItem;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;

public class ArcaneBookshelfEntity extends BlockEntity {
    private final NonNullList<ItemStack> books=NonNullList.withSize(6,ItemStack.EMPTY);
    public ArcaneBookshelfEntity(BlockPos p,BlockState s){super(ModBlockEntities.ARCANE_BOOKSHELF.get(),p,s);}
    public ItemStack book(int slot){return books.get(slot);}
    public static boolean accepts(ItemStack s){return s.getItem() instanceof com.ourmagic.runic.AsuranDictionaryItem||s.getItem() instanceof com.ourmagic.runic.AsuranManuscriptItem||s.is(Items.BOOK)||s.is(Items.WRITTEN_BOOK)||s.is(Items.WRITABLE_BOOK)||s.is(Items.ENCHANTED_BOOK)||s.getItem() instanceof GrimoireItem||s.getItem() instanceof GuideBookItem||s.getItem() instanceof WardBookItem;}
    public void interact(int slot,Player player,InteractionHand hand){
        ItemStack held=player.getItemInHand(hand),stored=books.get(slot);
        if(!stored.isEmpty()&&held.isEmpty()){
            books.set(slot,ItemStack.EMPTY);
            player.setItemInHand(hand,stored);
        }else if(stored.isEmpty()&&accepts(held)){
            books.set(slot,held.copyWithCount(1));
            held.shrink(1);
        }else return;
        player.getInventory().setChanged();setChanged();
        level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);
    }
    public void dropBooks(){for(int i=0;i<6;i++){ItemStack s=books.set(i,ItemStack.EMPTY);if(!s.isEmpty())Block.popResource(level,worldPosition,s);}setChanged();}
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);ContainerHelper.saveAllItems(tag,books);}
    @Override public void load(CompoundTag tag){super.load(tag);for(int i=0;i<6;i++)books.set(i,ItemStack.EMPTY);ContainerHelper.loadAllItems(tag,books);}
    @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
