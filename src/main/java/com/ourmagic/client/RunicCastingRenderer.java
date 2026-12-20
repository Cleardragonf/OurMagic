package com.ourmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.ourmagic.runic.MoltenMetals;
import com.ourmagic.runic.RunicCastingEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;

/** Physical casting-table preview: installed mold, rising melt, cooling cast and collected output. */
public final class RunicCastingRenderer implements BlockEntityRenderer<RunicCastingEntity> {
    private static final ResourceLocation LAVA = new ResourceLocation("minecraft", "block/lava_still");
    public RunicCastingRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public void render(RunicCastingEntity entity, float partial, PoseStack poses,
                                 MultiBufferSource buffers, int light, int overlay) {
        ItemStack output = entity.renderOutput();
        ItemStack mold = entity.renderMold();
        int amount = entity.renderAmount();
        int capacity = entity.renderCapacity();

        if (!output.isEmpty() && entity.renderBasin()) {
            poses.pushPose();poses.translate(.5,.51,.5);poses.scale(.65f,.65f,.65f);
            Minecraft.getInstance().getItemRenderer().renderStatic(output,ItemDisplayContext.NONE,light,overlay,poses,buffers,entity.getLevel(),0);poses.popPose();return;
        }
        if (!output.isEmpty()) {
            if (!mold.isEmpty()) item(entity, mold, poses, buffers, light, overlay, 1.36f, 0.85f);
            item(entity, output, poses, buffers, light, overlay, 1.18f, 0.75f);
            return;
        }
        if (!mold.isEmpty()) item(entity, mold, poses, buffers, light, overlay, 1.36f, 0.85f);
        MoltenMetals metal = entity.renderMetal();
        if (metal == null || capacity <= 0 || amount <= 0) return;

        float fraction = Math.min(1f, amount / (float) capacity);
        float cooling = amount == capacity ? Math.min(1f, entity.renderCooling() / 40f) : 0f;
        // The cast darkens as it solidifies, while retaining its metal-specific tint.
        float heat = 1f - 0.70f * cooling;
        float r = ((metal.tint >> 16) & 255) / 255f * heat;
        float g = ((metal.tint >> 8) & 255) / 255f * heat;
        float b = (metal.tint & 255) / 255f * heat;
        float top = entity.renderBasin()?3f/16f+fraction*10f/16f:1.025f+fraction*.12f;
        var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(LAVA);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        if(entity.renderBasin()){
            quad(out,poses.last(),sprite,r,g,b,overlay,3f/16f,top,3f/16f,3f/16f,top,13f/16f,13f/16f,top,13f/16f,13f/16f,top,3f/16f);return;
        }
        // Kept inset from the block edge so distinct neighboring molds stay legible.
        quad(out, poses.last(), sprite, r, g, b, overlay,
             .16f, top, .16f, .16f, top, .84f, .84f, top, .84f, .84f, top, .16f);
        float base = 1.025f;
        if (top > base) {
            quad(out, poses.last(), sprite, r * .8f, g * .8f, b * .8f, overlay,
                 .16f, base, .16f, .84f, base, .16f, .84f, top, .16f, .16f, top, .16f);
            quad(out, poses.last(), sprite, r * .8f, g * .8f, b * .8f, overlay,
                 .84f, base, .84f, .16f, base, .84f, .16f, top, .84f, .84f, top, .84f);
        }
    }

    private static void item(RunicCastingEntity entity, ItemStack stack, PoseStack poses,
                             MultiBufferSource buffers, int light, int overlay, float y, float scale) {
        poses.pushPose();
        poses.translate(.5, y, .5);
        poses.scale(scale, scale, scale);
        poses.mulPose(new Quaternionf(new AxisAngle4f((float) Math.PI / 2f, 1f, 0f, 0f)));
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED,
                light, overlay, poses, buffers, entity.getLevel(), 0);
        poses.popPose();
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, TextureAtlasSprite texture,
                             float r, float g, float b, int overlay, float... xyz) {
        float[] u = {texture.getU0(), texture.getU0(), texture.getU1(), texture.getU1()};
        float[] v = {texture.getV0(), texture.getV1(), texture.getV1(), texture.getV0()};
        for (int i = 0; i < 4; i++)
            out.vertex(pose.pose(), xyz[3*i], xyz[3*i+1], xyz[3*i+2])
                .color(r,g,b,1f).uv(u[i],v[i]).overlayCoords(overlay)
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(),0,1,0).endVertex();
    }
}
