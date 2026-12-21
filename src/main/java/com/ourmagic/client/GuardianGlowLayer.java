package com.ourmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.util.Mth;

public final class GuardianGlowLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T,M> {
    private final ResourceLocation mask;
    public GuardianGlowLayer(RenderLayerParent<T,M> parent, String name) {
        super(parent);
        mask = new ResourceLocation("ourmagic", "textures/entity/" + name + "_glow.png");
    }
    @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity,
            float swing, float amount, float partial, float age, float yaw, float pitch) {
        if (entity.isInvisible()) return;
        float intensity = entity instanceof com.ourmagic.entity.RunicGolemEntity
                ? 0.75F + 0.25F * Mth.sin(age * 0.12F) : 0.65F;
        if (entity instanceof com.ourmagic.entity.RunicGolemEntity golem && golem.slamTicks() > 0
                || entity instanceof com.ourmagic.entity.SpellwardenEntity warden && warden.castingTicks() != 0
                || entity instanceof com.ourmagic.entity.ArcaneRangerEntity && entity.isUsingItem()
                || entity instanceof com.ourmagic.entity.RunicSentinelEntity && entity.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST))
            intensity = 1F;
        getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(mask)),
                15728880, OverlayTexture.NO_OVERLAY, intensity, intensity, intensity, 1F);
    }
}
