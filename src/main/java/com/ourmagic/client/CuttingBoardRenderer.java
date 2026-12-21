package com.ourmagic.client;
import com.ourmagic.block.entity.CuttingBoardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;

public final class CuttingBoardRenderer implements BlockEntityRenderer<CuttingBoardEntity> {
    public CuttingBoardRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public void render(CuttingBoardEntity board, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (board.contents().isEmpty()) return;
        pose.pushPose();
        // Cut herb portions have a smaller footprint and sit slightly above the board.
        boolean prepared = board.contents().getItem().getDescriptionId().contains("chopped_");
        pose.translate(0.5, prepared ? 0.18 : 0.16, 0.5);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(prepared ? 0.52F : 0.65F, prepared ? 0.52F : 0.65F, prepared ? 0.52F : 0.65F);
        Minecraft.getInstance().getItemRenderer().renderStatic(board.contents(),ItemDisplayContext.FIXED,light,overlay,pose,buffers,board.getLevel(),0);
        pose.popPose();
    }
}
