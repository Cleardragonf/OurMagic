package com.ourmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.ourmagic.block.entity.ArcaneBookshelfEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class ArcaneBookshelfRenderer implements BlockEntityRenderer<ArcaneBookshelfEntity> {
    private final ItemRenderer items;
    public ArcaneBookshelfRenderer(BlockEntityRendererProvider.Context context){items=context.getItemRenderer();}
    @Override public void render(ArcaneBookshelfEntity shelf,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        pose.pushPose();
        pose.translate(.5,.5,.5);
        pose.mulPose(Axis.YP.rotationDegrees(-shelf.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
        for(int slot=0;slot<6;slot++){
            var book=shelf.book(slot);
            if(book.isEmpty())continue;
            pose.pushPose();
            pose.translate((slot%3-1)*.30,slot<3?.235:-.235,.40);
            pose.scale(.40f,.40f,.40f);
            items.renderStatic(book,ItemDisplayContext.FIXED,light,overlay,pose,buffers,shelf.getLevel(),slot);
            pose.popPose();
        }
        pose.popPose();
    }
}
