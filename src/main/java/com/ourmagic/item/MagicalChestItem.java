package com.ourmagic.item;
import com.ourmagic.block.entity.MagicalChestBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import java.util.List;

public final class MagicalChestItem extends BlockItem {
    public MagicalChestItem(Block block,Properties properties){super(block,properties);}
    @Override public boolean isFoil(ItemStack stack){return stack.hasTag()&&stack.getTag().getCompound("BlockEntityTag").hasUUID(MagicalChestBlockEntity.TOKEN);}
    @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flag){
        if(!isFoil(stack)){lines.add(Component.literal("Empty • use Pack to store a structure"));return;}
        int[] b=stack.getTag().getCompound("BlockEntityTag").getIntArray(MagicalChestBlockEntity.BOUNDS);
        lines.add(Component.literal("Packed structure • place and cast Unpack"));
        if(b.length==6)lines.add(Component.literal(b[3]+" x "+b[4]+" x "+b[5]+" cells"));
    }
}
