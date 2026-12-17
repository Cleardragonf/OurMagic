package com.ourmagic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import java.util.*;

/** Builds small transparent glyph quads on the selected baked surface; never changes material geometry. */
public final class AsuranItemDecals {
    private AsuranItemDecals(){}
    public static List<BakedQuad> onFace(BakedQuad face,List<AsuranSurfaceWriting.Line> lines,boolean glow){
        if(lines.isEmpty()||(face.getDirection()!=Direction.NORTH&&face.getDirection()!=Direction.SOUTH))return List.of();
        int[] original=face.getVertices();int stride=original.length/4;
        if(stride<8)return List.of();
        float minX=Float.POSITIVE_INFINITY,minY=minX,maxX=Float.NEGATIVE_INFINITY,maxY=maxX;
        for(int i=0;i<4;i++){
            float x=Float.intBitsToFloat(original[i*stride]),y=Float.intBitsToFloat(original[i*stride+1]);
            minX=Math.min(minX,x);maxX=Math.max(maxX,x);minY=Math.min(minY,y);maxY=Math.max(maxY,y);
        }
        float width=maxX-minX,height=maxY-minY;
        if(width<=0||height<=0)return List.of();
        boolean vertical=height>width*2;
        float z=Float.intBitsToFloat(original[2])+face.getDirection().getNormal().getZ()*(glow?.0012f:.001f);
        List<BakedQuad> result=new ArrayList<>();
        for(int row=0;row<lines.size();row++){
            var line=lines.get(row);if(line.luminous()!=glow)continue;
            int count=line.text().length();if(count==0)continue;
            float cell=Math.min((vertical?height:width)*.90f/count,(vertical?width:height)*.85f/lines.size());
            for(int i=0;i<count;i++){
                char c=line.text().charAt(i);if(c<'A'||c>'Z')continue;
                float x=vertical?minX+width/2+(row-(lines.size()-1)/2f)*cell:minX+width/2+(i-(count-1)/2f)*cell*(face.getDirection()==Direction.SOUTH?1:-1);
                float y=vertical?maxY-height/2+((count-1)/2f-i)*cell:minY+height/2+((lines.size()-1)/2f-row)*cell;
                var sprite=Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(new ResourceLocation("ourmagic","asuran_glyph/"+(c-'A')));
                int[] data=original.clone();
                // Preserve original winding by choosing corner coordinates from its face positions.
                for(int k=0;k<4;k++){
                    int p=k*stride;
                    boolean right=Float.intBitsToFloat(original[p])>(minX+maxX)/2;
                    boolean top=Float.intBitsToFloat(original[p+1])>(minY+maxY)/2;
                    data[p]=Float.floatToRawIntBits(x+(right?.5f:-.5f)*cell);
                    data[p+1]=Float.floatToRawIntBits(y+(top?.5f:-.5f)*cell);
                    data[p+2]=Float.floatToRawIntBits(z);
                    int color=line.color();data[p+3]=0xff000000|((color&255)<<16)|(color&0xff00)|((color>>16)&255);
                    boolean uRight=face.getDirection()==Direction.SOUTH?right:!right;
                    data[p+4]=Float.floatToRawIntBits(uRight?sprite.getU1():sprite.getU0());
                    data[p+5]=Float.floatToRawIntBits(top?sprite.getV0():sprite.getV1());
                    if(glow)data[p+6]=RunicIllumination.FULL_BRIGHT;
                }
                result.add(new BakedQuad(data,-1,face.getDirection(),sprite,false,false));
            }
        }
        return result;
    }
}
