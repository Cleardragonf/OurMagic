package com.ourmagic.magic.village;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Dimension-local infrastructure intentions, completed cells and player-edit vetoes. */
@Mod.EventBusSubscriber(modid="ourmagic")
public final class VillageInfrastructureData extends SavedData {
    public enum Kind {
        PATH(0,0), GRAVEL(0,1), PAVING(0,1), BRIDGE(1,0), POST(1,0), LANTERN(1,1), ARCANE_LAMP(1,2),
        WALL(0,1), GATE_NS(2,0), GATE_EW(2,0);
        public final int wood,stone;
        Kind(int wood,int stone){this.wood=wood;this.stone=stone;}
        public BlockState state(){return switch(this){
            case PATH -> Blocks.DIRT_PATH.defaultBlockState();
            case GRAVEL -> Blocks.GRAVEL.defaultBlockState();
            case PAVING,WALL -> Blocks.COBBLESTONE.defaultBlockState();
            case BRIDGE -> Blocks.OAK_PLANKS.defaultBlockState();
            case POST -> Blocks.OAK_FENCE.defaultBlockState();
            case LANTERN -> Blocks.LANTERN.defaultBlockState();
            case ARCANE_LAMP -> Blocks.SEA_LANTERN.defaultBlockState();
            case GATE_NS,GATE_EW -> Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING,
                this==GATE_NS?Direction.NORTH:Direction.EAST);
        };}
        public boolean road(){return this==PATH||this==GRAVEL||this==PAVING||this==BRIDGE;}
        public boolean gate(){return this==GATE_NS||this==GATE_EW;}
        public boolean matches(BlockState actual){return actual.is(state().getBlock())&&(!gate()||
            actual.getValue(FenceGateBlock.FACING).getAxis()==state().getValue(FenceGateBlock.FACING).getAxis());}
    }
    public record Task(BlockPos pos,Kind kind,String expected) {}
    public record Cell(long settlement,Kind kind) {}
    private final Map<Long,ArrayDeque<Task>> pending=new LinkedHashMap<>();
    private final Map<Long,Cell> cells=new LinkedHashMap<>();
    private final Set<Long> playerEdits=new HashSet<>();
    private final Map<Long,Integer> turns=new HashMap<>();
    public static VillageInfrastructureData get(ServerLevel l){
        return l.getDataStorage().computeIfAbsent(VillageInfrastructureData::load,VillageInfrastructureData::new,"ourmagic_village_infrastructure");
    }
    static String blockId(BlockState state){return String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock()));}
    public boolean protectedAt(BlockPos p){return playerEdits.contains(p.asLong());}
    public Cell cell(BlockPos p){return cells.get(p.asLong());}
    public List<Map.Entry<Long,Cell>> cells(ChunkPos start){
        return cells.entrySet().stream().filter(e->e.getValue().settlement()==start.toLong())
            .map(e->Map.entry(e.getKey(),e.getValue())).toList();
    }
    public int turn(ChunkPos start){return turns.getOrDefault(start.toLong(),0);}
    public void nextTurn(ChunkPos start){turns.put(start.toLong(),(turn(start)+1)%12);setDirty();}
    public Task next(ChunkPos start){var q=pending.get(start.toLong());return q==null?null:q.peek();}
    public boolean enqueue(ChunkPos start,List<Task> tasks){
        if(tasks.isEmpty()||tasks.size()>128||next(start)!=null)return false;
        var unique=new HashSet<Long>();
        for(var t:tasks){
            var old=cell(t.pos());
            if(!unique.add(t.pos().asLong())||protectedAt(t.pos())||(old!=null&&old.settlement()!=start.toLong()))return false;
            for(var q:pending.entrySet())if(q.getKey()!=start.toLong()&&q.getValue().stream().anyMatch(x->x.pos().equals(t.pos())))return false;
        }
        pending.put(start.toLong(),new ArrayDeque<>(tasks));setDirty();return true;
    }
    public void cancelBatch(ChunkPos start){if(pending.remove(start.toLong())!=null)setDirty();}
    public void complete(ChunkPos start,Task task){
        if(!task.equals(next(start)))return;
        cells.put(task.pos().asLong(),new Cell(start.toLong(),task.kind()));
        var q=pending.get(start.toLong());q.remove();if(q.isEmpty())pending.remove(start.toLong());setDirty();
    }
    private static boolean nearSettlement(ServerLevel l,BlockPos p){
        for(long key:VillageDevelopmentData.get(l).settlementKeys()){var start=new ChunkPos(key);if(Math.abs((long)p.getX()-start.getMinBlockX()-8)<=48&&Math.abs((long)p.getZ()-start.getMinBlockZ()-8)<=48)return true;}return false;
    }
    private void veto(BlockPos p){
        playerEdits.add(p.asLong());cells.remove(p.asLong());
        pending.entrySet().removeIf(e->e.getValue().stream().anyMatch(t->t.pos().equals(p)));setDirty();
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void breakBlock(BlockEvent.BreakEvent e){
        if(e.getLevel() instanceof ServerLevel l&&nearSettlement(l,e.getPos()))get(l).veto(e.getPos());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void placeBlock(BlockEvent.EntityPlaceEvent e){
        if(e.getLevel() instanceof ServerLevel l&&e.getEntity() instanceof net.minecraft.world.entity.player.Player){
            if(nearSettlement(l,e.getPos()))get(l).veto(e.getPos());
            if(e instanceof BlockEvent.EntityMultiPlaceEvent multi)for(var snap:multi.getReplacedBlockSnapshots())if(nearSettlement(l,snap.getPos()))get(l).veto(snap.getPos());
        }
    }
    static VillageInfrastructureData load(CompoundTag tag){
        var d=new VillageInfrastructureData();
        for(long p:tag.getLongArray("PlayerEdits"))d.playerEdits.add(p);
        for(Tag raw:tag.getList("Cells",Tag.TAG_COMPOUND)){
            var e=(CompoundTag)raw;try{d.cells.put(e.getLong("Pos"),new Cell(e.getLong("Settlement"),Kind.valueOf(e.getString("Kind"))));}catch(IllegalArgumentException ignored){}
        }
        for(Tag raw:tag.getList("Projects",Tag.TAG_COMPOUND)){
            var e=(CompoundTag)raw;long key=e.getLong("Settlement");d.turns.put(key,Math.floorMod(e.getInt("Turn"),12));
            var q=new ArrayDeque<Task>();
            for(Tag item:e.getList("Tasks",Tag.TAG_COMPOUND)){
                var t=(CompoundTag)item;try{if(q.size()<128)q.add(new Task(BlockPos.of(t.getLong("Pos")),Kind.valueOf(t.getString("Kind")),t.getString("Expected")));}catch(IllegalArgumentException ignored){}
            }
            if(!q.isEmpty())d.pending.put(key,q);
        }
        return d;
    }
    @Override public CompoundTag save(CompoundTag tag){
        tag.putLongArray("PlayerEdits",playerEdits.stream().mapToLong(Long::longValue).toArray());
        var records=new ListTag();cells.forEach((p,c)->{var e=new CompoundTag();e.putLong("Pos",p);e.putLong("Settlement",c.settlement());e.putString("Kind",c.kind().name());records.add(e);});tag.put("Cells",records);
        var projects=new ListTag();var keys=new HashSet<Long>(turns.keySet());keys.addAll(pending.keySet());
        for(long key:keys){var e=new CompoundTag();e.putLong("Settlement",key);e.putInt("Turn",turns.getOrDefault(key,0));
            var tasks=new ListTag();for(var t:pending.getOrDefault(key,new ArrayDeque<>())){var item=new CompoundTag();item.putLong("Pos",t.pos().asLong());item.putString("Kind",t.kind().name());item.putString("Expected",t.expected());tasks.add(item);}e.put("Tasks",tasks);projects.add(e);}
        tag.put("Projects",projects);return tag;
    }
}
