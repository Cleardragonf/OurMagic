package com.ourmagic.magic.village;

import com.ourmagic.registry.ModVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Executes explicitly designated, single-block resource orders. Never searches arbitrary player blocks. */
@Mod.EventBusSubscriber(modid = "ourmagic")
public final class VillageGathering {
    private static final String TARGET = "OurMagicGatherTarget";
    private static final String KIND = "OurMagicGatherKind";
    private VillageGathering() {}

    /** Server-side designation hook for future managed forestry and quarry planners. */
    public static boolean designate(ServerLevel level, Villager worker, BlockPos pos,
                                    VillageDevelopmentData.Work kind) {
        if (worker.level() != level || !level.hasChunkAt(pos) || !valid(level,pos,kind)
                || worker.distanceToSqr(pos.getX()+0.5,pos.getY()+0.5,pos.getZ()+0.5)>1024) return false;
        var tag=worker.getPersistentData();
        if (!tag.contains(VillageWorkerOrders.SETTLEMENT)
                || !VillageResourceAreas.get(level).permits(new ChunkPos(tag.getLong(VillageWorkerOrders.SETTLEMENT)),pos,kind)) return false;
        worker.getPersistentData().putLong(TARGET,pos.asLong());
        worker.getPersistentData().putString(KIND,kind.name());
        return true;
    }

    private static boolean valid(ServerLevel level, BlockPos pos, VillageDevelopmentData.Work kind) {
        if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                || level.isOutsideBuildHeight(pos) || level.getBlockEntity(pos)!=null) return false;
        var state=level.getBlockState(pos);
        // Initial forestry target is a single oak log with natural leaf cover and soil below.
        if (kind==VillageDevelopmentData.Work.HARVEST_WOOD)
            return level.hasChunkAt(pos.above()) && state.is(Blocks.OAK_LOG)
                    && level.getBlockState(pos.above()).is(Blocks.OAK_LEAVES)
                    && level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.DIRT);
        return kind==VillageDevelopmentData.Work.MINE_STONE && state.is(Blocks.STONE);
    }

    @SubscribeEvent public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Villager worker) || !(worker.level() instanceof ServerLevel level)
                || worker.tickCount%20!=0 || worker.isBaby() || !worker.isAlive()) return;
        var tag=worker.getPersistentData();
        if (!tag.contains(TARGET) || !tag.contains(VillageWorkerOrders.SETTLEMENT)) return;
        var kind=VillageWorkerOrders.current(worker,level.getGameTime());
        var profession=worker.getVillagerData().getProfession();
        boolean allowed=profession==ModVillagers.BUILDER.get()
                || (profession==ModVillagers.LUMBERJACK.get() && kind==VillageDevelopmentData.Work.HARVEST_WOOD)
                || (profession==ModVillagers.MINER.get() && kind==VillageDevelopmentData.Work.MINE_STONE);
        if (!allowed || !kind.name().equals(tag.getString(KIND))) { clear(worker); return; }
        BlockPos pos=BlockPos.of(tag.getLong(TARGET));
        if (!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)
                || level.getRaidAt(worker.blockPosition())!=null
                || !level.getEntitiesOfClass(Monster.class,worker.getBoundingBox().inflate(12),Monster::isAlive).isEmpty()
                || !valid(level,pos,kind) || worker.isSleeping() || worker.isTrading()) { clear(worker); return; }
        var start=new ChunkPos(tag.getLong(VillageWorkerOrders.SETTLEMENT));
        var data=VillageDevelopmentData.get(level);
        if (!data.contains(start) || !VillageResourceAreas.get(level).permits(start,pos,kind)) { clear(worker); return; }
        double distance=worker.distanceToSqr(pos.getX()+0.5,pos.getY()+0.5,pos.getZ()+0.5);
        if (distance>1024) { clear(worker); return; }
        if (distance>9) {
            worker.getNavigation().moveTo(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,0.6);
            return;
        }
        // Do not create item drops as well as ledger credit.
        var resource=kind==VillageDevelopmentData.Work.HARVEST_WOOD
                ? VillageDevelopmentData.Resource.WOOD : VillageDevelopmentData.Resource.STONE;
        if (data.stock(start,resource)>=100000) { clear(worker); return; }
        worker.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        // Replace the managed single-log tree with a sapling in the same operation.
        var replacement=kind==VillageDevelopmentData.Work.HARVEST_WOOD
                ? Blocks.OAK_SAPLING.defaultBlockState() : Blocks.AIR.defaultBlockState();
        if (level.setBlockAndUpdate(pos,replacement)) {
            data.deposit(start,resource,1);
            if (kind==VillageDevelopmentData.Work.MINE_STONE) VillageResourceAreas.get(level).revoke(pos);
        }
        clear(worker);
    }
    private static void clear(Villager worker) {
        worker.getPersistentData().remove(TARGET);
        worker.getPersistentData().remove(KIND);
    }
}
