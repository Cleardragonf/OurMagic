package com.ourmagic.block;
import com.ourmagic.block.entity.CookingPotEntity;
import com.ourmagic.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
public final class CookingPotBlock extends Block implements EntityBlock {
    public CookingPotBlock(Properties p){super(p);}
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Block.box(2,0,2,14,10,14);}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new CookingPotEntity(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide||t!=ModBlockEntities.COOKING_POT.get()?null:(w,p,st,e)->CookingPotEntity.tick(w,p,st,(CookingPotEntity)e);}
    private static void give(Player p,ItemStack s){if(!s.isEmpty()&&!p.getInventory().add(s))p.drop(s,false);}
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if(hand!=InteractionHand.MAIN_HAND||!(l.getBlockEntity(p) instanceof CookingPotEntity pot))return InteractionResult.PASS;
        if(!l.isClientSide){
            ItemStack held=player.getItemInHand(hand);
            if(held.is(com.ourmagic.registry.ModItems.WOODEN_SPOON.get())){
                boolean changed=pot.count()==0?pot.toggleExperiment():pot.stir();
                player.displayClientMessage(Component.translatable(changed?(pot.count()==0?(pot.experimental()?"message.ourmagic.experiment.on":"message.ourmagic.experiment.off"):"message.ourmagic.experiment.stirred"):"message.ourmagic.experiment.spoon_hint"),true);
            }
            else if(pot.experimental()){
                if(held.is(Items.BOWL)&&pot.canServeExperiment()&&l instanceof net.minecraft.server.level.ServerLevel server){
                    ItemStack result=pot.serveExperiment(server);if(!result.isEmpty()){if(!player.getAbilities().instabuild)held.shrink(1);give(player,result);}
                }else if(held.isEmpty()&&player.isShiftKeyDown()&&pot.experimentalHeat()==0)give(player,pot.removeInput());
                else if(!held.isEmpty()&&pot.insertExperiment(held,player.getUUID())){if(!player.getAbilities().instabuild)held.shrink(1);}
                else{
                    int heat=pot.experimentalHeat();
                    String key=pot.count()<3?"message.ourmagic.experiment.inputs":!pot.experimentValid()?"message.ourmagic.experiment.invalid":heat<com.ourmagic.cooking.ExperimentalCuisine.EARLY?"message.ourmagic.experiment.heating":heat<com.ourmagic.cooking.ExperimentalCuisine.IDEAL?"message.ourmagic.experiment.undercooked":heat<com.ourmagic.cooking.ExperimentalCuisine.BURNT?"message.ourmagic.experiment.ideal":"message.ourmagic.experiment.burnt";
                    player.displayClientMessage(Component.translatable(key,pot.count(),heat),true);
                }
            }
            else if(pot.saltBatch()){
                if(held.isEmpty()&&pot.saltReady())give(player,pot.collectSalt());
                else player.displayClientMessage(Component.literal("Salt extraction: "+pot.saltPercent()+"%"),true);
            }
            else if(held.is(com.ourmagic.registry.ModItems.SALTWATER_BUCKET.get())){
                if(pot.beginSalt()){
                    if(!player.getAbilities().instabuild)player.setItemInHand(hand,new ItemStack(Items.BUCKET));
                }else player.displayClientMessage(Component.literal("Empty the pot before extracting salt."),true);
            }
            else if(held.is(Items.BOWL)&&pot.portions()>0){
                ItemStack meal=pot.serve();
                if(!player.getAbilities().instabuild)held.shrink(1);
                give(player,meal);
                l.playSound(null,p,net.minecraft.sounds.SoundEvents.BOTTLE_FILL,net.minecraft.sounds.SoundSource.BLOCKS,0.7F,0.9F);
                if(l instanceof net.minecraft.server.level.ServerLevel server)
                    server.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH,p.getX()+.5,p.getY()+.64,p.getZ()+.5,5,.12,.03,.12,.02);
            }
            else if(pot.portions()>0 && com.ourmagic.cooking.MealSeasoning.fromIngredient(held)!=null){
                int cost=pot.portions();
                if((player.getAbilities().instabuild||held.getCount()>=cost)&&pot.season(com.ourmagic.cooking.MealSeasoning.fromIngredient(held))){
                    if(!player.getAbilities().instabuild)held.shrink(cost);
                    l.playSound(null,p,net.minecraft.sounds.SoundEvents.GRASS_BREAK,net.minecraft.sounds.SoundSource.BLOCKS,.45F,1.4F);
                    if(l instanceof net.minecraft.server.level.ServerLevel server)
                        server.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,p.getX()+.5,p.getY()+.65,p.getZ()+.5,4,.16,.05,.16,.01);
                    player.displayClientMessage(Component.translatable("message.ourmagic.pot.seasoned"),true);
                }else player.displayClientMessage(Component.translatable("message.ourmagic.pot.season_rejected",cost),true);
            }
            else if(held.isEmpty()&&player.isShiftKeyDown())give(player,pot.removeInput());
            else if(!held.isEmpty()&&!held.is(Items.BOWL)&&pot.insert(held)){pot.claimChef(player.getUUID());if(!player.getAbilities().instabuild)held.shrink(1);}
            else player.displayClientMessage(Component.translatable("message.ourmagic.pot.status",pot.count(),pot.percent(),pot.portions()),true);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void animateTick(BlockState state,Level level,BlockPos pos,net.minecraft.util.RandomSource random){
        if(level.getBlockEntity(pos) instanceof CookingPotEntity finished && finished.portions()>0 && random.nextInt(8)==0){
            ItemStack meal=finished.displayMeal();
            net.minecraft.core.particles.ParticleOptions particle=null;
            if(meal.is(com.ourmagic.registry.ModItems.EMBER_BROTH.get()))particle=net.minecraft.core.particles.ParticleTypes.SMALL_FLAME;
            else if(meal.is(com.ourmagic.registry.ModItems.VERDANT_STEW.get()))particle=net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER;
            else if(meal.is(com.ourmagic.registry.ModItems.TIDAL_CHOWDER.get()))particle=net.minecraft.core.particles.ParticleTypes.BUBBLE_POP;
            else if(com.ourmagic.cooking.MealSeasoning.read(meal)!=null)particle=net.minecraft.core.particles.ParticleTypes.COMPOSTER;
            if(particle!=null)level.addParticle(particle,pos.getX()+.35+random.nextDouble()*.3,pos.getY()+.65,pos.getZ()+.35+random.nextDouble()*.3,0,.025,0);
        }
        if(level.getBlockEntity(pos) instanceof CookingPotEntity pot && ((pot.count()==3 && pot.portions()==0)||(pot.saltBatch()&&!pot.saltReady())) && com.ourmagic.cooking.CookingHeat.isHeated(level,pos)){
            if(random.nextInt(3)==0)level.addParticle(net.minecraft.core.particles.ParticleTypes.CLOUD,pos.getX()+.35+random.nextDouble()*.3,pos.getY()+.65,pos.getZ()+.35+random.nextDouble()*.3,0,.025,0);
            if(random.nextInt(5)==0)level.addParticle(net.minecraft.core.particles.ParticleTypes.BUBBLE_POP,pos.getX()+.33+random.nextDouble()*.34,pos.getY()+.49,pos.getZ()+.33+random.nextDouble()*.34,0,.018,0);
            if(random.nextInt(30)==0)level.playLocalSound(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,net.minecraft.sounds.SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT,net.minecraft.sounds.SoundSource.BLOCKS,.25F,1.2F,false);
        }
    }
    @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState replacement,boolean moving){
        if(!s.is(replacement.getBlock())&&!l.isClientSide&&l.getBlockEntity(p) instanceof CookingPotEntity pot){
            if(pot.saltReady())Block.popResource(l,p,pot.collectSalt());
            pot.discardHeatedExperiment();
            while(pot.count()>0)Block.popResource(l,p,pot.removeInput());
            // Unserved meals are lost on breaking; no free serving bowls.
        }
        super.onRemove(s,l,p,replacement,moving);
    }
}
