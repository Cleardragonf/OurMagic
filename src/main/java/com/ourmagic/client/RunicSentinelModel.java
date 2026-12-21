package com.ourmagic.client;

import com.ourmagic.entity.RunicSentinelEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

public final class RunicSentinelModel extends HumanoidModel<RunicSentinelEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            new ResourceLocation("ourmagic", "runic_sentinel"), "main");

    public RunicSentinelModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        PartDefinition root = mesh.getRoot();
        // Vanilla UV regions and limb pivots are retained for held-item alignment.
        root.getChild("body").addOrReplaceChild("chest_plate",
                CubeListBuilder.create().texOffs(16, 16)
                        .addBox(-4, 0, -2, 8, 8, 4, new CubeDeformation(0.3F)),
                net.minecraft.client.model.geom.PartPose.ZERO);
        for (String arm : new String[]{"right_arm", "left_arm"}) {
            float x = arm.equals("right_arm") ? -3 : -1;
            root.getChild(arm).addOrReplaceChild("pauldron",
                    CubeListBuilder.create().texOffs(40, 16)
                            .addBox(x, -2, -2, 4, 4, 4, new CubeDeformation(0.35F)),
                    net.minecraft.client.model.geom.PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(RunicSentinelEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (entity.isUsingItem() && entity.getUsedItemHand() == net.minecraft.world.InteractionHand.OFF_HAND) {
            ModelPart shieldArm = entity.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? leftArm : rightArm;
            float blend = Math.min(1F, entity.getTicksUsingItem() / 5F);
            shieldArm.xRot = net.minecraft.util.Mth.lerp(blend, shieldArm.xRot, -1.15F);
            shieldArm.yRot = net.minecraft.util.Mth.lerp(blend, shieldArm.yRot, shieldArm == leftArm ? 0.45F : -0.45F);
        }
        // Preserve vanilla attack and walk animation; only add subtle idle motion.
        if (attackTime <= 0 && limbSwingAmount < 0.05F && !entity.isUsingItem()) {
            rightArm.zRot += (float) Math.sin(ageInTicks * 0.08F) * 0.025F;
            leftArm.zRot -= (float) Math.sin(ageInTicks * 0.08F) * 0.025F;
        }
    }
}
