package com.ourmagic.magic.village;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;

public final class VillageDefensivePosition {
    private VillageDefensivePosition() {}
    public static boolean elevated(PathfinderMob guard) {
        if (!(guard.level() instanceof ServerLevel level) || !guard.hasRestriction()
            || level.getRaidAt(guard.getRestrictCenter()) == null && level.getRaidAt(guard.blockPosition()) == null
            || guard.getY() < guard.getRestrictCenter().getY()+2 || !guard.onGround()) return false;
        var start=VillageGuardRoster.patrolSettlement(level,guard);
        if(start==null)return false;
        var floor=guard.blockPosition().below();
        for(var entry:VillageInfrastructureData.get(level).cells(start)){
            if(entry.getKey()!=floor.asLong() || !entry.getValue().kind().name().equals("WALL"))continue;
            return level.hasChunkAt(floor) && entry.getValue().kind().matches(level.getBlockState(floor))
                && level.getBlockState(floor).isFaceSturdy(level,floor,Direction.UP);
        }
        return false;
    }
}
