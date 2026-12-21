package com.ourmagic.client;

import com.ourmagic.entity.CorruptedGolemEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class CorruptedGolemModel extends HierarchicalModel<CorruptedGolemEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation("ourmagic", "corrupted_golem"), "main");
    private final ModelPart root, head, rightArm, leftArm, rightLeg, leftLeg;
    public CorruptedGolemModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        rightArm = root.getChild("right_arm");
        leftArm = root.getChild("left_arm");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
    }
    @Override public ModelPart root() { return root; }
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-9,-15,-5,18,18,10), PartPose.offset(0,0,0));
        body.addOrReplaceChild("core", CubeListBuilder.create().texOffs(0, 30)
                .addBox(-3,-10,-7,6,6,3), PartPose.ZERO);
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-5,-9,-4,10,9,8), PartPose.offset(0,-15,0));
        for (int side : new int[]{-1,1}) {
            String name = side < 0 ? "right" : "left";
            root.addOrReplaceChild(name+"_arm", CubeListBuilder.create().texOffs(0, 0)
                    .addBox(-4,-3,-4,8,9,8).texOffs(0, 0).addBox(-3,6,-3,6,15,6),
                    PartPose.offset(side*13,-10,0));
            root.addOrReplaceChild(name+"_leg", CubeListBuilder.create().texOffs(0, 0)
                    .addBox(-4,0,-4,8,21,8), PartPose.offset(side*5,3,0));
        }
        return LayerDefinition.create(mesh,64,64);
    }
    @Override public void setupAnim(CorruptedGolemEntity entity,float swing,float amount,float age,float yaw,float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = yaw * Mth.DEG_TO_RAD;
        head.xRot = pitch * Mth.DEG_TO_RAD;
        float stride = -1.5F * Mth.triangleWave(swing, 13F) * amount;
        rightLeg.xRot = stride;
        leftLeg.xRot = -stride;
        rightArm.xRot = (-0.2F + 1.5F * Mth.triangleWave(swing, 13F)) * amount;
        leftArm.xRot = (-0.2F - 1.5F * Mth.triangleWave(swing, 13F)) * amount;
        int slam = entity.slamTicks();
        if (slam > 0) {
            float pose = slam > 6 ? -2.6F * (16-slam)/10F : -2.6F * slam/6F;
            rightArm.xRot = pose;
            leftArm.xRot = pose;
        }
    }
}
