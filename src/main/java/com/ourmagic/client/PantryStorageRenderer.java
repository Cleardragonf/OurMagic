package com.ourmagic.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.ourmagic.block.entity.PantryStorageEntity;
import com.ourmagic.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
public final class PantryStorageRenderer implements BlockEntityRenderer<PantryStorageEntity> {
    public PantryStorageRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public void render(PantryStorageEntity pantry,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(pantry.getLevel()==null || !((com.ourmagic.block.PantryStorageBlock)pantry.getBlockState().getBlock()).shelf())return;
        for(int i=0;i<pantry.slots();i++){
            if(pantry.slot(i).isEmpty())continue;
            pose.pushPose();
            pose.translate(i%2==0?.29:.71,i<2?.26:.70,.51);
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.scale(.39F,.39F,.39F);
            Minecraft.getInstance().getItemRenderer().renderStatic(pantry.slot(i),ItemDisplayContext.FIXED,light,overlay,pose,buffers,pantry.getLevel(),i);
            pose.popPose();
        }
    }
}

