package com.ourmagic.runic;

import com.ourmagic.OurMagic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OurMagic.MOD_ID)
public final class RunicForgeEvents {
    private RunicForgeEvents() {}

    @SubscribeEvent
    public static void inspect(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND
                || !event.getEntity().isShiftKeyDown()
                || !event.getItemStack().isEmpty()
                || !event.getLevel().getBlockState(event.getPos()).is(Blocks.LODESTONE)) return;
        if (!(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof ServerPlayer player)) return;
        BlockPos core = event.getPos();
        RunicForgePattern.Validation result = RunicForgePattern.validate(level, core);
        if (!result.complete()) {
            player.sendSystemMessage(Component.literal("Rune Forge incomplete: "
                    + result.missing().size() + " missing or incorrect blocks, "
                    + result.unloaded().size() + " unloaded positions."));
            for (BlockPos pos : result.missing().stream().limit(8).toList()) {
                RunicForgePattern.Requirement cell = RunicForgePattern.tierOne().stream()
                        .filter(r -> core.offset(r.x(), r.y(), r.z()).equals(pos)).findFirst().orElseThrow();
                player.sendSystemMessage(Component.literal("  " + pos.toShortString() + ": ")
                        .append(cell.block().getName()));
                if (!level.isOutsideBuildHeight(pos)) {
                    level.sendParticles(ParticleTypes.SMOKE, pos.getX()+0.5, pos.getY()+0.5,
                            pos.getZ()+0.5, 4, 0.15, 0.15, 0.15, 0.01);
                }
            }
        } else {
            player.displayClientMessage(Component.literal("Tier I Rune Forge validated!"), true);
            RunicForgeAnimation.start(level, core);
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}
