package com.ourmagic.runic;

import com.ourmagic.OurMagic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = OurMagic.MOD_ID)
public final class RunicForgeAnimation {
    private static final int DURATION = 80;
    private static final Map<ServerLevel, Map<BlockPos, Integer>> ACTIVE = new HashMap<>();
    private RunicForgeAnimation() {}

    public static void start(ServerLevel level, BlockPos core) {
        Map<BlockPos, Integer> jobs = ACTIVE.computeIfAbsent(level, key -> new HashMap<>());
        if (jobs.size() < 32) jobs.putIfAbsent(core.immutable(), 0);
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        Map<BlockPos, Integer> jobs = ACTIVE.get(level);
        if (jobs == null) return;
        var it = jobs.entrySet().iterator();
        while (it.hasNext()) {
            var job = it.next();
            BlockPos core = job.getKey();
            int age = job.getValue();
            var validation = RunicForgePattern.validate(level, core);
            if (!validation.complete()) {
                it.remove();
                continue;
            }
            var chamber = validation.chamber();
            double cx = (chamber.min().getX()+chamber.max().getX()+1)/2.0, cy = chamber.min().getY()+0.6, cz = (chamber.min().getZ()+chamber.max().getZ()+1)/2.0;
            if (age < 60) {
                double progress = age / 60.0;
                for (int x : new int[]{-2,2}) for (int z : new int[]{-2,2}) {
                    double px = cx + x*chamber.width()/4.0*(1-progress), pz = cz + z*chamber.depth()/4.0*(1-progress);
                    double py = cy + 1.5*(1-progress) + Math.sin(age*0.18)*0.2;
                    level.sendParticles(ParticleTypes.ENCHANT, px, py, pz, 2, .08,.08,.08,0);
                    level.sendParticles(ParticleTypes.END_ROD, px, py, pz, 1,0,0,0,0);
                }
                for (int i=0;i<8;i++) {
                    double a = i*Math.PI/4 + age*0.12;
                    double radius = 0.6 + 0.8*(1-progress);
                    level.sendParticles(ParticleTypes.WITCH, cx+Math.cos(a)*radius,
                            cy+0.2+Math.sin(a*2)*0.15, cz+Math.sin(a)*radius,1,0,0,0,0);
                }
            } else if (age == 60) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER,cx,cy,cz,32,.7,.5,.7,.05);
                level.sendParticles(ParticleTypes.END_ROD,cx,cy,cz,24,.4,.5,.4,.08);
            } else {
                level.sendParticles(ParticleTypes.END_ROD,cx,cy,cz,2,.15,.2,.15,.01);
            }
            if (age+1 >= DURATION) it.remove(); else job.setValue(age+1);
        }
        if (jobs.isEmpty()) ACTIVE.remove(level);
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) ACTIVE.remove(level);
    }
}
