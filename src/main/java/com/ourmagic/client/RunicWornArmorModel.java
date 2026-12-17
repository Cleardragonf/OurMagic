package com.ourmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.ourmagic.runic.RunicAssembly;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Each plate follows its own vanilla animated limb, with independent material tint. */
public final class RunicWornArmorModel extends HumanoidModel<LivingEntity> {
    private record Region(String slot, String limb, ModelPart[] geometry) {}
    private static final Map<RunicAssembly, RunicWornArmorModel> MODELS = new EnumMap<>(RunicAssembly.class);
    private final RunicAssembly kind;
    private final List<Region> regions = new ArrayList<>();
    private int[] colors;
    private int[] materials;

    private RunicWornArmorModel(RunicAssembly kind) {
        super(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0), 64, 64).bakeRoot());
        this.kind = kind;
        switch (kind) {
            case HELMET -> {
                box("shell","head",-4.6f,-8.6f,-4.6f,9.2f,5.8f,9.2f);
                box("shell","head",-4.6f,-2.8f,-4.6f,1.0f,2.9f,9.2f);
                box("shell","head",3.6f,-2.8f,-4.6f,1.0f,2.9f,9.2f);
                box("visor","head",-3.7f,-4.0f,-5.0f,7.4f,1.4f,0.6f);
                box("neck","head",-3.6f,-2.8f,3.9f,7.2f,3.5f,1.0f);
                box("fastener","head",4.5f,-2.5f,-1,0.5f,1,2);
                box("channel","head",-0.45f,-8.8f,-4.7f,0.9f,0.35f,9.4f);
                box("focus","head",-0.9f,-6.8f,-5.2f,1.8f,1.8f,0.7f);
                box("lining","head",-3.6f,-0.5f,-4.4f,7.2f,0.8f,0.8f);
                box("padding","head",-4.7f,-1.6f,-2,0.5f,1.6f,4);
                box("padding","head",4.2f,-1.6f,-2,0.5f,1.6f,4);
                box("strap","head",-3.6f,-1.0f,-4.8f,7.2f,0.6f,0.4f);
            }
            case CHESTPLATE -> {
                box("front","body",-4.5f,0,-3.0f,9,11,1);
                box("back","body",-4.5f,0,2,9,11,1);
                box("lining","body",-4.35f,10,-2.7f,8.7f,2,5.4f);
                box("padding","body",-4.8f,2,-2.3f,0.7f,8,4.6f);
                box("padding","body",4.1f,2,-2.3f,0.7f,8,4.6f);
                box("strap","body",-4.6f,9,-3.3f,9.2f,1,0.5f);
                arms("left","left_arm",-1);
                arms("right","right_arm",-3);
                box("reinforcement","body",-3.8f,7,-3.6f,7.6f,1.5f,0.7f);
                box("fastener","body",2.4f,5,-3.6f,1.2f,1.2f,0.7f);
                box("channel","body",-0.4f,1,-3.5f,0.8f,6,0.6f);
                box("focus","body",-1,2,-3.9f,2,2,0.9f);
            }
            case LEGGINGS -> {
                box("waist","body",-4.35f,9.4f,-2.45f,8.7f,2.5f,4.9f);
                box("fastener","body",2.3f,10,-2.8f,1,1,0.5f);
                box("channel","body",-0.35f,9.3f,-2.8f,0.7f,2.6f,0.5f);
                box("focus","body",-0.9f,9.8f,-3.1f,1.8f,1.6f,0.6f);
                box("strap","body",-4.4f,11,-2.75f,8.8f,0.7f,0.4f);
                legs("left","left_leg"); legs("right","right_leg");
            }
            case BOOTS -> {
                boots("left","left_leg"); boots("right","right_leg");
                box("channel","left_leg",-0.35f,7.2f,-3.0f,0.7f,3,0.5f);
                box("focus","right_leg",-0.85f,7.3f,-3.1f,1.7f,1.7f,0.6f);
            }
            default -> throw new IllegalArgumentException("Not armor: " + kind);
        }
    }

    private void arms(String side, String limb, float x) {
        box(side+"_shoulder",limb,x-0.8f,-2.6f,-3,5.6f,4,6);
        box(side+"_arm",limb,x-0.5f,1.4f,-2.55f,5,5.2f,5.1f);
        box(side+"_elbow",limb,x-0.65f,6.5f,-2.65f,5.3f,2,5.3f);
    }
    private void legs(String side,String limb) {
        box(side+"_thigh",limb,-2.35f,0,-2.35f,4.7f,4.7f,4.7f);
        box(side+"_knee",limb,-1.8f,4.4f,-2.8f,3.6f,2.1f,0.8f);
        box(side+"_shin",limb,-2.3f,6,-2.35f,4.6f,3.8f,4.7f);
        box("lining",limb,-2.3f,4.7f,1.9f,4.6f,1.4f,0.5f);
        box("padding",limb,-2.55f,4.8f,-1.7f,0.4f,1.4f,3.4f);
    }
    private void boots(String side,String limb) {
        box(side+"_shell",limb,-2.6f,8,-2.7f,5.2f,4.4f,5.4f);
        box(side+"_toe",limb,-2.5f,10,-3.5f,5,2.3f,1.1f);
        box(side+"_heel",limb,-2.4f,10,2.4f,4.8f,2.3f,0.9f);
        box(side+"_ankle",limb,-2.7f,7.4f,-2.6f,5.4f,1.2f,5.2f);
        box("lining",limb,-2.25f,7,-2.25f,4.5f,0.8f,4.5f);
        box("padding",limb,-2.8f,8,-1.6f,0.4f,1.5f,3.2f);
        box("strap",limb,-2.65f,9,-3.0f,5.3f,0.65f,0.5f);
    }

    private void box(String slot, String limb, float x,float y,float z,float w,float h,float d) {
        ModelPart[] variants = new ModelPart[26];
        for(int i=0;i<variants.length;i++) {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("plate", CubeListBuilder.create()
                .texOffs((i%8)*64,(i/8)*64).addBox(x,y,z,w,h,d), PartPose.ZERO);
            variants[i]=LayerDefinition.create(mesh,512,512).bakeRoot().getChild("plate");
        }
        regions.add(new Region(slot,limb,variants));
    }

    public static HumanoidModel<?> forStack(RunicAssembly kind, ItemStack stack, HumanoidModel<?> original) {
        RunicWornArmorModel model = MODELS.computeIfAbsent(kind, RunicWornArmorModel::new);
        model.head.copyFrom(original.head);
        model.body.copyFrom(original.body);
        model.leftArm.copyFrom(original.leftArm);
        model.rightArm.copyFrom(original.rightArm);
        model.leftLeg.copyFrom(original.leftLeg);
        model.rightLeg.copyFrom(original.rightLeg);
        model.young = original.young;
        model.colors = new int[model.regions.size()];
        model.materials = new int[model.regions.size()];
        Map<String,Integer> palette = new HashMap<>();
        Map<String,Integer> surfaces = new HashMap<>();
        for (int i=0;i<model.regions.size();i++) {
            String name=model.regions.get(i).slot();
            model.colors[i]=palette.computeIfAbsent(name,n->RunicItemColors.colorForSlot(kind,stack,n,-1));
            model.materials[i]=surfaces.computeIfAbsent(name,n->RunicItemColors.materialIndex(kind,stack,n));
        }
        return model;
    }

    private ModelPart limb(String name) {
        return switch(name) {
            case "head" -> head;
            case "body" -> body;
            case "left_arm" -> leftArm;
            case "right_arm" -> rightArm;
            case "left_leg" -> leftLeg;
            case "right_leg" -> rightLeg;
            default -> throw new IllegalArgumentException(name);
        };
    }

    @Override public void renderToBuffer(PoseStack pose,VertexConsumer vertices,int light,int overlay,
            float red,float green,float blue,float alpha) {
        renderRegions(pose,vertices,light,overlay,red,green,blue,alpha,false,0);
    }

    public void renderGlow(PoseStack pose,VertexConsumer vertices,long ticks) {
        renderRegions(pose,vertices,RunicIllumination.FULL_BRIGHT,
            net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,1,1,1,1,true,ticks);
    }

    private void renderRegions(PoseStack pose,VertexConsumer vertices,int light,int overlay,
            float red,float green,float blue,float alpha,boolean glow,long ticks) {
        if (colors == null) return;
        for (int i=0;i<regions.size();i++) {
            int color=colors[i];
            if(color<0 || (glow&&!RunicIllumination.luminous(materials[i]))) continue; // optional absent fabrics are not geometry
            Region region=regions.get(i);
            pose.pushPose();
            if (young) {
                if (region.limb().equals("head")) { pose.scale(0.75f,0.75f,0.75f); pose.translate(0,1,0); }
                else { pose.scale(0.5f,0.5f,0.5f); pose.translate(0,1.5f,0); }
            }
            limb(region.limb()).translateAndRotate(pose);
            if(glow) {
                pose.scale(1.0008f,1.0008f,1.0008f);
                region.geometry()[materials[i]].render(pose,vertices,light,overlay,1,1,1,
                    alpha*RunicIllumination.intensity(materials[i],ticks));
            } else {
                region.geometry()[materials[i]].render(pose,vertices,light,overlay,
                    red*((color>>16)&255)/255f,green*((color>>8)&255)/255f,blue*(color&255)/255f,alpha);
            }
            pose.popPose();
        }
    }
}
