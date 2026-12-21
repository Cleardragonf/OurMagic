package com.ourmagic.client;
import com.ourmagic.cooking.BakingBatch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.item.ItemDisplayContext;
public final class BatchKitchenRenderer<T extends BlockEntity> implements BlockEntityRenderer<T>{
    private final java.util.function.Function<T,BakingBatch> batch;
    public BatchKitchenRenderer(BlockEntityRendererProvider.Context c,java.util.function.Function<T,BakingBatch> batch){this.batch=batch;}
    @Override public void render(T e,float partial,PoseStack pose,MultiBufferSource b,int light,int overlay){
        if(e.getLevel()==null||!e.getBlockState().getValue(BlockStateProperties.OPEN))return;
        var item=batch.apply(e).displayItem();if(item.isEmpty())return;
        pose.pushPose();pose.translate(.5,.48,.5);
        var facing=e.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()+180));pose.translate(0,0,-.18);
        pose.scale(.52F,.52F,.52F);
        Minecraft.getInstance().getItemRenderer().renderStatic(item,ItemDisplayContext.FIXED,light,overlay,pose,b,e.getLevel(),0);
        pose.popPose();
    }
}
