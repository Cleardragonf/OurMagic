package com.ourmagic.client;
import com.ourmagic.block.entity.CookingPotEntity;
import com.ourmagic.cooking.CookingHeat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.item.*;
import net.minecraftforge.registries.ForgeRegistries;
public final class CookingPotRenderer implements BlockEntityRenderer<CookingPotEntity>{
    public CookingPotRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(CookingPotEntity pot,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(pot.getLevel()==null||pot.count()==0&&pot.portions()==0)return;
        boolean heated=CookingHeat.isHeated(pot.getLevel(),pot.getBlockPos());
        double time=pot.getLevel().getGameTime()+partial;
        float y=pot.portions()>0?.34F+.035F*Math.min(4,pot.portions()):.43F;
        if(heated)y+=(float)Math.sin(time*.18)*.004F;
        int broth=0xa78a55, bits=0xd8b87b;
        if(!pot.displayMeal().isEmpty()){
            var id=ForgeRegistries.ITEMS.getKey(pot.displayMeal().getItem());
            if(id!=null)switch(id.getPath()){
                case "vegetable_soup" -> {broth=0x9b7138;bits=0x83a54b;}
                case "beef_stew" -> {broth=0x75432b;bits=0xb47a42;}
                case "chicken_soup" -> {broth=0xc29a48;bits=0xe6c78a;}
                case "fish_stew" -> {broth=0xa48c59;bits=0xd7d1a5;}
                case "forest_mushroom_soup" -> {broth=0x96714f;bits=0xd8c2a2;}
                case "potato_soup" -> {broth=0xd0b87a;bits=0xf0dca0;}
                case "basil_garden_soup" -> {broth=0x779645;bits=0xb9d16e;}
                case "rosemary_beef_stew" -> {broth=0x70402a;bits=0x668147;}
                case "mint_forest_soup" -> {broth=0x8e8c56;bits=0x66ac78;}
                case "chili_fish_stew" -> {broth=0xc16837;bits=0xdb3d2a;}
                case "garlic_chicken_soup" -> {broth=0xd3b86e;bits=0xf0e1ae;}
                case "ginger_vegetable_broth" -> {broth=0xc29a56;bits=0xa8ba69;}
            }
        }
        VertexConsumer out=buffers.getBuffer(RenderType.entitySolid(new net.minecraft.resources.ResourceLocation("ourmagic","textures/block/broth.png")));
        quad(out,pose,.251F,.251F,.749F,.749F,y,broth,light,overlay);
        for(int i=0;i<7;i++){
            float x=.29F+((i*37)%39)/100F,z=.29F+((i*23)%39)/100F;
            if(heated){
                double angle=time*.038+i*2.399963;
                float orbit=.013F+(i%3)*.005F;
                x+=(float)Math.sin(angle)*orbit;
                z+=(float)Math.cos(angle)*orbit;
            }
            quad(out,pose,x,z,x+.035F,z+.035F,y+.001F,bits,light,overlay);
        }
        if(pot.portions()==0)for(int i=0;i<3;i++){
            double angle=i*2.094+(heated?time*.025:0);
            draw(pot,pot.displayItem(i),pose,buffers,light,overlay,.5+Math.cos(angle)*.14,.5+Math.sin(angle)*.14,y+.025+(heated?Math.sin(time*.12+i)*.012:0));
        }
    }
    private void quad(VertexConsumer out,PoseStack pose,float x,float z,float x2,float z2,float y,int rgb,int light,int overlay){
        vertex(out,pose,x,y,z,0,0,rgb,light,overlay);
        vertex(out,pose,x,y,z2,0,1,rgb,light,overlay);
        vertex(out,pose,x2,y,z2,1,1,rgb,light,overlay);
        vertex(out,pose,x2,y,z,1,0,rgb,light,overlay);
    }
    private void vertex(VertexConsumer out,PoseStack pose,float x,float y,float z,float u,float v,int rgb,int light,int overlay){
        out.vertex(pose.last().pose(),x,y,z).color((rgb>>16)&255,(rgb>>8)&255,rgb&255,255).uv(u,v).overlayCoords(overlay).uv2(light).normal(pose.last().normal(),0,1,0).endVertex();
    }
    private void draw(CookingPotEntity pot,ItemStack stack,PoseStack pose,MultiBufferSource buffers,int light,int overlay,double x,double z,double y){
        if(stack.isEmpty())return;
        pose.pushPose();pose.translate(x,y,z);pose.mulPose(Axis.XP.rotationDegrees(90));pose.scale(.20F,.20F,.20F);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack,ItemDisplayContext.FIXED,light,overlay,pose,buffers,pot.getLevel(),0);pose.popPose();
    }
}
