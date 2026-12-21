package com.ourmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ourmagic.OurMagic;
import com.ourmagic.registry.ModItems;
import com.ourmagic.runic.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import java.util.function.Function;

/** Selects atlas sprites per baked face using the immutable manufacturing slot map. */
@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class RunicSurfaceModels {
    private RunicSurfaceModels() {}
    private static final ResourceLocation[] SPRITES = new ResourceLocation[40];
    static {
        for(int i=0;i<SPRITES.length;i++) SPRITES[i]=i<26?new ResourceLocation(OurMagic.MOD_ID,"runic_surface/"+i):new ResourceLocation("minecraft",RunicItemColors.organicSprite(i));
    }

    @SubscribeEvent
    public static void bake(ModelEvent.ModifyBakingResult event) {
        var models=event.getModels();
        for(var kind:RunicAssembly.values()) {
            wrap(models,"runic_"+kind.id,stack -> {
                String[] slots=RunicItemColors.slots(kind);
                int[] result=new int[slots.length];
                Arrays.fill(result,25);
                if(kind.valid(stack)) {
                    for(var p:kind.pieces(stack)) {
                        for(int i=0;i<slots.length;i++)
                            if(slots[i].equals(p.slot())) result[i]=RunicItemColors.materialIndex(p.metal().name().toLowerCase(Locale.ROOT));
                    }
                    for(var p:kind.softParts(stack).entrySet()) {
                        for(int i=0;i<slots.length;i++)
                            if(slots[i].equals(p.getKey())) result[i]=RunicItemColors.materialIndex(p.getValue().id);
                    }
                    for(int i=0;i<slots.length;i++){
                        int organic=RunicItemColors.organicIndex(kind,stack,slots[i]);
                        if(organic>=0)result[i]=organic;
                    }
                    // Missing optional fabric is not represented by a fake material.
                    for(int i=0;i<slots.length;i++)
                        if(result[i]==25 && (slots[i].equals("padding")||slots[i].equals("strap")||slots[i].equals("grip")||slots[i].endsWith(".grip"))) result[i]=-1;
                }
                return result;
            });
        }
        wrap(models,"runic_component",stack -> {
            var metal=stack.hasTag()?MoltenMetals.byId(stack.getTag().getString("Material")):null;
            return new int[]{metal==null?25:RunicItemColors.materialIndex(metal.name().toLowerCase(Locale.ROOT))};
        });
        wrap(models,"runic_fabric",stack -> {
            var material=RunicSoftMaterial.read(stack);
            return new int[]{material==null?25:RunicItemColors.materialIndex(material.id)};
        });
    }

    private static void wrap(Map<ResourceLocation,BakedModel> models,String id,Function<ItemStack,int[]> selection) {
        var key=new ModelResourceLocation(new ResourceLocation(OurMagic.MOD_ID,id),"inventory");
        BakedModel original=models.get(key);
        if(original!=null) models.put(key,new Selector(original,selection));
    }

    private static final class Selector extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides overrides;
        Selector(BakedModel original,Function<ItemStack,int[]> selection) {
            super(original);
            overrides=new ItemOverrides() {
                @Override public BakedModel resolve(BakedModel model,ItemStack stack,ClientLevel level,LivingEntity entity,int seed) {
                    // Preserve vanilla item-property overrides, notably the active shield pose.
                    BakedModel chosen=original.getOverrides().resolve(original,stack,level,entity,seed);
                    if(chosen==null) chosen=original;
                    return new Surface(chosen,selection.apply(stack),RunicInscriptions.kind(stack),AsuranSurfaceWriting.lines(stack));
                }
            };
        }
        @Override public ItemOverrides getOverrides(){return overrides;}
    }

    private static final class Surface extends BakedModelWrapper<BakedModel> {
        private final BakedModel base;
        private final int[] surfaces;
        private final TextureAtlasSprite[] sprites=new TextureAtlasSprite[40];
        private final TextureAtlasSprite[] emissiveSprites=new TextureAtlasSprite[40];
        private final List<AsuranSurfaceWriting.Line> writing;
        private final RunicAssembly kind;
        private final Set<Integer> writingSlots=new HashSet<>();
        Surface(BakedModel original,int[] surfaces,RunicAssembly kind,List<AsuranSurfaceWriting.Line> writing) {
            super(original);
            this.base=original;
            this.surfaces=surfaces.clone();
            this.kind=kind;this.writing=writing;
            if(kind!=null){
                var slots=Arrays.asList(RunicItemColors.slots(kind));
                for(String slot:AsuranSurfaceWriting.slots(kind)){int index=slots.indexOf(slot);if(index>=0)writingSlots.add(index);}
            }
        }
        @Override public BakedModel applyTransform(ItemDisplayContext context,PoseStack pose,boolean left) {
            BakedModel transformed=base.applyTransform(context,pose,left);
            return transformed==base?this:new Surface(transformed,surfaces,kind,writing);
        }
        @Override public List<BakedModel> getRenderPasses(ItemStack stack,boolean fabulous) {
            List<BakedModel> passes=new ArrayList<>();passes.add(this);
            if(hasGlow())passes.add(new Glow(this));
            if(writing.stream().anyMatch(l->!l.luminous()))passes.add(new Writing(this,false));
            if(writing.stream().anyMatch(AsuranSurfaceWriting.Line::luminous))passes.add(new Writing(this,true));
            return passes;
        }
        @Override public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource random) {
            return remap(base.getQuads(state,side,random));
        }
        @Override public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource random,ModelData data,RenderType layer) {
            return remap(base.getQuads(state,side,random,data,layer));
        }
        private boolean hasGlow() {
            for(int index:surfaces) if(RunicIllumination.luminous(index)) return true;
            return false;
        }
        private List<BakedQuad> remap(List<BakedQuad> input) { return remap(input,false); }
        private List<BakedQuad> remap(List<BakedQuad> input,boolean glow) {
            if(input.isEmpty()) return input;
            List<BakedQuad> output=new ArrayList<>(input.size());
            for(BakedQuad quad:input) {
                int tint=quad.getTintIndex();
                if(tint<0||tint>=surfaces.length) {if(!glow)output.add(quad);continue;}
                int material=surfaces[tint];
                if(material<0 || (glow&&!RunicIllumination.luminous(material))) continue;
                // Generated sword layers rely on their original alpha masks; use item tint instead of replacing the sprite.
                if(kind==RunicAssembly.SWORD||kind==RunicAssembly.DAGGER||kind==RunicAssembly.GREATSWORD){if(!glow)output.add(quad);continue;}
                if(material>=SPRITES.length) {output.add(quad);continue;}
                TextureAtlasSprite[] cache=glow?emissiveSprites:sprites;
                TextureAtlasSprite target=cache[material];
                if(target==null) {
                    target=Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(glow?new ResourceLocation(OurMagic.MOD_ID,"runic_emissive/"+material):SPRITES[material]);
                    cache[material]=target;
                }
                TextureAtlasSprite old=quad.getSprite();
                float du=old.getU1()-old.getU0(),dv=old.getV1()-old.getV0();
                if(du<=0||dv<=0) {output.add(quad);continue;}
                int[] data=quad.getVertices().clone();
                int stride=data.length/4;
                if(stride<6) {output.add(quad);continue;}
                for(int vertex=0;vertex<4;vertex++) {
                    int i=vertex*stride;
                    float u=(Float.intBitsToFloat(data[i+4])-old.getU0())/du;
                    float v=(Float.intBitsToFloat(data[i+5])-old.getV0())/dv;
                    if(glow && stride>=8) {
                        // Move the overlay slightly along its face normal to avoid z fighting.
                        var normal=quad.getDirection().getNormal();
                        data[i]=Float.floatToRawIntBits(Float.intBitsToFloat(data[i])+normal.getX()*0.0005f);
                        data[i+1]=Float.floatToRawIntBits(Float.intBitsToFloat(data[i+1])+normal.getY()*0.0005f);
                        data[i+2]=Float.floatToRawIntBits(Float.intBitsToFloat(data[i+2])+normal.getZ()*0.0005f);
                        data[i+6]=RunicIllumination.FULL_BRIGHT;
                    }
                    data[i+4]=Float.floatToRawIntBits(target.getU0()+u*(target.getU1()-target.getU0()));
                    data[i+5]=Float.floatToRawIntBits(target.getV0()+v*(target.getV1()-target.getV0()));
                }
                output.add(new BakedQuad(data,glow?-1:tint,quad.getDirection(),target,!glow&&quad.isShade(),!glow&&quad.hasAmbientOcclusion()));
            }
            return output;
        }
    }
    private static final class Writing extends BakedModelWrapper<BakedModel> {
        private final Surface surface;private final boolean glow;
        Writing(Surface surface,boolean glow){super(surface.base);this.surface=surface;this.glow=glow;}
        @Override public List<RenderType> getRenderTypes(ItemStack stack,boolean fabulous){
            return List.of(glow?RunicIllumination.itemLayer():RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        }
        private List<BakedQuad> decals(List<BakedQuad> faces){
            List<BakedQuad> result=new ArrayList<>();
            if(surface.writingSlots.isEmpty())return result;
            for(var face:faces)if(surface.writingSlots.contains(face.getTintIndex()))
                result.addAll(AsuranItemDecals.onFace(face,surface.writing,glow));
            return result;
        }
        @Override public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource random){
            return decals(surface.base.getQuads(state,side,random));
        }
        @Override public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource random,ModelData data,RenderType layer){
            return decals(surface.base.getQuads(state,side,random,data,null));
        }
    }
    private static final class Glow extends BakedModelWrapper<BakedModel> {
        private final Surface surface;
        Glow(Surface surface) {super(surface.base);this.surface=surface;}
        @Override public List<RenderType> getRenderTypes(ItemStack stack,boolean fabulous) {
            return List.of(RunicIllumination.itemLayer());
        }
        @Override public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource random) {
            return surface.remap(surface.base.getQuads(state,side,random),true);
        }
        @Override public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource random,ModelData data,RenderType layer) {
            return surface.remap(surface.base.getQuads(state,side,random,data,null),true);
        }
    }
}
