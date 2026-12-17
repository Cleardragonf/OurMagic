package com.ourmagic.client;

import com.ourmagic.OurMagic;
import com.ourmagic.block.entity.MagicalChestBlockEntity;
import com.ourmagic.item.SchematicItem;
import com.ourmagic.item.WandItem;
import com.ourmagic.item.StaffItem;
import com.ourmagic.magic.utility.UtilityStructures;
import com.ourmagic.registry.ModItems;
import com.ourmagic.wand.WandData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.BitSet;

/** Same line-box rendering pipeline as CreationWorldPreview; informational only. */
@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID,value=Dist.CLIENT)
public final class UtilityWorldPreview {
    private static String hint="";
    private record Box(BlockPos min,int w,int h,int d,BitSet occupied,boolean destination){}
    private static Box selection(BlockPos a,BlockPos b){
        BlockPos min=new BlockPos(Math.min(a.getX(),b.getX()),Math.min(a.getY(),b.getY()),Math.min(a.getZ(),b.getZ()));
        return new Box(min,Math.abs(a.getX()-b.getX())+1,Math.abs(a.getY()-b.getY())+1,Math.abs(a.getZ()-b.getZ())+1,null,false);
    }
    private static ItemStack schematic(Minecraft mc){
        ItemStack off=mc.player.getOffhandItem();if(off.is(ModItems.SCHEMATIC.get()))return off;
        ItemStack result=ItemStack.EMPTY;
        for(ItemStack s:mc.player.getInventory().items)if(s.is(ModItems.SCHEMATIC.get())){if(!result.isEmpty())return ItemStack.EMPTY;result=s;}
        return result;
    }
    private static boolean valid(Box b){return b.w>0&&b.h>0&&b.d>0&&b.w<=32&&b.h<=32&&b.d<=32&&(long)b.w*b.h*b.d<=4096;}
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS)return;
        hint="";Minecraft mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null||mc.screen!=null||mc.options.hideGui||mc.player.isSpectator()||ClientScryData.active())return;
        ItemStack tool=mc.player.getMainHandItem();if(!(tool.getItem() instanceof WandItem))tool=mc.player.getOffhandItem();
        if(!(tool.getItem() instanceof WandItem)||tool.getItem() instanceof StaffItem&&(tool!=mc.player.getMainHandItem()||!mc.player.getOffhandItem().isEmpty()))return;
        String key=WandData.read(tool).activeSpell();
        if(!key.equals("copy@target")&&!key.equals("paste@target")&&!key.equals("pack@target")&&!key.equals("unpack@target"))return;
        Vec3 eye=mc.player.getEyePosition(event.getPartialTick());
        BlockHitResult hit=mc.level.clip(new ClipContext(eye,eye.add(mc.player.getViewVector(event.getPartialTick()).scale(24)),ClipContext.Block.OUTLINE,ClipContext.Fluid.ANY,mc.player));
        if(hit.getType()!=HitResult.Type.BLOCK){hint="Utility magic: aim at a block within 24 blocks";return;}
        BlockPos target=hit.getBlockPos();Box b;
        if(key.startsWith("copy")||key.startsWith("pack")){
            CompoundTag sel=tool.getOrCreateTag().getCompound(UtilityStructures.SELECTION);
            boolean matches=sel.getString("Op").equals(key.substring(0,key.indexOf('@')))&&sel.getString("Dimension").equals(mc.level.dimension().location().toString())&&sel.hasUUID("Owner")&&sel.getUUID("Owner").equals(mc.player.getUUID())&&mc.level.getGameTime()-sel.getLong("Time")<=12000;
            if(!matches||!sel.contains("A")){b=selection(target,target);hint="Cast to select point A";}
            else{
                b=selection(BlockPos.of(sel.getLong("A")),sel.contains("B")?BlockPos.of(sel.getLong("B")):target);
                hint=sel.contains("B")?"Cast at an empty magical chest outside this selection":"Cast to select point B";
            }
        }else if(key.startsWith("paste")){
            ItemStack s=schematic(mc);if(s.isEmpty()||!s.hasTag()||s.getTag().getInt(SchematicItem.USES)<=0){hint="Carry one schematic or hold it in your offhand";return;}
            CompoundTag t=s.getTag().getCompound(SchematicItem.STRUCTURE);ListTag palette=t.getList("Palette",Tag.TAG_COMPOUND);int[] indices=t.getIntArray("Cells");BitSet mask=new BitSet();
            for(int i=0;i<indices.length&&i<4096;i++){
                int id=indices[i];if(id<0||id>=palette.size())continue;
                String name=palette.getCompound(id).getString("Name");if(!name.equals("minecraft:air")&&!name.equals("minecraft:cave_air")&&!name.equals("minecraft:void_air"))mask.set(i);
            }
            b=new Box(target.relative(hit.getDirection()),t.getInt("W"),t.getInt("H"),t.getInt("D"),mask,true);
            hint="Paste • "+s.getTag().getInt(SchematicItem.USES)+" uses";
        }else{
            if(!(mc.level.getBlockEntity(target) instanceof MagicalChestBlockEntity chest)||chest.token()==null){hint="Aim at a packed magical chest";return;}
            int[] bounds=chest.bounds();if(bounds.length!=6)return;
            b=new Box(target.offset(bounds[0],bounds[1],bounds[2]),bounds[3],bounds[4],bounds[5],BitSet.valueOf(chest.mask()),true);
            hint="Unpack • original relative position";
        }
        if(!valid(b)){hint="Selection too large: max 32 per axis, 4096 cells";return;}
        var pose=event.getPoseStack();Vec3 camera=event.getCamera().getPosition();var buffers=mc.renderBuffers().bufferSource();var lines=buffers.getBuffer(RenderType.lines());
        int blocked=0;
        pose.pushPose();pose.translate(-camera.x,-camera.y,-camera.z);
        try{
            double x=b.min.getX(),y=b.min.getY(),z=b.min.getZ();
            LevelRenderer.renderLineBox(pose,lines,x-.004,y-.004,z-.004,x+b.w+.004,y+b.h+.004,z+b.d+.004,.75F,.45F,1F,.95F);
            if(b.destination)for(int i=0;i<b.w*b.h*b.d;i++){
                BlockPos pos=b.min.offset(i%b.w,(i/b.w)%b.h,i/(b.w*b.h));
                boolean bad=!mc.level.hasChunkAt(pos)||mc.level.isOutsideBuildHeight(pos)||!mc.level.getWorldBorder().isWithinBounds(pos)||!mc.level.getBlockState(pos).isAir();
                if(bad)blocked++;
                if(!bad&&(b.occupied==null||!b.occupied.get(i)))continue;
                double px=pos.getX(),py=pos.getY(),pz=pos.getZ();
                LevelRenderer.renderLineBox(pose,lines,px-.002,py-.002,pz-.002,px+1.002,py+1.002,pz+1.002,bad?1F:.2F,bad?.25F:.9F,bad?.2F:.75F,.65F);
            }
            buffers.endBatch(RenderType.lines());
        }finally{pose.popPose();}
        hint+=" | "+b.w+" x "+b.h+" x "+b.d+(blocked>0?" | "+blocked+" blocked":"");
    }
    @SubscribeEvent public static void hud(RenderGuiOverlayEvent.Post event){
        if(event.getOverlay()!=VanillaGuiOverlay.CROSSHAIR.type()||hint.isEmpty())return;
        Minecraft mc=Minecraft.getInstance();if(mc.player==null||mc.screen!=null||mc.options.hideGui)return;
        event.getGuiGraphics().drawCenteredString(mc.font,hint,mc.getWindow().getGuiScaledWidth()/2,mc.getWindow().getGuiScaledHeight()/2+18,0xFFE9D9FF);
    }
}
