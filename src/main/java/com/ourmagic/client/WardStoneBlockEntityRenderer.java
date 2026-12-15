package com.ourmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ourmagic.OurMagic;
import com.ourmagic.block.entity.WardStoneBlockEntity;
import com.ourmagic.registry.ModBlocks;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;


public class WardStoneBlockEntityRenderer implements BlockEntityRenderer<WardStoneBlockEntity> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(OurMagic.MOD_ID, "textures/block/ward_stone.png");
    public WardStoneBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(WardStoneBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        // MultiblockCuboidRenderer filters camouflage-selected member positions.
        // This is important because only the multiblock master performs the actual
        // render, while any individual Ward Stone may be the selected hidden block.
        MultiblockCuboidRenderer.render(blockEntity, ModBlocks.WARD_STONE.get(), WardStoneBlockEntity.MAX_MULTIBLOCK_STONES, TEXTURE, poseStack, buffer, packedLight, packedOverlay, 1.0F, 1.0F, 1.0F);

    }


    @Override
    public boolean shouldRenderOffScreen(WardStoneBlockEntity blockEntity) {
        return true;
    }

    @Override
    public boolean shouldRender(WardStoneBlockEntity blockEntity, net.minecraft.world.phys.Vec3 cameraPos) {
        var bounds = blockEntity.getRenderBoundingBox();
        double dx = Math.max(0, Math.max(bounds.minX - cameraPos.x, cameraPos.x - bounds.maxX));
        double dy = Math.max(0, Math.max(bounds.minY - cameraPos.y, cameraPos.y - bounds.maxY));
        double dz = Math.max(0, Math.max(bounds.minZ - cameraPos.z, cameraPos.z - bounds.maxZ));
        return dx * dx + dy * dy + dz * dz <= (double)getViewDistance() * getViewDistance();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
