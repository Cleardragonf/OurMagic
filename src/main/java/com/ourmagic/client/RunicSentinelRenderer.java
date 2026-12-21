package com.ourmagic.client;

import com.ourmagic.entity.RunicSentinelEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public final class RunicSentinelRenderer extends HumanoidMobRenderer<RunicSentinelEntity, RunicSentinelModel> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("ourmagic", "textures/entity/runic_sentinel.png");
    public RunicSentinelRenderer(EntityRendererProvider.Context context) {
        super(context, new RunicSentinelModel(context.bakeLayer(RunicSentinelModel.LAYER)), 0.5F);
        addLayer(new GuardianGlowLayer<>(this, "runic_sentinel"));
    }
    @Override
    public ResourceLocation getTextureLocation(RunicSentinelEntity entity) {
        return TEXTURE;
    }
}
