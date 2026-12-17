package com.ourmagic.client;

import com.mojang.math.Axis;
import com.ourmagic.registry.ModBlocks;
import com.ourmagic.block.entity.MagicBatteryBlockEntity;
import com.ourmagic.storage.QuantumStorageNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;
import java.util.function.Consumer;

final class GuideMultiblockPreview {
    private static final ResourceLocation BATTERY=new ResourceLocation("ourmagic","textures/block/magic_battery.png");
    private record Part(BlockPos pos,BlockState state){}
    private final boolean battery;
    private float yaw=35,pitch=25,zoom=1;
    private int layer=-1,size=2,x,y;
    private boolean visible,dragging;
    GuideMultiblockPreview(boolean battery){this.battery=battery;}
    void beginFrame(){visible=false;}
    private List<Part> parts(){
        List<Part> parts=new ArrayList<>();
        if(battery){
            int height=size==1?1:size;
            for(int dy=0;dy<height;dy++)for(int dz=0;dz<size;dz++)for(int dx=0;dx<size;dx++)
                parts.add(new Part(new BlockPos(dx,dy,dz),ModBlocks.MAGIC_BATTERY.get().defaultBlockState()));
        }else{
            parts.add(new Part(BlockPos.ZERO,ModBlocks.QUANTUM_STORAGE_CORE.get().defaultBlockState()));
            for(int dy=0;dy<2;dy++)for(int dx:new int[]{-1,1})
                parts.add(new Part(new BlockPos(dx,dy,0),ModBlocks.CRYSTAL_DRIVE_BAY.get().defaultBlockState()));
        }
        return parts;
    }
    private int layers(){return battery?size:2;}
    int render(GuiGraphics g,Font font,int x,int y,int mx,int my,float scale,Consumer<List<Component>> tooltip){
        this.x=x;this.y=y;visible=true;
        List<Part> all=parts();
        List<Part> shown=all.stream().filter(p->layer<0||p.pos.getY()==layer).toList();
        g.fill(x,y,x+212,y+104,0xFF241A30);
        ArcaneUi.border(g,x,y,212,104,0xFF9D83B1);
        g.enableScissor((int)(x*scale),(int)((y+1)*scale),(int)((x+212)*scale),(int)((y+103)*scale));
        var pose=g.pose();g.flush();pose.pushPose();
        try{
            pose.translate(x+106,y+52,180);
            float unit=(battery?Math.min(39,54f/size):26)*zoom;
            pose.scale(unit,-unit,unit);
            pose.mulPose(Axis.XP.rotationDegrees(pitch));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.translate(battery?-size/2f:-.5f,layer<0?-(battery?size:2)/2f:-layer-.5f,battery?-size/2f:-.5f);
            var buffers=Minecraft.getInstance().renderBuffers().bufferSource();
            if(battery){
                Set<Long> members=new HashSet<>();for(Part part:shown)members.add(part.pos.asLong());
                MultiblockCuboidRenderer.renderMembers(members,BlockPos.ZERO,BATTERY,pose,buffers,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,1,1,1);
            }else{
                for(Part part:shown){
                    pose.pushPose();pose.translate(part.pos.getX(),part.pos.getY(),part.pos.getZ());
                    Minecraft.getInstance().getBlockRenderer().renderSingleBlock(part.state,pose,buffers,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
                    pose.popPose();
                }
            }
            buffers.endBatch();
        }finally{pose.popPose();g.disableScissor();}
        String title=battery?size+" x "+size+" x "+size+" ("+all.size()+" blocks)":"Core + 4 Drive Bays";
        g.drawCenteredString(font,title,x+106,y+5,0xFFFFD66B);
        button(g,font,x,y+107,64,battery?"Size: "+size:"Reset");
        button(g,font,x+68,y+107,76,layer<0?"All layers":"Layer "+(layer+1));
        button(g,font,x+148,y+107,64,"Reset view");
        g.drawCenteredString(font,"Drag to rotate / Scroll to zoom",x+106,y+130,0xFF4A3652);
        g.drawCenteredString(font,battery?all.size()+" Batteries / "+(all.size()*500000L)+" ME per type":"1 Core / 4 Bays / Install Crystal Drives",x+106,y+142,0xFF4A3652);
        if(mx>=x&&mx<x+212&&my>=y&&my<y+104){
            // Identify nearest projected member, rather than treating item icons as blocks.
            var matrix=new org.joml.Matrix4f().translate(x+106,y+52,180)
                .scale((battery?Math.min(39,54f/size):26)*zoom,-(battery?Math.min(39,54f/size):26)*zoom,(battery?Math.min(39,54f/size):26)*zoom)
                .rotateX((float)Math.toRadians(pitch)).rotateY((float)Math.toRadians(yaw))
                .translate(battery?-size/2f:-.5f,layer<0?-(battery?size:2)/2f:-layer-.5f,battery?-size/2f:-.5f);
            Part nearest=null;float best=Float.MAX_VALUE;
            for(Part part:shown){
                var point=matrix.transformPosition(new org.joml.Vector3f(part.pos.getX()+.5f,part.pos.getY()+.5f,part.pos.getZ()+.5f));
                float d=(point.x-mx)*(point.x-mx)+(point.y-my)*(point.y-my);
                if(d<best){best=d;nearest=part;}
            }
            if(nearest!=null&&best<625)tooltip.accept(List.of(nearest.state.getBlock().getName(),Component.literal("Layer "+(nearest.pos.getY()+1))));
        }
        return y+154;
    }
    private static void button(GuiGraphics g,Font f,int x,int y,int w,String label){
        g.fill(x,y,x+w,y+18,0xFF53445F);ArcaneUi.border(g,x,y,w,18,0xFF9D83B1);
        g.drawCenteredString(f,label,x+w/2,y+5,0xFFEBD6FF);
    }
    private boolean inside(double mx,double my){return visible&&mx>=x&&mx<x+212&&my>=y&&my<y+104;}
    boolean click(double mx,double my,int button){
        if(button!=0||!visible)return false;
        if(inside(mx,my)){dragging=true;return true;}
        if(mx<x||mx>=x+212||my<y+107||my>=y+125)return false;
        if(mx<x+64){if(battery){size=size%4+1;layer=-1;}else reset();}
        else if(mx>=x+68&&mx<x+144){layer++;if(layer>=layers())layer=-1;}
        else if(mx>=x+148)reset();
        return true;
    }
    boolean drag(double dx,double dy){if(!visible||!dragging)return false;yaw+=dx*1.4f;pitch=Math.max(-80,Math.min(80,pitch+(float)dy));return true;}
    boolean release(){boolean was=dragging;dragging=false;return was;}
    boolean scroll(double mx,double my,double delta){if(!inside(mx,my))return false;zoom=Math.max(.55f,Math.min(1.5f,zoom+(float)delta*.12f));return true;}
    private void reset(){yaw=35;pitch=25;zoom=1;layer=-1;}
}
