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
        final Direction face; Vec3 last; int cursor, changed, ticks, rank; boolean paying;
        Job(ServerPlayer p,ItemStack tool,CreationSpell spell,List<BlockPos> blocks,int rank) {
            level=p.serverLevel(); this.tool=tool; this.spell=spell; this.blocks=blocks; last=p.position(); this.rank=rank; Vec3 eye=p.getEyePosition(); face=p.level().clip(new ClipContext(eye,eye.add(p.getLookAngle().scale(CreationGeometry.TARGET_RANGE)),ClipContext.Block.OUTLINE,ClipContext.Fluid.ANY,p)).getDirection();
        }
    }
    public static boolean active(ServerPlayer p) { return JOBS.containsKey(p.getUUID()); }
    public static boolean start(ServerPlayer p,ItemStack tool,WandData data,CreationSpell spell) {
        if (active(p) || p.isSpectator() || !p.getAbilities().mayBuild) return false;
        if (spell.block()!=null&&CreationBlocks.forbidden(spell.block())) return false;
        if (!spell.operation().equals("dig") && spell.source().equals("magic") && !spell.permittedMagic() && !p.hasPermissions(2)) return false;
        List<BlockPos> blocks=CreationGeometry.target(p,spell,1.0F);
        if(blocks.isEmpty()) return false;
        int rank=Math.min(3,(data.activeSpellLevel()-1)/10+(data.wandLevel()-1)/10+(PlayerMana.get(p).magicLevel()-1)/10);
        JOBS.put(p.getUUID(),new Job(p,tool,spell,blocks,rank));
        p.displayClientMessage(Component.literal("Focus established • "+blocks.size()+" blocks"),true);
        return true;
    }
    public static List<BlockPos> geometry(CreationSpell s,BlockPos anchor,Direction facing) {
        return CreationGeometry.geometry(s,anchor,facing);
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
        ItemStack material=ItemStack.EMPTY;
        ItemStack harvest=ItemStack.EMPTY;
        boolean liquidDig=dig&&CreationBlocks.liquid(old.getBlock());
        boolean liquidPlace=!dig&&CreationBlocks.liquid(j.spell.block());
        List<CreationBlocks.Cell> plan=List.of();
        List<BlockPos> affected=List.of(pos);
        if(dig){
            if(old.isAir()||j.spell.block()!=null&&!old.is(j.spell.block())){progress(p,j);return;}
            if(!CreationBlocks.safeEntity(old)||old.getDestroySpeed(level,pos)<0){cancel(p,"Protected block");return;}
            if(liquidDig){
                if(!CreationBlocks.sourceLiquid(old)){progress(p,j);return;}
                if(!p.getAbilities().instabuild){
                    material=findMaterial(p,net.minecraft.world.item.Items.BUCKET);
                    if(material.isEmpty()){cancel(p,"Empty bucket required");return;}
                }
            }else harvest=CreationBlocks.harvestTool(p,old);
            if(!liquidDig&&old.requiresCorrectToolForDrops()&&harvest.isEmpty()&&!p.getAbilities().instabuild){cancel(p,"Suitable harvesting tool required in inventory");return;}
            affected=CreationBlocks.breakCells(level,pos,old);
        }else{
            if(!old.isAir()){progress(p,j);return;}
            plan=CreationBlocks.placement(level,p,pos,j.spell.block(),j.face);
            if(plan.isEmpty()||plan.stream().anyMatch(c->!CreationBlocks.safeEntity(c.state()))){progress(p,j);return;}
            affected=plan.stream().map(CreationBlocks.Cell::pos).toList();
            if(j.spell.source().equals("inventory")&&!p.getAbilities().instabuild){
                for(int i=0;i<p.getInventory().getContainerSize();i++){ItemStack stack=p.getInventory().getItem(i);if(stack.is(CreationBlocks.materialItem(j.spell.block()))){material=stack;break;}}
                if(material.isEmpty()){cancel(p,"Out of materials");return;}
            }
        }
        for(BlockPos cell:affected){
            if(!level.hasChunkAt(cell)||level.isOutsideBuildHeight(cell)||!level.getWorldBorder().isWithinBounds(cell)||!level.mayInteract(p,cell)||(!cell.equals(pos)&&WorldWards.blocksCreation(level,cell,p))){cancel(p,"Protected or unavailable area");return;}
        }
        int breakXp=0;
        if(dig){
            for(BlockPos cell:affected){
                var event=new BlockEvent.BreakEvent(level,cell,level.getBlockState(cell),p);
                if(MinecraftForge.EVENT_BUS.post(event)){cancel(p,"Break denied");return;}
                if(cell.equals(pos))breakXp=event.getExpToDrop();
            }
        }else{
            for(CreationBlocks.Cell cell:plan)if(MinecraftForge.EVENT_BUS.post(new BlockEvent.EntityPlaceEvent(BlockSnapshot.create(level.dimension(),level,cell.pos()),level.getBlockState(cell.pos().relative(j.face.getOpposite())),p))){cancel(p,"Placement denied");return;}
        }
        if(!pay(p,j)){cancel(p,"Out of casting resources");return;}
        boolean changed;
        if(liquidDig){
            var pickup=(net.minecraft.world.level.block.BucketPickup)old.getBlock();
            ItemStack filled=pickup.pickupBlock(level,pos,old);
            changed=!filled.isEmpty();
            if(changed&&!p.getAbilities().instabuild){
                material.shrink(1);material=ItemStack.EMPTY;
                giveOrDrop(p,filled);
            }
        }else if(dig){
            var entity=level.getBlockEntity(pos);
            // Normalize the loot source for upper door/plant halves and bed feet.
            BlockPos lootPos=pos;
            if(old.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF)&&old.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF)==net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER&&affected.contains(pos.below()))lootPos=pos.below();
            if(old.getBlock() instanceof net.minecraft.world.level.block.BedBlock&&old.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.BED_PART)==net.minecraft.world.level.block.state.properties.BedPart.FOOT){
                BlockPos head=pos.relative(old.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING));
                if(affected.contains(head))lootPos=head;
            }
            BlockState lootState=level.getBlockState(lootPos);
            var drops=p.getAbilities().instabuild?List.<ItemStack>of():net.minecraft.world.level.block.Block.getDrops(lootState,level,lootPos,level.getBlockEntity(lootPos),p,harvest);
            // Vanilla removal callbacks spill container contents and update neighbors.
            changed=level.destroyBlock(pos,false,p);
            if(changed){
                for(BlockPos cell:affected)if(!cell.equals(pos)&&level.getBlockState(cell).is(old.getBlock()))level.destroyBlock(cell,false,p);
                for(ItemStack drop:drops)net.minecraft.world.level.block.Block.popResource(level,pos,drop);
                if(!p.getAbilities().instabuild){
                    if(breakXp>0)net.minecraft.world.entity.ExperienceOrb.award(level,Vec3.atCenterOf(pos),breakXp);
                    if(!harvest.isEmpty())harvest.hurtAndBreak(1,p,player->{});
                }
            }
        }else{
            changed=true;
            // Write both halves before notifying neighbors, so doors and beds remain intact.
            for(CreationBlocks.Cell cell:plan)changed &= level.setBlock(cell.pos(),cell.state(),2|16);
            if(changed){
                for(CreationBlocks.Cell cell:plan){
                    level.updateNeighborsAt(cell.pos(),cell.state().getBlock());
                    level.updateNeighbourForOutputSignal(cell.pos(),cell.state().getBlock());
                }
            }
        }
        if(changed){if(!material.isEmpty()){
            material.shrink(1);
            if(liquidPlace)giveOrDrop(p,new ItemStack(net.minecraft.world.item.Items.BUCKET));
        }j.changed++;level.sendParticles(ParticleTypes.ENCHANT,pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,8,.3,.3,.3,.02);p.getInventory().setChanged();}
        progress(p,j);
    }
    private static ItemStack findMaterial(ServerPlayer p,net.minecraft.world.item.Item item){
        for(int i=0;i<p.getInventory().getContainerSize();i++){
            ItemStack stack=p.getInventory().getItem(i);if(stack.is(item))return stack;
        }
        return ItemStack.EMPTY;
    }
    private static void giveOrDrop(ServerPlayer p,ItemStack stack){
        if(!p.getInventory().add(stack))p.drop(stack,false);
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
