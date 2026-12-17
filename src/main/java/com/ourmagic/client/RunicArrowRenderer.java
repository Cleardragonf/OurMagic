package com.ourmagic.client;
import com.ourmagic.runic.RunicArrowEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
public final class RunicArrowRenderer extends ArrowRenderer<RunicArrowEntity> {
    private static final ResourceLocation TEXTURE=new ResourceLocation("minecraft","textures/entity/projectiles/arrow.png");
    public RunicArrowRenderer(EntityRendererProvider.Context context){super(context);}
    @Override public ResourceLocation getTextureLocation(RunicArrowEntity arrow){return TEXTURE;}
}
