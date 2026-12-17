package com.ourmagic.runic;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The engraver is the study controller; engraving itself is a later transaction. */
public final class RuneEngraverBlock extends Block {
    public RuneEngraverBlock(Properties properties){super(properties);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,
            InteractionHand hand,BlockHitResult hit) {
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if(!level.isClientSide) {
            var result=RunicScriptoriumPattern.validate(level,pos);
            if(!result.complete())player.displayClientMessage(Component.literal("Standalone Rune Engraver | Optional Scriptorium: "+result.error()),false);
            else {
                var study=result.study();
                player.displayClientMessage(Component.literal("Runic Scriptorium | Tier "+study.tier()
                    +" | Workspace: "+study.volume()+" | Shelves: "+study.shelves()
                    +" | Books: "+study.occupied()+" | Magical texts: "+study.magical()),false);
            }
            {
                for(var kind:RunicAssembly.values()) {
                    var held=player.getMainHandItem();
                    if(held.is(com.ourmagic.registry.ModItems.RUNIC_EQUIPMENT.get(kind).get())&&kind.valid(held)) {
                        var stats=RunicEquipmentStats.of(kind,held);
                        player.displayClientMessage(Component.literal("Equipment rune capacity: "+stats.capacity()
                            +" | Conductivity: "+String.format(java.util.Locale.ROOT,"%.1f",stats.conductivity())),false);
                        break;
                    }
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
