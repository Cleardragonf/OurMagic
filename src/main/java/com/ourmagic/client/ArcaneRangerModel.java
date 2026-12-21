package com.ourmagic.client;

import com.ourmagic.entity.ArcaneRangerEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

public final class ArcaneRangerModel extends HumanoidModel<ArcaneRangerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation("ourmagic", "arcane_ranger"), "main");
    public ArcaneRangerModel(ModelPart root) { super(root); }
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        PartDefinition root = mesh.getRoot();
        root.getChild("head").addOrReplaceChild("hood", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.25F)), PartPose.ZERO);
        root.getChild("body").addOrReplaceChild("quiver", CubeListBuilder.create().texOffs(16, 16)
                .addBox(-2, -4, 0, 4, 12, 3), PartPose.offsetAndRotation(1, 4, 2, 0, 0, 0.35F));
        root.getChild("left_arm").addOrReplaceChild("shoulder", CubeListBuilder.create().texOffs(40, 16)
                .addBox(-1, -2, -2, 4, 4, 4, new CubeDeformation(0.2F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }
    @Override public void setupAnim(ArcaneRangerEntity entity, float swing, float amount, float age, float yaw, float pitch) {
        rightArmPose = ArmPose.EMPTY;
        leftArmPose = ArmPose.EMPTY;
        if (entity.isUsingItem() && entity.getUseItem().getItem() instanceof net.minecraft.world.item.BowItem) {
            if (entity.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT) rightArmPose = ArmPose.BOW_AND_ARROW;
            else leftArmPose = ArmPose.BOW_AND_ARROW;
        }
        super.setupAnim(entity, swing, amount, age, yaw, pitch);
    }
}
