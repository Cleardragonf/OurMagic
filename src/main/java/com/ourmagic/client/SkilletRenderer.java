package com.ourmagic.client;
import com.ourmagic.block.entity.SkilletEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;

public final class SkilletRenderer implements BlockEntityRenderer<SkilletEntity> {
    public SkilletRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public void render(SkilletEntity board, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (board.contents().isEmpty()) return;
        pose.pushPose();
        boolean frying = !board.finished() && board.getLevel()!=null
                && com.ourmagic.cooking.CookingHeat.isHeated(board.getLevel(),board.getBlockPos());
        double t=board.getLevel()==null?0:board.getLevel().getGameTime()+partialTick;
        pose.translate(0.5,0.19+(frying?Math.sin(t*.26)*.008:0),0.5);
        if(frying)pose.mulPose(Axis.YP.rotationDegrees((float)Math.sin(t*.15)*3F));
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(0.65F,0.65F,0.65F);
        Minecraft.getInstance().getItemRenderer().renderStatic(board.contents(),ItemDisplayContext.FIXED,light,overlay,pose,buffers,board.getLevel(),0);
        pose.popPose();
    }
}
