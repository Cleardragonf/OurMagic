package com.ourmagic.client;

import com.ourmagic.OurMagic;
import com.ourmagic.item.WandItem;
import com.ourmagic.item.StaffItem;
import com.ourmagic.magic.creation.CreationSpell;
import com.ourmagic.magic.creation.CreationGeometry;
import com.ourmagic.wand.WandData;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.List;

/** Client-only preview; never modifies blocks or authorizes a cast. */
@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID,value=Dist.CLIENT)
public final class CreationWorldPreview {
    private CreationWorldPreview() {}
    private static Preview preview;
    private record Preview(CreationSpell spell,int cells,int candidates,int blocked,int materials,boolean insufficient) {}
    @SubscribeEvent public static void renderWorld(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS)return;
        preview=null;
        Minecraft mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null||mc.screen!=null||mc.options.hideGui||mc.player.isSpectator()||ClientScryData.active())return;
        ItemStack tool=mc.player.getMainHandItem();
        if(!(tool.getItem() instanceof WandItem))tool=mc.player.getOffhandItem();
        if(!(tool.getItem() instanceof WandItem))return;
        if(tool.getItem() instanceof StaffItem&&(tool!=mc.player.getMainHandItem()||!mc.player.getOffhandItem().isEmpty()))return;
        CreationSpell spell=CreationSpell.parse(WandData.read(tool).activeSpell());
        if(spell==null)return;
        List<BlockPos> cells=CreationGeometry.target(mc.player,spell,event.getPartialTick());
        if(cells.isEmpty()){preview=new Preview(spell,0,0,0,0,false);return;}
        boolean dig=spell.operation().equals("dig");
        int materials=0;
        if(!dig&&spell.source().equals("inventory")&&!mc.player.getAbilities().instabuild)
            for(int i=0;i<mc.player.getInventory().getContainerSize();i++){
                ItemStack stack=mc.player.getInventory().getItem(i);
                if(stack.is(com.ourmagic.magic.creation.CreationBlocks.materialItem(spell.block())))materials+=stack.getCount();
            }
        boolean fluidDig=dig&&spell.block()!=null&&com.ourmagic.magic.creation.CreationBlocks.liquid(spell.block());
        if(fluidDig&&!mc.player.getAbilities().instabuild)
            for(int i=0;i<mc.player.getInventory().getContainerSize();i++){
                ItemStack stack=mc.player.getInventory().getItem(i);
                if(stack.is(net.minecraft.world.item.Items.BUCKET))materials+=stack.getCount();
            }
        boolean checkMaterials=(fluidDig||!dig&&spell.source().equals("inventory"))&&!mc.player.getAbilities().instabuild;
        int candidates=0,blocked=0;
        PoseStack pose=event.getPoseStack();
        Vec3 camera=event.getCamera().getPosition();
        var buffers=mc.renderBuffers().bufferSource();
        var lines=buffers.getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-camera.x,-camera.y,-camera.z);
        try {
            for(BlockPos pos:cells){
                boolean invalid=!mc.level.hasChunkAt(pos)||mc.level.isOutsideBuildHeight(pos)||!mc.level.getWorldBorder().isWithinBounds(pos);
                if(!invalid){
                    var state=mc.level.getBlockState(pos);
                    invalid=dig?(state.isAir()||spell.block()!=null&&!state.is(spell.block())||!com.ourmagic.magic.creation.CreationBlocks.safeEntity(state)||state.getDestroySpeed(mc.level,pos)<0||com.ourmagic.magic.creation.CreationBlocks.liquid(state.getBlock())&&!com.ourmagic.magic.creation.CreationBlocks.sourceLiquid(state)||!com.ourmagic.magic.creation.CreationBlocks.liquid(state.getBlock())&&state.requiresCorrectToolForDrops()&&!mc.player.getAbilities().instabuild&&com.ourmagic.magic.creation.CreationBlocks.harvestTool(mc.player,state).isEmpty()):!state.isAir()||!com.ourmagic.magic.creation.CreationBlocks.safeEntity(spell.block().defaultBlockState())||!mc.level.getEntities(null,new net.minecraft.world.phys.AABB(pos)).isEmpty();
                }
                if(invalid)blocked++;else candidates++;
                boolean warning=invalid||checkMaterials&&candidates>materials;
                float r=warning?1F:dig?1F:.25F,g=warning?.72F:dig?.23F:1F,b=warning?.12F:dig?.22F:.48F;
                double x=pos.getX(),y=pos.getY(),z=pos.getZ(),e=.003;
                LevelRenderer.renderLineBox(pose,lines,x-e,y-e,z-e,x+1+e,y+1+e,z+1+e,r,g,b,.88F);
            }
            buffers.endBatch(RenderType.lines());
        } finally {pose.popPose();}
        preview=new Preview(spell,cells.size(),candidates,blocked,materials,checkMaterials&&materials<candidates);
    }
    @SubscribeEvent public static void renderHud(RenderGuiOverlayEvent.Post event){
        if(event.getOverlay()!=VanillaGuiOverlay.CROSSHAIR.type())return;
        Minecraft mc=Minecraft.getInstance();
        Preview p=preview;
        if(p==null||mc.player==null||mc.screen!=null||mc.options.hideGui)return;
        var g=event.getGuiGraphics();
        int x=mc.getWindow().getGuiScaledWidth()/2,y=mc.getWindow().getGuiScaledHeight()/2+18;
        if(p.cells()==0){g.drawCenteredString(mc.font,"Creation: aim at a block within 24 blocks",x,y,0xFFFFC56B);return;}
        int seconds=(p.cells()*Math.max(1,20/p.spell().speed())+19)/20;
        g.drawCenteredString(mc.font,p.cells()+" cells | "+seconds+"s | up to "+p.candidates()*p.spell().manaCost()+" mana",x,y,0xFFE9D9FF);
        String warning=p.insufficient()?"Materials: "+p.materials()+"/"+p.candidates():p.blocked()>0?p.blocked()+" cells blocked or skipped":"";
        if(!warning.isEmpty())g.drawCenteredString(mc.font,warning,x,y+11,0xFFFFC56B);
    }
}
