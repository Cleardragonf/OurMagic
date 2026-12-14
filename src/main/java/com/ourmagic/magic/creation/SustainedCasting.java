package com.ourmagic.magic.creation;

import com.ourmagic.OurMagic;
import com.ourmagic.magic.SpellRegistry;
import com.ourmagic.magic.spell.runtime.MagicStatusEffects;
import com.ourmagic.magic.ward.WorldWards;
import com.ourmagic.mana.PlayerMana;
import com.ourmagic.network.ModNetwork;
import com.ourmagic.wand.WandData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Tick-driven casting lifecycle. Each successful mutation pays its own cost. */
@Mod.EventBusSubscriber(modid=OurMagic.MOD_ID)
public final class SustainedCasting {
    private static final Map<UUID, Job> JOBS = new HashMap<>();
    private SustainedCasting() {}
    private static final class Job {
        final ServerLevel level; final ItemStack tool; final CreationSpell spell; final List<BlockPos> blocks;
        Vec3 last; int cursor, changed, ticks, rank; boolean paying;
        Job(ServerPlayer p,ItemStack tool,CreationSpell spell,List<BlockPos> blocks,int rank) {
            level=p.serverLevel(); this.tool=tool; this.spell=spell; this.blocks=blocks; last=p.position(); this.rank=rank;
        }
    }
    public static boolean active(ServerPlayer p) { return JOBS.containsKey(p.getUUID()); }
    public static boolean start(ServerPlayer p,ItemStack tool,WandData data,CreationSpell spell) {
        if (active(p) || p.isSpectator() || !p.getAbilities().mayBuild) return false;
        if (spell.source().equals("magic") && !spell.permittedMagic() && !p.hasPermissions(2)) return false;
        Vec3 eye=p.getEyePosition();
        BlockHitResult hit=p.level().clip(new ClipContext(eye,eye.add(p.getLookAngle().scale(24)),ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,p));
        if(hit.getType()!=HitResult.Type.BLOCK) return false;
        Direction facing=spell.direction().equals("player_facing")?p.getDirection():Direction.byName(spell.direction());
        if(facing==null) return false;
        BlockPos anchor=spell.operation().equals("dig")?hit.getBlockPos():hit.getBlockPos().relative(hit.getDirection());
        List<BlockPos> blocks=geometry(spell,anchor,facing);
        int rank=Math.min(3,(data.activeSpellLevel()-1)/10+(data.wandLevel()-1)/10+(PlayerMana.get(p).magicLevel()-1)/10);
        JOBS.put(p.getUUID(),new Job(p,tool,spell,blocks,rank));
        p.displayClientMessage(Component.literal("Focus established • "+blocks.size()+" blocks"),true);
        return true;
    }
    public static List<BlockPos> geometry(CreationSpell s,BlockPos anchor,Direction facing) {
        int w=Math.abs(s.width()),h=Math.abs(s.height()),d=Math.abs(s.depth());
        Direction right=facing.getClockWise();
        List<BlockPos> result=new ArrayList<>();
        for(int y=0;y<h;y++) for(int z=0;z<d;z++) for(int x=0;x<w;x++){
            double nx=(2*x+1-w)/(double)w,ny=(2*y+1-h)/(double)h,nz=(2*z+1-d)/(double)d;
            if(s.shape().equals("sphere") && nx*nx+ny*ny+nz*nz>1 || s.shape().equals("cylinder") && nx*nx+nz*nz>1) continue;
            if(s.shape().equals("hollow") && x>0 && x<w-1 && y>0 && y<h-1 && z>0 && z<d-1) continue;
            int dx=x*Integer.signum(s.width()),dy=y*Integer.signum(s.height()),dz=z*Integer.signum(s.depth());
            result.add(anchor.relative(right,dx).above(dy).relative(facing,dz));
        }
        return List.copyOf(result);
    }
    public static void cancel(ServerPlayer p,String reason) {
        Job j=JOBS.remove(p.getUUID());
        if(j==null)return;
        if(p.getMainHandItem()==j.tool || p.getOffhandItem()==j.tool) {
            WandData data=WandData.read(j.tool);
            if(data.activeSpell().equals(j.spell.key())) {
                if(j.changed>0){data.addActiveSpellXp(j.changed);data.addWandXp(j.changed);PlayerMana.get(p).addMagicXp(Math.max(1,j.changed/4));}
                data.setCooldownUntil(p.level().getGameTime()+data.activeCooldownTicks());data.save(j.tool);
                p.getInventory().setChanged();ModNetwork.syncMana(p,PlayerMana.get(p));
            }
        }
        p.displayClientMessage(Component.literal(reason+" • "+j.changed+" blocks changed"),true);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p)cancel(p,"Logged out");}
    @SubscribeEvent public static void hurt(LivingHurtEvent e){if(e.getEntity() instanceof ServerPlayer p){Job j=JOBS.get(p.getUUID());if(j!=null&&!j.paying&&(j.rank<2||e.getAmount()>2))cancel(p,"Focus broken by damage");}}
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) {
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        Job j=JOBS.get(p.getUUID());if(j==null)return;
        if(!p.isAlive()||p.level()!=j.level||p.isSpectator()||!p.getAbilities().mayBuild||(p.getMainHandItem()!=j.tool&&p.getOffhandItem()!=j.tool)||!WandData.read(j.tool).activeSpell().equals(j.spell.key())||MagicStatusEffects.isSilenced(p)){cancel(p,"Focus broken");return;}
        int requested=switch(j.spell.movement()){case "slow"->1;case "walk"->2;case "free"->3;default->0;};
        int rank=Math.min(j.rank,requested==0?j.rank:requested);
        double limit=switch(rank){case 1->.10;case 2->.24;case 3->1.0;default->.025;};
        Vec3 delta=p.position().subtract(j.last);j.last=p.position();
        if(delta.lengthSqr()>limit*limit || rank<3&&Math.abs(delta.y)>.06){cancel(p,"Movement broke concentration");return;}
        if(++j.ticks%Math.max(1,20/j.spell.speed())!=0)return;
        if(WorldWards.isMagicSuppressedAt(j.level,p.blockPosition())){cancel(p,"Magic suppressed");return;}
        if(j.cursor>=j.blocks.size()){cancel(p,"Creation complete");return;}
        BlockPos pos=j.blocks.get(j.cursor++);
        ServerLevel level=j.level;
        if(!level.hasChunkAt(pos)||level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos)||!level.mayInteract(p,pos)||WorldWards.blocksCreation(level,pos,p)){cancel(p,"Protected or unavailable area");return;}
        BlockState old=level.getBlockState(pos);
        boolean dig=j.spell.operation().equals("dig");
        if(dig){
            if(old.isAir()||j.spell.block()!=null&&!old.is(j.spell.block())){progress(p,j);return;}
            if(old.hasBlockEntity()||old.getDestroySpeed(level,pos)<0||old.requiresCorrectToolForDrops()&&!p.getAbilities().instabuild){cancel(p,"Block requires a tool or is protected");return;}
            if(MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level,pos,old,p))){cancel(p,"Break denied");return;}
        }else{
            if(!old.isAir()){progress(p,j);return;}
            BlockState next=j.spell.block().defaultBlockState();
            if(next.hasBlockEntity()||!next.canSurvive(level,pos)||!level.getEntities(null,new AABB(pos)).isEmpty()){progress(p,j);return;}
            if(MinecraftForge.EVENT_BUS.post(new BlockEvent.EntityPlaceEvent(BlockSnapshot.create(level.dimension(),level,pos),level.getBlockState(pos.below()),p))){cancel(p,"Placement denied");return;}
        }
        ItemStack material=ItemStack.EMPTY;
        if(!dig&&j.spell.source().equals("inventory")&&!p.getAbilities().instabuild){
            for(int i=0;i<p.getInventory().getContainerSize();i++){ItemStack stack=p.getInventory().getItem(i);if(stack.is(j.spell.block().asItem())){material=stack;break;}}
            if(material.isEmpty()){cancel(p,"Out of materials");return;}
        }
        if(!pay(p,j)){cancel(p,"Out of casting resources");return;}
        boolean changed=dig?level.destroyBlock(pos,!p.getAbilities().instabuild,p):level.setBlockAndUpdate(pos,j.spell.block().defaultBlockState());
        if(changed){if(!material.isEmpty())material.shrink(1);j.changed++;level.sendParticles(ParticleTypes.ENCHANT,pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,8,.3,.3,.3,.02);p.getInventory().setChanged();}
        progress(p,j);
    }
    private static void progress(ServerPlayer p,Job j){p.displayClientMessage(Component.literal("Focused • "+j.cursor+"/"+j.blocks.size()+" • "+j.changed+" changed"),true);if(j.cursor>=j.blocks.size())cancel(p,"Creation complete");}
    private static boolean pay(ServerPlayer p,Job j){
        if(p.getAbilities().instabuild)return true;
        PlayerMana mana=PlayerMana.get(p);int cost=j.spell.manaCost();
        if(mana.spend(cost)){ModNetwork.syncMana(p,mana);return true;}
        for(String resource:j.spell.fallback().split(">")){
            switch(resource){
                case "health"->{if(p.getHealth()>cost*.5F+2){j.paying=true;p.setHealth(p.getHealth()-cost*.5F);j.paying=false;return true;}}
                case "hunger"->{if(p.getFoodData().getFoodLevel()>cost){p.getFoodData().setFoodLevel(p.getFoodData().getFoodLevel()-cost);return true;}}
                case "xp"->{if(p.totalExperience>=cost){p.giveExperiencePoints(-cost);return true;}}
            }
        }
        return false;
    }
}
