package com.ourmagic.runic;

import com.ourmagic.registry.ModBlocks;
import com.ourmagic.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import java.util.*;

/** Example buildable blueprints, not new validation constraints. */
public final class AsuraConstructionGuide {
    private AsuraConstructionGuide(){}
    public enum Kind { PEDESTAL, ALTAR, ENGRAVER, CRUCIBLE }
    public enum Role { EXACT, SOLID, SHELF, CLEAR, FORGE_FLOOR, FORGE_WALL }
    public record Cell(BlockPos pos,Block block,Role role){}
    public static boolean handle(Level level,BlockPos pos,Player player,InteractionHand hand,Kind kind){
        if(hand!=InteractionHand.MAIN_HAND||!player.getItemInHand(hand).is(ModItems.ASURAN_INSPECTION_SHARD.get()))return false;
        if(level.isClientSide)net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
            ()->()->com.ourmagic.client.AsuraGuideOverlay.activate(pos,kind,player.isShiftKeyDown(),player.getDirection()));
        return true;
    }
    private static void exact(Map<BlockPos,Cell> cells,BlockPos p,Block b){cells.put(p,new Cell(p,b,Role.EXACT));}
    private static void solid(Map<BlockPos,Cell> cells,BlockPos p){cells.put(p,new Cell(p,Blocks.STONE_BRICKS,Role.SOLID));}
    private static void clear(Map<BlockPos,Cell> cells,BlockPos p){cells.put(p,new Cell(p,Blocks.AIR,Role.CLEAR));}
    private static BlockPos at(BlockPos p,Direction out,int side,int depth,int y){return p.relative(out,depth).relative(out.getClockWise(),side).above(y);}
    public static List<Cell> blueprint(Level level,BlockPos anchor,Kind kind,int tier,Direction facing){
        Map<BlockPos,Cell> cells=new LinkedHashMap<>();
        if(kind==Kind.PEDESTAL){
            int r=tier==1?3:tier==2?5:8;
            var valid=AsuraWorkshopPattern.validate(level,anchor);
            if(valid.complete()&&valid.formation().tier()==tier)r=valid.formation().radius();
            BlockPos altar=anchor.relative(facing,r).relative(facing.getClockWise()),engraver=anchor.relative(facing.getOpposite(),r).relative(facing.getClockWise());
            if(valid.complete()&&valid.formation().tier()==tier){altar=valid.formation().altar();engraver=valid.formation().engraver();}
            for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
                BlockPos p=anchor.offset(x,0,z);exact(cells,p.below(),ModBlocks.ASURA_RITUAL_FLOOR.get());
                boolean edge=Math.abs(x)==r||Math.abs(z)==r;
                boolean corner=Math.abs(x)==r&&Math.abs(z)==r;
                int offset=Math.abs(x)==r?Math.abs(z):Math.abs(x);
                if(corner||edge&&tier>=2&&offset==0||edge&&tier==3&&offset==r/2)exact(cells,p,ModBlocks.ASURA_PYLON.get());
                else if(p.equals(anchor))exact(cells,p,ModBlocks.ASURA_PEDESTAL.get());
                else if(p.equals(altar))exact(cells,p,ModBlocks.RUNIC_ASSEMBLY_ALTAR.get());
                else if(p.equals(engraver))exact(cells,p,ModBlocks.RUNE_ENGRAVER.get());
                else clear(cells,p);
                clear(cells,p.above());clear(cells,p.above(2));
            }
        }else if(kind==Kind.CRUCIBLE){
            // The clicked controller is always in the lowest wall, looking into the chamber.
            // Preserve an already-valid chamber on the first preset.
            var valid=RunicForgePattern.validate(level,anchor);
            if(tier==1&&valid.complete()){
                var c=valid.chamber();
                int x0=c.min().getX()-1,x1=c.max().getX()+1,z0=c.min().getZ()-1,z1=c.max().getZ()+1,y0=c.min().getY();
                for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++){
                    BlockPos floor=new BlockPos(x,y0-1,z);
                    cells.put(floor,new Cell(floor,ModBlocks.RUNIC_FORGE_BRICKS.get(),Role.FORGE_FLOOR));
                    for(int y=y0;y<=c.max().getY();y++){
                        BlockPos p=new BlockPos(x,y,z);
                        if(p.equals(anchor))exact(cells,p,ModBlocks.ARCANE_CRUCIBLE.get());
                        else if(x==x0||x==x1||z==z0||z==z1)cells.put(p,new Cell(p,ModBlocks.RUNIC_FORGE_BRICKS.get(),Role.FORGE_WALL));
                        else clear(cells,p);
                    }
                    clear(cells,new BlockPos(x,c.max().getY()+1,z));
                }
            }else{
                int size=tier==1?2:tier==2?4:8,height=tier==1?1:tier==2?3:8;
                int left=-(size/2),right=left+size+1;
                // Face the controller from outside; the chamber extends away from the player.
                for(int x=left;x<=right;x++)for(int z=0;z<=size+1;z++){
                    BlockPos floor=at(anchor,facing,x,z,-1);
                    if(x==0&&z==1)exact(cells,floor,ModBlocks.ARCANE_HEATING_CORE.get());
                    else cells.put(floor,new Cell(floor,ModBlocks.RUNIC_FORGE_BRICKS.get(),Role.FORGE_FLOOR));
                    for(int y=0;y<height;y++){
                        BlockPos p=at(anchor,facing,x,z,y);
                        boolean border=x==left||x==right||z==0||z==size+1;
                        if(p.equals(anchor))exact(cells,p,ModBlocks.ARCANE_CRUCIBLE.get());
                        else if(y==0&&x==right&&z==1)exact(cells,p,ModBlocks.CRUCIBLE_DRAIN.get());
                        else if(border)cells.put(p,new Cell(p,ModBlocks.RUNIC_FORGE_BRICKS.get(),Role.FORGE_WALL));
                        else clear(cells,p);
                    }
                    clear(cells,at(anchor,facing,x,z,height));
                }
            }
        }else{
            var parents=AsuraWorkshopIntegration.parents(level,anchor,kind==Kind.ENGRAVER);
            boolean attached=parents.size()==1;
            Direction out=attached?parents.get(0).outward(anchor):facing;
            if(kind==Kind.ALTAR){
                // Minimum 2x2, one-layer crucible, wall touches altar outward face.
                for(int x=-1;x<=2;x++)for(int z=1;z<=4;z++){
                    exact(cells,at(anchor,out,x,z,-1),x==0&&z==2?ModBlocks.ARCANE_HEATING_CORE.get():ModBlocks.RUNIC_FORGE_BRICKS.get());
                    boolean edge=x==-1||x==2||z==1||z==4;
                    if(edge)exact(cells,at(anchor,out,x,z,0),x==0&&z==1?ModBlocks.ARCANE_CRUCIBLE.get():x==2&&z==2?ModBlocks.CRUCIBLE_DRAIN.get():ModBlocks.RUNIC_FORGE_BRICKS.get());
                    else clear(cells,at(anchor,out,x,z,0));
                    clear(cells,at(anchor,out,x,z,1));
                }
            }else{
                // Standalone room includes engraver on its floor; attached room has narrow portal.
                int near=attached?1:-2,far=4;
                for(int x=-2;x<=2;x++)for(int z=near;z<=far;z++){
                    solid(cells,at(anchor,out,x,z,-1));solid(cells,at(anchor,out,x,z,3));
                    for(int y=0;y<3;y++){
                        BlockPos p=at(anchor,out,x,z,y);
                        boolean wall=Math.abs(x)==2||z==far||z==near;
                        if(attached&&z==near&&x==0)wall=false;
                        if(p.equals(anchor))exact(cells,p,ModBlocks.RUNE_ENGRAVER.get());
                        else if(wall&&Math.abs(x)==2&&z==far-1&&y==0)cells.put(p,new Cell(p,ModBlocks.ARCANE_BOOKSHELF.get(),Role.SHELF));
                        else if(wall)solid(cells,p);else clear(cells,p);
                    }
                }
            }
        }
        return List.copyOf(cells.values());
    }
}
