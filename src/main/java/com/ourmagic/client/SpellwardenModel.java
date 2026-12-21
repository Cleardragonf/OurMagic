package com.ourmagic.client;

import com.ourmagic.entity.SpellwardenEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

public final class SpellwardenModel extends HumanoidModel<SpellwardenEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation("ourmagic", "spellwarden"), "main");
    public SpellwardenModel(ModelPart root) { super(root); }
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        PartDefinition root = mesh.getRoot();
        root.getChild("head").addOrReplaceChild("hood", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.45F)), PartPose.ZERO);
        root.getChild("body").addOrReplaceChild("robe", CubeListBuilder.create().texOffs(16, 16)
                .addBox(-4, 0, -2, 8, 12, 4, new CubeDeformation(0.3F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }
    @Override public void setupAnim(SpellwardenEntity entity, float swing, float amount, float age, float yaw, float pitch) {
        super.setupAnim(entity, swing, amount, age, yaw, pitch);
        if (entity.castingTicks() < 0) {
            float progress = Math.min(1F, -entity.castingTicks() / 8F);
            rightArm.xRot = -1.05F * progress;
            leftArm.xRot = -1.05F * progress;
            rightArm.zRot = 0.55F * progress;
            leftArm.zRot = -0.55F * progress;
        } else if (entity.castingTicks() > 0) {
            float progress = Math.min(1F, entity.castingTicks() / 8F);
            // Evoker-inspired raised, outward arms with a subtle casting pulse.
            float pulse = net.minecraft.util.Mth.cos(age * 0.6662F) * 0.25F;
            rightArm.xRot = pulse * progress;
            leftArm.xRot = pulse * progress;
            rightArm.yRot = 0;
            leftArm.yRot = 0;
            rightArm.zRot = 2.3561945F * progress;
            leftArm.zRot = -2.3561945F * progress;
        }
    }
}
