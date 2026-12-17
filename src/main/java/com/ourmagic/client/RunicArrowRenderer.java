package com.ourmagic.client;
import com.ourmagic.runic.RunicArrowEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.util.Mth;
public final class RunicArrowRenderer extends EntityRenderer<RunicArrowEntity> {
    private final ItemRenderer items;
    public RunicArrowRenderer(EntityRendererProvider.Context context){super(context);items=context.getItemRenderer();}
    @Override public ResourceLocation getTextureLocation(RunicArrowEntity arrow){return net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS;}
    @Override public void render(RunicArrowEntity arrow,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        var stack=arrow.visualStack();
        if(!stack.isEmpty()){
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partial,arrow.yRotO,arrow.getYRot())-90));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial,arrow.xRotO,arrow.getXRot())));
            pose.mulPose(Axis.ZP.rotationDegrees(-90));
            pose.scale(0.9f,0.9f,0.9f);
            items.renderStatic(stack,ItemDisplayContext.NONE,light,OverlayTexture.NO_OVERLAY,pose,buffers,arrow.level(),arrow.getId());
            pose.popPose();
        }
        super.render(arrow,yaw,partial,pose,buffers,light);
    }
}
