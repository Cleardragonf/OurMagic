package com.ourmagic.client;

import com.ourmagic.OurMagic;
import com.ourmagic.runic.AsuraConstructionGuide;
import com.ourmagic.registry.ModBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Local, temporary textured hologram and diagnostic wireframe guide. No packets or world writes. */
@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID,value=Dist.CLIENT)
public final class AsuraGuideOverlay {
    private static Level world;
    private static BlockPos anchor;
    private static AsuraConstructionGuide.Kind kind;
    private static int tier=1;
    private static Direction guideFacing;
    private static long until;
    private static List<AsuraConstructionGuide.Cell> cells=List.of();
    public static void activate(BlockPos pos,AsuraConstructionGuide.Kind next,boolean cycle,Direction facing){
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null)return;
        boolean same=world==mc.level&&pos.equals(anchor)&&next==kind&&mc.level.getGameTime()<until;
        if(same&&!cycle){cells=List.of();until=0;mc.player.displayClientMessage(Component.literal("Construction guide hidden"),true);return;}
        tier=same&&cycle&&(next==AsuraConstructionGuide.Kind.PEDESTAL||next==AsuraConstructionGuide.Kind.CRUCIBLE)?tier%3+1:1;
        if(!same)guideFacing=facing;
        world=mc.level;anchor=pos.immutable();kind=next;until=world.getGameTime()+1200;
        cells=AsuraConstructionGuide.blueprint(world,anchor,kind,tier,guideFacing);
        mc.player.displayClientMessage(Component.literal(next+" guide"+(next==AsuraConstructionGuide.Kind.PEDESTAL?" tier "+tier+" | Sneak-click to cycle":"")+" | Textured ghost missing, red obstruction, green placed | Click again to hide"),false);
        if(next==AsuraConstructionGuide.Kind.CRUCIBLE)mc.player.displayClientMessage(Component.literal("Crucible: sneak-click to cycle 2x2x1 / 4x4x3 / 8x8x8 interior presets. First preset follows an existing valid chamber. Face the desired interior when opening."),false);
        if(next==AsuraConstructionGuide.Kind.ENGRAVER)mc.player.displayClientMessage(Component.literal("Example library: inward-facing Arcane Bookshelves, at least four books, enclosed room"),false);
        if(next==AsuraConstructionGuide.Kind.ALTAR)mc.player.displayClientMessage(Component.literal("Example forge: add casting stations and mana supply separately"),false);
    }
    @SubscribeEvent
    public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||cells.isEmpty())return;
        var mc=Minecraft.getInstance();
        if(mc.level!=world||mc.player==null||world.getGameTime()>=until||mc.player.distanceToSqr(anchor.getX()+.5,anchor.getY()+.5,anchor.getZ()+.5)>64*64){cells=List.of();return;}
        var camera=event.getCamera().getPosition();
        PoseStack pose=event.getPoseStack();pose.pushPose();pose.translate(-camera.x,-camera.y,-camera.z);
        var buffers=mc.renderBuffers().bufferSource();
        // A single block-atlas translucent entity layer accepts explicit RGBA on every baked quad.
        // Do not use renderSingleBlock: its normal render layers render opaque blocks.
        var ghostLayer=RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS);
        var ghosts=new ArrayList<AsuraConstructionGuide.Cell>();
        var outlines=new ArrayList<Outline>();
        for(var cell:cells){
            var p=cell.pos();if(!world.hasChunkAt(p)||world.isOutsideBuildHeight(p))continue;
            var state=world.getBlockState(p);
            boolean good=switch(cell.role()){
                case EXACT->state.is(cell.block());
                case SOLID->net.minecraft.world.level.block.Block.isShapeFullBlock(state.getCollisionShape(world,p));
                case SHELF->world.getBlockEntity(p) instanceof com.ourmagic.block.entity.ArcaneBookshelfEntity;
                case CLEAR->state.isAir();
                case FORGE_FLOOR->state.is(ModBlocks.RUNIC_FORGE_BRICKS.get())||state.is(ModBlocks.ARCANE_HEATING_CORE.get());
                case FORGE_WALL->state.is(ModBlocks.RUNIC_FORGE_BRICKS.get())||state.is(ModBlocks.RUNIC_GLASS.get())||state.is(ModBlocks.CRUCIBLE_DRAIN.get())||state.is(ModBlocks.ARCANE_HEATING_CORE.get())||state.is(ModBlocks.RUNIC_STABILIZER.get());
            };
            if(cell.role()==AsuraConstructionGuide.Role.CLEAR&&good)continue;
            boolean blocked=!good&&!state.isAir();
            float r=good?.25f:blocked?1f:.68f,g=good?.85f:blocked?.2f:.38f,b=good?.45f:blocked?.2f:1f;
            if(!good&&!blocked&&cell.role()!=AsuraConstructionGuide.Role.CLEAR)ghosts.add(cell);
            outlines.add(new Outline(p,r,g,b,good?.28f:blocked?.95f:.45f));
        }
        // Draw farthest first for predictable transparent overlap, with one buffer per pass.
        ghosts.sort(Comparator.comparingDouble((AsuraConstructionGuide.Cell c)->-camera.distanceToSqr(c.pos().getX()+.5,c.pos().getY()+.5,c.pos().getZ()+.5)));
        var ghostConsumer=buffers.getBuffer(ghostLayer);
        for(var cell:ghosts){
            pose.pushPose();
            pose.translate(cell.pos().getX(),cell.pos().getY(),cell.pos().getZ());
            drawGhost(mc,pose,ghostConsumer,cell);
            pose.popPose();
        }
        buffers.endBatch(ghostLayer);
        var consumer=buffers.getBuffer(RenderType.lines());
        for(var line:outlines)LevelRenderer.renderLineBox(pose,consumer,new AABB(line.pos()).inflate(.002),line.r(),line.g(),line.b(),line.a());
        buffers.endBatch(RenderType.lines());pose.popPose();
    }
    private record Outline(BlockPos pos,float r,float g,float b,float a){}
    private static void drawGhost(Minecraft mc,PoseStack pose,VertexConsumer consumer,AsuraConstructionGuide.Cell cell){
        var state=cell.block().defaultBlockState();
        var model=mc.getBlockRenderer().getBlockModel(state);
        var random=RandomSource.create(state.getSeed(cell.pos()));
        // Include both directional and unculled geometry. Reset seed per face as in vanilla.
        for(Direction side:Direction.values()){
            random.setSeed(state.getSeed(cell.pos()));
            drawQuads(mc,pose,consumer,state,cell.pos(),model.getQuads(state,side,random,ModelData.EMPTY,null));
        }
        random.setSeed(state.getSeed(cell.pos()));
        drawQuads(mc,pose,consumer,state,cell.pos(),model.getQuads(state,null,random,ModelData.EMPTY,null));
    }
    private static void drawQuads(Minecraft mc,PoseStack pose,VertexConsumer consumer,
            net.minecraft.world.level.block.state.BlockState state,BlockPos pos,
            List<net.minecraft.client.renderer.block.model.BakedQuad> quads){
        for(var quad:quads){
            int color=quad.isTinted()?mc.getBlockColors().getColor(state,world,pos,quad.getTintIndex()):0xffffff;
            float shade=quad.isShade()?world.getShade(quad.getDirection(),true):1f;
            float r=((color>>16)&255)/255f*shade,g=((color>>8)&255)/255f*shade,b=(color&255)/255f*shade;
            // Forge's alpha-aware bulk writer retains the real baked geometry and atlas UVs.
            consumer.putBulkData(pose.last(),quad,new float[]{1,1,1,1},r,g,b,.48f,
                new int[]{LightTexture.FULL_BRIGHT,LightTexture.FULL_BRIGHT,LightTexture.FULL_BRIGHT,LightTexture.FULL_BRIGHT},
                OverlayTexture.NO_OVERLAY,false);
        }
    }
}
