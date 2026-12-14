package com.ourmagic.magic.utility;

import com.ourmagic.block.entity.MagicalChestBlockEntity;
import com.ourmagic.item.SchematicItem;
import com.ourmagic.magic.creation.CreationBlocks;
import com.ourmagic.magic.spell.runtime.SpellContext;
import com.ourmagic.magic.ward.WorldWards;
import com.ourmagic.mana.PlayerMana;
import com.ourmagic.registry.ModItems;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.level.BlockEvent;
import java.util.*;

/** Server-authoritative region capture and material-backed reconstruction. */
public final class UtilityStructures {
    public static final int MAX_SIDE=32, MAX_VOLUME=4096;
    private static final int FLAGS=2|16|32;
    public static final String SELECTION="OurMagicUtilitySelection";
    private UtilityStructures() {}
    private record Region(BlockPos min,int w,int h,int d) {
        int size(){return w*h*d;}
        BlockPos at(int i){return min.offset(i%w,(i/w)%h,i/(w*h));}
        boolean contains(BlockPos p){return p.getX()>=min.getX()&&p.getX()<min.getX()+w&&p.getY()>=min.getY()&&p.getY()<min.getY()+h&&p.getZ()>=min.getZ()&&p.getZ()<min.getZ()+d;}
        AABB box(){return new AABB(min,min.offset(w,h,d));}
    }
    private record Cell(BlockState state, CompoundTag entity){}
    private record Shape(Region region,List<Cell> cells,ListTag items){}
    private static Region region(BlockPos a,BlockPos b){
        long w=Math.abs((long)a.getX()-b.getX())+1,h=Math.abs((long)a.getY()-b.getY())+1,d=Math.abs((long)a.getZ()-b.getZ())+1;
        if(w>MAX_SIDE||h>MAX_SIDE||d>MAX_SIDE||w*h*d>MAX_VOLUME)throw new IllegalArgumentException("Selection exceeds 32 blocks per side or 4096 total cells.");
        return new Region(new BlockPos(Math.min(a.getX(),b.getX()),Math.min(a.getY(),b.getY()),Math.min(a.getZ(),b.getZ())),(int)w,(int)h,(int)d);
    }
    public static boolean cast(SpellContext c,String op){
        ServerPlayer p=c.player();
        if(!(c.level() instanceof ServerLevel level)||p.isSpectator()||!p.getAbilities().mayBuild)return false;
        Vec3 eye=p.getEyePosition();
        BlockHitResult hit=level.clip(new ClipContext(eye,eye.add(p.getLookAngle().scale(24)),ClipContext.Block.OUTLINE,ClipContext.Fluid.ANY,p));
        if(hit.getType()!=HitResult.Type.BLOCK)return tell(p,"Aim at a block within 24 blocks.");
        try{
            return switch(op){
                case "copy","pack" -> select(c,level,hit.getBlockPos(),op);
                case "paste" -> paste(c,level,hit.getBlockPos().relative(hit.getDirection()));
                case "unpack" -> unpack(c,level,hit.getBlockPos());
                default -> false;
            };
        }catch(IllegalArgumentException ex){return tell(p,ex.getMessage());}
    }
    private static boolean tell(ServerPlayer p,String s){p.displayClientMessage(Component.literal(s),true);return false;}
    private static boolean done(SpellContext c,BlockPos pos,String s){
        c.player().displayClientMessage(Component.literal(s),true);
        c.beam(Vec3.atCenterOf(pos),ParticleTypes.ENCHANT);
        c.burst(Vec3.atCenterOf(pos),ParticleTypes.END_ROD,25,.35,.04);
        return true;
    }
    private static CompoundTag selection(SpellContext c,String op,ServerLevel level){
        CompoundTag tag=c.wand().getOrCreateTag();
        CompoundTag sel=tag.getCompound(SELECTION);
        if(!sel.getString("Op").equals(op)||!sel.getString("Dimension").equals(level.dimension().location().toString())||!sel.hasUUID("Owner")||!sel.getUUID("Owner").equals(c.player().getUUID())||level.getGameTime()-sel.getLong("Time")>12000){
            sel=new CompoundTag();sel.putString("Op",op);sel.putString("Dimension",level.dimension().location().toString());sel.putUUID("Owner",c.player().getUUID());sel.putLong("Time",level.getGameTime());tag.put(SELECTION,sel);
        }
        return sel;
    }
    private static boolean select(SpellContext c,ServerLevel level,BlockPos target,String op){
        ServerPlayer p=c.player();CompoundTag sel=selection(c,op,level);
        if(!sel.contains("A")){
            checkAccess(level,p,target);
            sel.putLong("A",target.asLong());p.getInventory().setChanged();
            return done(c,target,op+" point A selected. Cast at opposite corner.");
        }
        BlockPos a=BlockPos.of(sel.getLong("A"));
        if(op.equals("pack")&&!sel.contains("B")){
            Region r=region(a,target);checkAccess(level,p,target);
            sel.putLong("B",target.asLong());p.getInventory().setChanged();
            return done(c,target,"Pack selected "+r.size()+" cells. Cast at an empty magical chest outside the selection.");
        }
        if(op.equals("pack")){
            if(!(level.getBlockEntity(target) instanceof MagicalChestBlockEntity chest)||chest.token()!=null)return tell(p,"Target an empty magical chest outside the selection.");
            Region r=region(a,BlockPos.of(sel.getLong("B")));
            if(r.contains(target))return tell(p,"The magical chest must be outside the structure.");
            if(Math.abs(r.min.getX()-target.getX())>48||Math.abs(r.min.getY()-target.getY())>48||Math.abs(r.min.getZ()-target.getZ())>48)return tell(p,"Magical chest must be close to the selected region.");
            boolean ok=pack(c,level,r,target,chest);if(ok)c.wand().removeTagKey(SELECTION);return ok;
        }
        Region r=region(a,target);
        ItemStack paper=find(p,Items.PAPER);
        if(paper.isEmpty())return tell(p,"One piece of paper is required in your inventory.");
        Shape shape=capture(level,p,r,false);
        CompoundTag encoded=encode(shape,BlockPos.ZERO);
        if(!pay(c,Math.max(1,(r.size()+31)/32)))return tell(p,"Not enough mana to copy this structure.");
        ItemStack schematic=new ItemStack(ModItems.SCHEMATIC.get());
        int rank=Math.max(0,c.data().activeSpellLevel()-1)/10;
        int[] uses={3,5,10,25,50};
        schematic.getOrCreateTag().put(SchematicItem.STRUCTURE,encoded);
        schematic.getOrCreateTag().putInt(SchematicItem.USES,uses[Math.min(rank,4)]);
        paper.shrink(1);
        if(!p.getInventory().add(schematic))p.drop(schematic,false);
        c.wand().removeTagKey(SELECTION);p.getInventory().setChanged();
        return done(c,target,"Schematic created: "+r.w+" x "+r.h+" x "+r.d+"; "+uses[Math.min(rank,4)]+" uses.");
    }
    private static void checkAccess(ServerLevel level,ServerPlayer p,BlockPos pos){
        if(!level.hasChunkAt(pos)||level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos)||!level.mayInteract(p,pos)||WorldWards.blocksCreation(level,pos,p))
            throw new IllegalArgumentException("Protected or unloaded cell: "+pos.toShortString());
    }
    private static boolean allowedEntity(BlockEntity be){
        return be==null||be.getType()==BlockEntityType.CHEST||be.getType()==BlockEntityType.TRAPPED_CHEST||be.getType()==BlockEntityType.BARREL
            ||be.getType()==BlockEntityType.FURNACE||be.getType()==BlockEntityType.BLAST_FURNACE||be.getType()==BlockEntityType.SMOKER
            ||be.getType()==BlockEntityType.SHULKER_BOX||be.getType()==BlockEntityType.DISPENSER||be.getType()==BlockEntityType.DROPPER
            ||be.getType()==BlockEntityType.HOPPER||be.getType()==BlockEntityType.SIGN||be.getType()==BlockEntityType.HANGING_SIGN||be.getType()==BlockEntityType.BED;
    }
    private static void checkState(ServerLevel level,BlockPos pos,BlockState s,boolean packing){
        if(s.isAir())return;
        if(CreationBlocks.forbidden(s.getBlock())||s.getDestroySpeed(level,pos)<0||!BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace().equals("minecraft"))
            throw new IllegalArgumentException("Unsupported block at "+pos.toShortString()+": "+s.getBlock().getName().getString());
        if(!s.getFluidState().isEmpty()||s.getBlock() instanceof PistonBaseBlock||s.getBlock() instanceof PistonHeadBlock||s.is(Blocks.TNT)||s.is(Blocks.NETHER_PORTAL)||s.is(Blocks.END_PORTAL))
            throw new IllegalArgumentException("Fluids, pistons, TNT and portals are not supported in this version.");
        if(!packing && (!(s.getBlock().asItem() instanceof BlockItem item)||item.getBlock()!=s.getBlock()||s.hasProperty(BlockStateProperties.AGE_7)||s.hasProperty(BlockStateProperties.AGE_15)||s.hasProperty(BeehiveBlock.HONEY_LEVEL)||s.is(Blocks.RESPAWN_ANCHOR)||s.is(Blocks.CAKE)))
            throw new IllegalArgumentException("Block has no safe schematic material: "+pos.toShortString());
    }
    private static Shape capture(ServerLevel level,ServerPlayer p,Region r,boolean packing){
        List<Cell> cells=new ArrayList<>(r.size());
        for(int i=0;i<r.size();i++){
            BlockPos pos=r.at(i);checkAccess(level,p,pos);BlockState s=level.getBlockState(pos);
            checkState(level,pos,s,packing);
            BlockEntity be=level.getBlockEntity(pos);
            if(!allowedEntity(be)||s.hasBlockEntity()&&be==null)throw new IllegalArgumentException("Unsupported block entity at "+pos.toShortString());
            List<BlockPos> partners=CreationBlocks.breakCells(level,pos,s);
            if(partners.stream().anyMatch(other->!r.contains(other)))throw new IllegalArgumentException("Select both halves of doors, beds and tall plants.");
            if((s.getBlock() instanceof DoorBlock||s.getBlock() instanceof BedBlock||s.getBlock() instanceof DoublePlantBlock)&&partners.size()!=2)throw new IllegalArgumentException("Incomplete multi-block structure.");
            if(s.hasProperty(BlockStateProperties.CHEST_TYPE)&&s.getValue(BlockStateProperties.CHEST_TYPE)!=ChestType.SINGLE){
                BlockPos other=pos.relative(ChestBlock.getConnectedDirection(s));
                if(!r.contains(other)||!level.getBlockState(other).is(s.getBlock()))throw new IllegalArgumentException("Select both halves of double chests.");
            }
            cells.add(new Cell(s,packing&&be!=null?be.saveWithFullMetadata():null));
        }
        return new Shape(r,List.copyOf(cells),new ListTag());
    }
    private static CompoundTag encode(Shape shape,BlockPos offset){
        Region r=shape.region;CompoundTag tag=new CompoundTag();tag.putInt("W",r.w);tag.putInt("H",r.h);tag.putInt("D",r.d);
        tag.putInt("X",offset.getX());tag.putInt("Y",offset.getY());tag.putInt("Z",offset.getZ());
        Map<BlockState,Integer> ids=new LinkedHashMap<>();ListTag palette=new ListTag(),entities=new ListTag();int[] indices=new int[r.size()];
        for(int i=0;i<indices.length;i++){
            Cell c=shape.cells.get(i);Integer id=ids.get(c.state);
            if(id==null){id=ids.size();ids.put(c.state,id);palette.add(NbtUtils.writeBlockState(c.state));}
            indices[i]=id;
            if(c.entity!=null){CompoundTag entry=new CompoundTag();entry.putInt("Index",i);entry.put("Data",c.entity.copy());entities.add(entry);}
        }
        tag.put("Palette",palette);tag.putIntArray("Cells",indices);tag.put("Entities",entities);tag.put("Items",shape.items.copy());return tag;
    }
    private static Shape decode(CompoundTag tag,BlockPos origin,boolean packing){
        int w=tag.getInt("W"),h=tag.getInt("H"),d=tag.getInt("D");
        if(w<1||h<1||d<1||w>MAX_SIDE||h>MAX_SIDE||d>MAX_SIDE||(long)w*h*d>MAX_VOLUME)throw new IllegalArgumentException("Invalid structure size.");
        Region r=new Region(origin,w,h,d);int[] indices=tag.getIntArray("Cells");
        ListTag palette=tag.getList("Palette",Tag.TAG_COMPOUND);
        if(indices.length!=r.size()||palette.isEmpty()||palette.size()>r.size())throw new IllegalArgumentException("Invalid structure data.");
        List<BlockState> states=new ArrayList<>();
        for(int i=0;i<palette.size();i++)states.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(),palette.getCompound(i)));
        Map<Integer,CompoundTag> entities=new HashMap<>();
        if(packing){ListTag list=tag.getList("Entities",Tag.TAG_COMPOUND);for(int i=0;i<list.size();i++){CompoundTag e=list.getCompound(i);int index=e.getInt("Index");if(index<0||index>=r.size()||entities.put(index,e.getCompound("Data"))!=null)throw new IllegalArgumentException("Invalid block entity data.");}}
        List<Cell> cells=new ArrayList<>();
        for(int i=0;i<indices.length;i++){int id=indices[i];if(id<0||id>=states.size())throw new IllegalArgumentException("Invalid palette entry.");cells.add(new Cell(states.get(id),entities.get(i)));}
        return new Shape(r,cells,packing?tag.getList("Items",Tag.TAG_COMPOUND):new ListTag());
    }
    private static ItemStack find(ServerPlayer p,Item item){
        for(ItemStack s:p.getInventory().items)if(s.is(item))return s;
        return ItemStack.EMPTY;
    }
    private static ItemStack schematic(ServerPlayer p){
        ItemStack off=p.getOffhandItem();if(off.is(ModItems.SCHEMATIC.get()))return off;
        ItemStack found=ItemStack.EMPTY;
        for(ItemStack s:p.getInventory().items)if(s.is(ModItems.SCHEMATIC.get())){if(!found.isEmpty())throw new IllegalArgumentException("Hold the desired schematic in your offhand, or carry only one when using a staff.");found=s;}
        return found;
    }
    private static Map<Item,Integer> materials(Shape shape){
        Map<Item,Integer> required=new HashMap<>();
        for(Cell c:shape.cells){
            BlockState s=c.state;if(s.isAir())continue;
            if(s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)&&s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF)==DoubleBlockHalf.UPPER)continue;
            if(s.hasProperty(BlockStateProperties.BED_PART)&&s.getValue(BlockStateProperties.BED_PART)==BedPart.HEAD)continue;
            int count=s.hasProperty(BlockStateProperties.SLAB_TYPE)&&s.getValue(BlockStateProperties.SLAB_TYPE)==SlabType.DOUBLE?2:1;
            required.merge(s.getBlock().asItem(),count,Integer::sum);
        }
        return required;
    }
    private static boolean hasMaterials(ServerPlayer p,Map<Item,Integer> required){
        if(p.getAbilities().instabuild)return true;
        Map<Item,Integer> available=new HashMap<>();
        for(ItemStack s:p.getInventory().items)if(!s.hasTag())available.merge(s.getItem(),s.getCount(),Integer::sum);
        for(var e:required.entrySet())if(available.getOrDefault(e.getKey(),0)<e.getValue())return tell(p,"Missing "+e.getValue()+" x "+e.getKey().getDescription().getString()+" (plain items required).");
        return true;
    }
    private static void consume(ServerPlayer p,Map<Item,Integer> required){
        if(p.getAbilities().instabuild)return;
        for(var e:required.entrySet()){int left=e.getValue();for(ItemStack s:p.getInventory().items)if(s.is(e.getKey())&&!s.hasTag()){int n=Math.min(left,s.getCount());s.shrink(n);left-=n;if(left==0)break;}}
    }
    private static boolean pay(SpellContext c,int extra){
        ServerPlayer p=c.player();if(p.getAbilities().instabuild)return true;
        PlayerMana mana=PlayerMana.get(p);
        // The ordinary wand cast deducts its base cost after this payload succeeds.
        return mana.has(extra+c.data().activeManaCost())&&mana.spend(extra);
    }
    private static boolean canPay(SpellContext c,int extra){return c.player().getAbilities().instabuild||PlayerMana.get(c.player()).has(extra+c.data().activeManaCost());}
    private static int cost(Shape shape){return Math.max(1,(int)((shape.cells.stream().filter(c->!c.state.isAir()).count()+7)/8));}
    private static boolean paste(SpellContext c,ServerLevel level,BlockPos origin){
        ServerPlayer p=c.player();ItemStack stack=schematic(p);
        if(stack.isEmpty()||!stack.hasTag()||stack.getTag().getInt(SchematicItem.USES)<1)return tell(p,"A usable schematic is required.");
        Shape shape=decode(stack.getTag().getCompound(SchematicItem.STRUCTURE),origin,false);
        Map<Item,Integer> required=materials(shape);
        validateDestination(level,p,shape,false,null);
        if(!hasMaterials(p,required))return false;
        if(!canPay(c,cost(shape)))return tell(p,"Insufficient mana for paste.");
        if(!install(level,shape))return tell(p,"Placement failed; nothing was consumed.");
        consume(p,required);pay(c,cost(shape));
        int uses=stack.getTag().getInt(SchematicItem.USES)-1;
        if(uses==0)stack.shrink(1);else stack.getTag().putInt(SchematicItem.USES,uses);
        p.getInventory().setChanged();return done(c,origin,"Structure pasted. Schematic uses remaining: "+uses);
    }
    private static void validateDestination(ServerLevel level,ServerPlayer p,Shape shape,boolean packing,BlockPos chest){
        Region r=shape.region;
        if(chest!=null&&r.contains(chest))throw new IllegalArgumentException("The chest cannot be inside its destination.");
        if(!level.getEntities((Entity)null,r.box(),e->!e.isSpectator()).isEmpty())throw new IllegalArgumentException("Destination occupied by an entity; clear it first.");
        for(int i=0;i<r.size();i++){
            BlockPos pos=r.at(i);Cell cell=shape.cells.get(i);checkAccess(level,p,pos);
            if(!level.getBlockState(pos).isAir())throw new IllegalArgumentException("Destination must be empty, including air spaces: "+pos.toShortString());
            checkState(level,pos,cell.state,packing);
            if(!cell.state.isAir()&&MinecraftForge.EVENT_BUS.post(new BlockEvent.EntityPlaceEvent(BlockSnapshot.create(level.dimension(),level,pos),level.getBlockState(pos.below()),p)))throw new IllegalArgumentException("Placement denied.");
        }
    }
    private static void detachEntity(ServerLevel level,BlockPos pos){
        // Detach before setBlock: vanilla container/furnace onRemove otherwise drops
        // inventory or stored smelting XP even when normal block loot is suppressed.
        if(level.getBlockEntity(pos)!=null)level.removeBlockEntity(pos);
    }
    private static void notifyNeighbors(ServerLevel level,Region r){
        for(int i=0;i<r.size();i++){BlockPos pos=r.at(i);Block block=level.getBlockState(pos).getBlock();level.updateNeighborsAt(pos,block);level.updateNeighbourForOutputSignal(pos,block);}
    }
    private static boolean install(ServerLevel level,Shape shape){
        Region r=shape.region;List<BlockPos> placed=new ArrayList<>();
        try{
            for(int i=0;i<r.size();i++){
                Cell c=shape.cells.get(i);if(c.state.isAir())continue;
                BlockPos pos=r.at(i);placed.add(pos);
                if(!level.setBlock(pos,c.state,FLAGS)&&!level.getBlockState(pos).equals(c.state))throw new IllegalStateException("Block rejected");
            }
            for(int i=0;i<r.size();i++){
                Cell c=shape.cells.get(i);if(c.entity==null)continue;
                BlockPos pos=r.at(i);BlockEntity be=level.getBlockEntity(pos);
                if(be==null)throw new IllegalStateException("Missing block entity");
                CompoundTag tag=c.entity.copy();tag.putInt("x",pos.getX());tag.putInt("y",pos.getY());tag.putInt("z",pos.getZ());be.load(tag);be.setChanged();
            }
            // Reject unsupported blocks before neighbor updates can break them and drop items.
            for(int i=0;i<r.size();i++){Cell c=shape.cells.get(i);BlockPos pos=r.at(i);if(!c.state.isAir()&&!c.state.canSurvive(level,pos))throw new IllegalStateException("Unsupported placement");}
        }catch(RuntimeException ex){
            for(BlockPos pos:placed)detachEntity(level,pos);
            for(BlockPos pos:placed)level.setBlock(pos,Blocks.AIR.defaultBlockState(),FLAGS);
            notifyNeighbors(level,r);return false;
        }
        notifyNeighbors(level,r);return true;
    }
    private static boolean pack(SpellContext c,ServerLevel level,Region r,BlockPos anchor,MagicalChestBlockEntity chest){
        ServerPlayer p=c.player();checkAccess(level,p,anchor);Shape shape=capture(level,p,r,true);
        if(!level.getEntities((Entity)null,r.box(),e->!e.isSpectator()&&!(e instanceof ItemEntity)).isEmpty())return tell(p,"Move people, mobs, vehicles and other entities out of the selection first.");
        List<ItemEntity> items=level.getEntitiesOfClass(ItemEntity.class,r.box());
        if(items.size()>128)return tell(p,"Too many dropped item stacks in this region.");
        for(ItemEntity item:items){
            CompoundTag t=new CompoundTag();t.put("Stack",item.getItem().save(new CompoundTag()));t.putDouble("X",item.getX()-r.min.getX());t.putDouble("Y",item.getY()-r.min.getY());t.putDouble("Z",item.getZ()-r.min.getZ());shape.items.add(t);
        }
        for(int i=0;i<r.size();i++){BlockPos pos=r.at(i);Cell cell=shape.cells.get(i);if(!cell.state.isAir()&&MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level,pos,cell.state,p)))return tell(p,"Packing denied by protection.");
        }
        int cost=cost(shape);if(!canPay(c,cost))return tell(p,"Not enough mana to pack.");
        // Recheck all cells after protection callbacks before taking custody.
        for(int i=0;i<r.size();i++){
            BlockPos pos=r.at(i);Cell original=shape.cells.get(i);
            BlockEntity current=level.getBlockEntity(pos);
            if(!level.getBlockState(pos).equals(original.state)||!Objects.equals(original.entity,current==null?null:current.saveWithFullMetadata()))
                return tell(p,"Structure changed during validation; try again.");
        }
        if(level.getBlockEntity(anchor)!=chest||chest.token()!=null||!canPay(c,cost))return tell(p,"Chest or resources changed; try again.");
        for(ItemEntity item:items)if(!item.isAlive())return tell(p,"Dropped items changed; try again.");
        BlockPos offset=r.min.subtract(anchor);CompoundTag encoded=encode(shape,offset);
        PackedStructures storage=PackedStructures.get(level);UUID token=storage.add(encoded);
        // Detach allowlisted block entities before removal; retain full snapshots for rollback.
        try{
            for(int i=0;i<r.size();i++)if(shape.cells.get(i).entity!=null)detachEntity(level,r.at(i));
            for(int i=r.size()-1;i>=0;i--){
                BlockPos pos=r.at(i);
                if(!level.getBlockState(pos).isAir()&&!level.setBlock(pos,Blocks.AIR.defaultBlockState(),FLAGS)&&!level.getBlockState(pos).isAir())
                    throw new IllegalStateException("Removal rejected");
            }
            for(int i=0;i<r.size();i++)if(!level.getBlockState(r.at(i)).isAir())throw new IllegalStateException("Region was not fully removed");
        }catch(RuntimeException ex){
            // Do not issue a redeemable chest if the source was not completely removed.
            storage.remove(token);
            for(int i=0;i<r.size();i++){
                BlockPos pos=r.at(i);Cell cell=shape.cells.get(i);
                if(!level.getBlockState(pos).equals(cell.state))level.setBlock(pos,cell.state,FLAGS);
            }
            for(int i=0;i<r.size();i++){
                Cell cell=shape.cells.get(i);BlockPos pos=r.at(i);BlockEntity be=level.getBlockEntity(pos);
                if(cell.entity==null)continue;
                if(be==null&&cell.state.getBlock() instanceof EntityBlock factory){
                    be=factory.newBlockEntity(pos,cell.state);if(be!=null)level.setBlockEntity(be);
                }
                if(be!=null){be.load(cell.entity.copy());be.setChanged();}
            }
            notifyNeighbors(level,r);return tell(p,"Packing failed; source restoration attempted. Inspect the region.");
        }
        for(ItemEntity item:items)item.discard();
        BitSet mask=new BitSet(r.size());for(int i=0;i<r.size();i++)if(!shape.cells.get(i).state.isAir())mask.set(i);
        chest.setPacked(token,new int[]{offset.getX(),offset.getY(),offset.getZ(),r.w,r.h,r.d},mask.toLongArray());
        transfer(level,shape,anchor,true);
        notifyNeighbors(level,r);pay(c,cost);
        return done(c,anchor,"Packed "+r.size()+" cells. Break the magical chest to move it.");
    }
    private static void transfer(ServerLevel level,Shape shape,BlockPos anchor,boolean packing){
        // Cosmetic failure must never interrupt successful custody or mana accounting.
        try{
            List<com.ourmagic.network.UtilityTransferPacket.Cell> solid=new ArrayList<>();
            for(int i=0;i<shape.region.size();i++){
                BlockState state=shape.cells.get(i).state;
                if(!state.isAir())solid.add(new com.ourmagic.network.UtilityTransferPacket.Cell(shape.region.at(i),Block.getId(state)));
            }
            UtilityTransferEffects.send(level,anchor,packing,solid);
        }catch(RuntimeException ex){
            com.ourmagic.OurMagic.LOGGER.warn("Unable to send utility transfer visuals at {}",anchor,ex);
        }
    }
    private static boolean unpack(SpellContext c,ServerLevel level,BlockPos anchor){
        ServerPlayer p=c.player();checkAccess(level,p,anchor);
        if(!(level.getBlockEntity(anchor) instanceof MagicalChestBlockEntity chest)||chest.token()==null)return tell(p,"Target a packed magical chest.");
        PackedStructures storage=PackedStructures.get(level);UUID token=chest.token();CompoundTag encoded=storage.find(token);
        if(encoded==null)return tell(p,"This chest's structure has already been unpacked or is unavailable.");
        BlockPos origin=anchor.offset(encoded.getInt("X"),encoded.getInt("Y"),encoded.getInt("Z"));
        Shape shape=decode(encoded,origin,true);validateDestination(level,p,shape,true,anchor);
        int cost=cost(shape);if(!canPay(c,cost))return tell(p,"Not enough mana to unpack.");
        if(!install(level,shape))return tell(p,"Unpack failed; the structure is still packed.");
        storage.remove(token);chest.clearPacked();
        transfer(level,shape,anchor,false);
        for(int i=0;i<shape.items.size();i++){
            CompoundTag t=shape.items.getCompound(i);ItemStack stack=ItemStack.of(t.getCompound("Stack"));
            if(!stack.isEmpty())level.addFreshEntity(new ItemEntity(level,origin.getX()+t.getDouble("X"),origin.getY()+t.getDouble("Y"),origin.getZ()+t.getDouble("Z"),stack));
        }
        pay(c,cost);return done(c,anchor,"Structure unpacked. The magical chest is empty and reusable.");
    }
}
