package com.ourmagic.runic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
public final class RunicLoomBlock extends Block {
    public RunicLoomBlock(Properties p){super(p);}
    private record Infusion(RunicSoftMaterial base,Item catalyst,RunicSoftMaterial result){}
    private static Infusion[] recipes(){return new Infusion[]{
        new Infusion(RunicSoftMaterial.POLAR_BEAR_FUR,Items.BLUE_ICE,RunicSoftMaterial.FROSTWEAVE),
        new Infusion(RunicSoftMaterial.STRIDER_HIDE,Items.BLAZE_POWDER,RunicSoftMaterial.EMBERWEAVE),
        new Infusion(RunicSoftMaterial.SPIDER_SILK,Items.COPPER_INGOT,RunicSoftMaterial.STORMSILK),
        new Infusion(RunicSoftMaterial.PHANTOM_MEMBRANE,Items.OBSIDIAN,RunicSoftMaterial.VOIDCLOTH),
        new Infusion(RunicSoftMaterial.SPIDER_SILK,Items.AMETHYST_SHARD,RunicSoftMaterial.ARCANESILK),
        new Infusion(RunicSoftMaterial.RABBIT_FUR,Items.GHAST_TEAR,RunicSoftMaterial.LIFEWOVEN),
        new Infusion(RunicSoftMaterial.GOAT_HIDE,Items.DEEPSLATE,RunicSoftMaterial.STONEHIDE),
        new Infusion(RunicSoftMaterial.SPIDER_SILK,Items.PRISMARINE_SHARD,RunicSoftMaterial.TIDEWEAVE),
        new Infusion(RunicSoftMaterial.COWHIDE,Items.ENDER_PEARL,RunicSoftMaterial.ENDERHIDE)};}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit){
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if(!(level instanceof ServerLevel server))return InteractionResult.SUCCESS;
        ItemStack held=p.getMainHandItem(),off=p.getOffhandItem();
        RunicSoftMaterial result=null;boolean infusing=false;
        for(var recipe:recipes())if(RunicSoftMaterial.read(held)==recipe.base&&off.is(recipe.catalyst)){result=recipe.result;infusing=true;break;}
        if(result==null)result=RunicSoftMaterial.raw(held);
        if(result==null){p.displayClientMessage(Component.literal("Hold raw hide/fiber, or processed fabric with infusion catalyst in offhand."),true);return InteractionResult.CONSUME;}
        held.shrink(1);if(infusing)off.shrink(1);
        var output=result.create();if(!p.getInventory().add(output))p.drop(output,false);
        server.sendParticles(ParticleTypes.ENCHANT,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,18,.35,.2,.35,.05);
        p.displayClientMessage(Component.literal("Produced ").append(result.create().getHoverName()),true);
        return InteractionResult.CONSUME;
    }
}
