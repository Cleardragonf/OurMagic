package com.ourmagic.client;

import com.ourmagic.entity.RunicSentinelEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public final class RunicSentinelRenderer extends HumanoidMobRenderer<RunicSentinelEntity, RunicSentinelModel> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("minecraft", "textures/entity/player/wide/steve.png");
    public RunicSentinelRenderer(EntityRendererProvider.Context context) {
        super(context, new RunicSentinelModel(context.bakeLayer(RunicSentinelModel.LAYER)), 0.5F);
    }
    @Override
    public ResourceLocation getTextureLocation(RunicSentinelEntity entity) {
        return TEXTURE;
    }
}
