package com.ourmagic.magic.village;

import com.ourmagic.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

@Mod.EventBusSubscriber(modid = "ourmagic")
public final class VillageGuardRoster extends SavedData {
    private static final String ID = "ourmagic_village_guard_roster";
    private static final String HOME = "OurMagicBarracks";
    private static final String SLOT = "OurMagicGuardSlot";
    private final Map<Long, Barracks> barracks = new HashMap<>();
    private static final class Barracks {
        final UUID[] guards = new UUID[4];
        final long[] ready = new long[4];
        Long settlement;
        long lastThreat = -1200;
        String alert = "peaceful";
    }
    public static VillageGuardRoster get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VillageGuardRoster::load, VillageGuardRoster::new, ID);
    }
    public static void register(ServerLevel level, BlockPos origin) {
        VillageGuardRoster roster = get(level);
        if (roster.barracks.putIfAbsent(origin.asLong(), new Barracks()) == null) roster.setDirty();
    }
    public static void registerManaged(ServerLevel l,net.minecraft.world.level.ChunkPos start,BlockPos origin){
        var roster=get(l);var b=roster.barracks.computeIfAbsent(origin.asLong(),k->new Barracks());if(b.settlement==null||b.settlement!=start.toLong()){b.settlement=start.toLong();roster.setDirty();}
    }
    static int count(ServerLevel l,net.minecraft.world.level.ChunkPos start){
        return (int)get(l).barracks.entrySet().stream().filter(e->belongs(e.getKey(),e.getValue(),start)).count();
    }
    static boolean recruitmentDemand(ServerLevel l,net.minecraft.world.level.ChunkPos start){
        var r=get(l);var d=VillageDevelopmentData.get(l);
        if(r.filled(start)>=d.desiredGuardCapacity(start))return false;
        return r.barracks.values().stream().anyMatch(b->b.settlement!=null&&b.settlement==start.toLong()
            &&java.util.stream.IntStream.range(0,4).anyMatch(i->b.guards[i]==null&&l.getGameTime()>=b.ready[i]));
    }
    private static boolean belongs(long packed,Barracks b,net.minecraft.world.level.ChunkPos start){
        if(b.settlement!=null)return b.settlement==start.toLong();
        BlockPos p=BlockPos.of(packed);
        return Math.abs(p.getX()-start.getMinBlockX()-8)<=48&&Math.abs(p.getZ()-start.getMinBlockZ()-8)<=48;
    }
    private int filled(net.minecraft.world.level.ChunkPos start){
        return barracks.entrySet().stream().filter(e->belongs(e.getKey(),e.getValue(),start))
            .mapToInt(e->(int)Arrays.stream(e.getValue().guards).filter(Objects::nonNull).count()).sum();
    }
    public static net.minecraft.world.level.ChunkPos patrolSettlement(ServerLevel level,PathfinderMob mob){
        if(!mob.getPersistentData().contains(HOME))return null;
        long home=mob.getPersistentData().getLong(HOME);var b=get(level).barracks.get(home);
        if(b==null)return null;
        if(b.settlement!=null)return new net.minecraft.world.level.ChunkPos(b.settlement);
        var d=VillageDevelopmentData.get(level);
        for(long key:d.settlementKeys()){var start=new net.minecraft.world.level.ChunkPos(key);if(belongs(home,b,start))return start;}
        return null;
    }
    private static VillageGuardRoster load(CompoundTag tag) {
        VillageGuardRoster roster = new VillageGuardRoster();
        for (Tag raw : tag.getList("Barracks", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            Barracks b = new Barracks();
            if(entry.contains("Settlement"))b.settlement=entry.getLong("Settlement");
            for (int i=0;i<4;i++) {
                if (entry.hasUUID("Guard"+i)) b.guards[i]=entry.getUUID("Guard"+i);
                b.ready[i]=entry.getLong("Ready"+i);
            }
            if (entry.contains("LastThreat")) b.lastThreat = entry.getLong("LastThreat");
            roster.barracks.put(entry.getLong("Origin"), b);
        }
        return roster;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        barracks.forEach((pos,b)->{
            CompoundTag entry=new CompoundTag();
            entry.putLong("Origin",pos);
            if(b.settlement!=null)entry.putLong("Settlement",b.settlement);
            entry.putLong("LastThreat",b.lastThreat);
            var data=VillageDevelopmentData.get(level);
            var start=b.settlement==null?null:new net.minecraft.world.level.ChunkPos(b.settlement);
            if(start!=null&&(!data.contains(start)||roster.filled(start)>=data.desiredGuardCapacity(start)
                ||level.getRaidAt(center)!=null||!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)))return;
            for(int i=0;i<4;i++){
                if(b.guards[i]!=null) entry.putUUID("Guard"+i,b.guards[i]);
                entry.putLong("Ready"+i,b.ready[i]);
            }
            list.add(entry);
        });
        tag.put("Barracks",list);
        return tag;
    }
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || !(event.level instanceof ServerLevel level)
                || level.getGameTime()%100!=0) return;
        VillageGuardRoster roster=get(level);
        roster.barracks.forEach((packed,b)->{
            BlockPos origin=BlockPos.of(packed);
            BlockPos center=origin.offset(5,0,3);
            if(!level.hasChunkAt(center) || !level.hasChunkAt(origin.offset(2,0,5))) return;
            if(!level.getBlockState(origin.offset(2,0,5)).is(net.minecraft.world.level.block.Blocks.GRINDSTONE)) return;
            if(b.settlement==null&&level.getNearestPlayer(center.getX()+0.5,center.getY(),center.getZ()+0.5,48,false)==null) return;
            coordinateDefense(level, center, b, roster);
            for (UUID id : b.guards) {
                if (id == null || !(level.getEntity(id) instanceof PathfinderMob guard) || !guard.isAlive()) continue;
                if (!guard.getPersistentData().contains(HOME) || guard.getPersistentData().getLong(HOME) != packed) continue;
                int cost = 0;
                if (guard instanceof com.ourmagic.entity.SpellwardenEntity w && w.needsVillageMana()) cost = 25;
                else if (guard instanceof com.ourmagic.entity.RunicGolemEntity && guard.getHealth() <= guard.getMaxHealth()-2) cost = 40;
                else if ((guard instanceof com.ourmagic.entity.RunicSentinelEntity)
                        && guard.getTarget() != null && !guard.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST)) cost = 30;
                if (cost == 0 || !com.ourmagic.magic.ward.WorldWards.supplyVillageGuardian(level, center, guard.blockPosition(), cost)) continue;
                if (guard instanceof com.ourmagic.entity.SpellwardenEntity w) w.restoreVillageMana();
                else if (guard instanceof com.ourmagic.entity.RunicGolemEntity) guard.heal(2);
                else guard.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 100, 0));
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT, guard.getX(), guard.getY()+1, guard.getZ(), 8, 0.4, 0.5, 0.4, 0.05);
            }
            for(int i=0;i<4;i++){
                if(b.guards[i]!=null || level.getGameTime()<b.ready[i]) continue;
                EntityType<? extends PathfinderMob> type=switch(i){
                    case 0 -> ModEntities.RUNIC_SENTINEL.get();
                    case 1 -> ModEntities.SPELLWARDEN.get();
                    case 2 -> ModEntities.ARCANE_RANGER.get();
                    default -> ModEntities.RUNIC_GOLEM.get();
                };
                BlockPos spawn=origin.offset(3+i,0,3);
                if(!level.hasChunkAt(spawn)) continue;
                PathfinderMob mob=type.create(level);
                if(mob==null) continue;
                mob.moveTo(spawn.getX()+0.5,spawn.getY(),spawn.getZ()+0.5,0,0);
                if(!level.noCollision(mob) || !level.getEntities(mob,mob.getBoundingBox()).isEmpty()) continue;
                mob.finalizeSpawn(level,level.getCurrentDifficultyAt(spawn),MobSpawnType.STRUCTURE,null,null);
                mob.restrictTo(center,24);
                mob.getPersistentData().putLong(HOME,packed);
                mob.getPersistentData().putInt(SLOT,i);
                if(start!=null&&!data.consume(start,4,8))break;
                if(level.addFreshEntity(mob)){
                    b.guards[i]=mob.getUUID();
                    roster.setDirty();
                }else if(start!=null){data.deposit(start,VillageDevelopmentData.Resource.WOOD,4);data.deposit(start,VillageDevelopmentData.Resource.STONE,8);}
                break;
            }
        });
    }
    private static void coordinateDefense(ServerLevel level, BlockPos center, Barracks b, VillageGuardRoster roster) {
        var threats = level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class,
                new AABB(center).inflate(24, 8, 24), e -> e.isAlive()
                        && e.distanceToSqr(center.getX()+0.5, center.getY()+0.5, center.getZ()+0.5) <= 576);
        long now = level.getGameTime();
        boolean raid = level.getRaidAt(center) != null;
        if (!threats.isEmpty() || raid) {
            b.lastThreat = now;
            roster.setDirty();
        }
        String state = !threats.isEmpty() ? "defense" : raid ? "alert"
                : now-b.lastThreat < 600 ? "recovery" : "peaceful";
        b.alert = state;
        var villagers = level.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class,
                new AABB(center).inflate(24,8,24), LivingEntity::isAlive);
        for (UUID id : b.guards) {
            if (id == null || !(level.getEntity(id) instanceof PathfinderMob guard) || !guard.isAlive()) continue;
            guard.getPersistentData().putString("OurMagicAlert", state);
            if (threats.isEmpty()) continue;
            var target = threats.stream().filter(e -> guard.canAttack(e) && guard.hasLineOfSight(e))
                    .min(Comparator.comparingDouble(e -> {
                        double distance = guard.distanceToSqr(e);
                        if (guard instanceof com.ourmagic.entity.RunicGolemEntity)
                            return e.distanceToSqr(center.getX()+0.5,center.getY()+0.5,center.getZ()+0.5);
                        if (guard instanceof com.ourmagic.entity.RunicSentinelEntity)
                            return villagers.stream().mapToDouble(v -> v.distanceToSqr(e)).min().orElse(distance);
                        if (guard instanceof com.ourmagic.entity.ArcaneRangerEntity)
                            return (e instanceof net.minecraft.world.entity.monster.Creeper ? -1000 : 0) + distance;
                        return distance;
                    })).orElse(null);
            if (target != null) guard.setTarget(target);
        }
    }

    /** A guard removed via /kill-free discard, command cleanup or mod removal
     * should not permanently occupy its roster slot. Chunk unload is ignored. */
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity entity = event.getEntity();
        if (entity.getRemovalReason() != Entity.RemovalReason.DISCARDED) return;
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(HOME) || !data.contains(SLOT)) return;
        VillageGuardRoster roster = get(level);
        Barracks b = roster.barracks.get(data.getLong(HOME));
        int slot = data.getInt(SLOT);
        if (b == null || slot < 0 || slot >= 4 || !entity.getUUID().equals(b.guards[slot])) return;
        b.guards[slot] = null;
        b.ready[slot] = level.getGameTime() + 24000;
        roster.setDirty();
    }
    @SubscribeEvent public static void death(LivingDeathEvent event) {
        if(!(event.getEntity().level() instanceof ServerLevel level)) return;
        CompoundTag data=event.getEntity().getPersistentData();
        if(!data.contains(HOME)||!data.contains(SLOT)) return;
        VillageGuardRoster roster=get(level);
        Barracks b=roster.barracks.get(data.getLong(HOME));
        int slot=data.getInt(SLOT);
        if(b==null||slot<0||slot>=4||!event.getEntity().getUUID().equals(b.guards[slot])) return;
        b.guards[slot]=null;
        b.ready[slot]=level.getGameTime()+24000;
        roster.setDirty();
    }
}
