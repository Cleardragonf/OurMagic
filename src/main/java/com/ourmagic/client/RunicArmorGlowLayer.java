package com.ourmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ourmagic.OurMagic;
import com.ourmagic.registry.ModItems;
import com.ourmagic.runic.RunicAssembly;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class RunicArmorGlowLayer<T extends LivingEntity,M extends HumanoidModel<T>> extends RenderLayer<T,M> {
    public RunicArmorGlowLayer(RenderLayerParent<T,M> parent) {super(parent);}
    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for(String skin:event.getSkins()) attach(event.getSkin(skin));
        for(var type:net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE){
            attachEntity(event,type);
        }
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    private static void attachEntity(EntityRenderersEvent.AddLayers event,net.minecraft.world.entity.EntityType<?> type){
        // Forge 1.20.1 exposes getRenderer, not a renderer-key enumeration.
        // The generic return is erased to EntityRenderer; filter before adding a living layer.
        try {
            net.minecraft.client.renderer.entity.EntityRenderer<?> renderer=event.getRenderer((net.minecraft.world.entity.EntityType)type);
            if(renderer instanceof LivingEntityRenderer<?,?> living)attach(living);
        } catch(ClassCastException ignored){ /* Non-living renderer. */ }
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    private static void attach(LivingEntityRenderer<?,?> renderer) {
        if(renderer!=null && renderer.getModel() instanceof HumanoidModel)
            ((LivingEntityRenderer)renderer).addLayer(new RunicArmorGlowLayer(renderer));
    }
    @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,T entity,
            float limbSwing,float limbAmount,float partialTick,float age,float yaw,float pitch) {
        if(entity.isInvisible()) return;
        for(EquipmentSlot slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}) {
            RunicAssembly kind=switch(slot) {
                case HEAD -> RunicAssembly.HELMET;
                case CHEST -> RunicAssembly.CHESTPLATE;
                case LEGS -> RunicAssembly.LEGGINGS;
                case FEET -> RunicAssembly.BOOTS;
                default -> throw new IllegalStateException();
            };
            var stack=entity.getItemBySlot(slot);
            if(!stack.is(ModItems.RUNIC_EQUIPMENT.get(kind).get())||!kind.valid(stack)) continue;
            var model=(RunicWornArmorModel)RunicWornArmorModel.forStack(kind,stack,getParentModel());
            model.renderGlow(pose,buffers.getBuffer(RunicIllumination.armorLayer()),entity.level().getGameTime());
            AsuranArmorWriting.render(kind,stack,model,pose,buffers,light);
        }
    }
}
