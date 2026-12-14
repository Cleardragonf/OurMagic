package com.ourmagic.item;

import com.ourmagic.magic.ritual.RitualDesign;
import com.ourmagic.magic.ritual.WorldRituals;
import com.ourmagic.magic.ritual.RitualLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import java.util.List;

public class RunicChalkItem extends Item {
    private static final String DESIGN = "RitualDesign";
    public RunicChalkItem(Properties properties) { super(properties); }
    public static RitualDesign selected(ItemStack stack) {
        return RitualDesign.read(stack.hasTag() ? stack.getTag().getString(DESIGN) : "");
    }
    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null) return InteractionResult.PASS;
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.PASS;
        ItemStack chalk = context.getItemInHand();
        RitualDesign design = selected(chalk);
        if (player.isShiftKeyDown()) {
            design = design.next();
            chalk.getOrCreateTag().putString(DESIGN, design.name());
            player.displayClientMessage(Component.literal("Ritual: " + design.label), true);
            return InteractionResult.CONSUME;
        }
        if (context.getClickedFace() != Direction.UP) {
            player.displayClientMessage(Component.literal("Select the top of a dry, flat floor."), true);
            return InteractionResult.CONSUME;
        }
        BlockPos center = context.getClickedPos().above();
        RitualLayout layout = design.layout();
        for (int x = -layout.radius(); x <= layout.radius(); x++) {
            for (int z = -layout.radius(); z <= layout.radius(); z++) {
                if (x*x + z*z > layout.radius()*layout.radius()) continue;
                BlockPos pos = center.offset(x, 0, z);
                if (!level.hasChunkAt(pos) || !level.isInWorldBounds(pos)
                        || !level.getBlockState(pos).isAir()
                        || !level.getBlockState(pos.above()).isAir()
                        || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                        || !level.getFluidState(pos).isEmpty() || !level.getFluidState(pos.below()).isEmpty()
                        || level.isRainingAt(pos)) {
                    player.displayClientMessage(Component.literal("Ritual needs a clear, dry, level floor."), true);
                    return InteractionResult.CONSUME;
                }
            }
        }
        if (WorldRituals.confirmOrPreview(level, player, center, design, context.getHand())) return InteractionResult.CONSUME;
        // First click previews; second click confirms.
        for (List<RitualLayout.Point> stroke : layout.strokes()) {
            for (int i = 1; i < stroke.size(); i++) {
                RitualLayout.Point a = stroke.get(i-1), b = stroke.get(i);
                int steps = Math.max(1, (int)Math.ceil(Math.hypot(b.x()-a.x(), b.z()-a.z()) / 0.25));
                for (int s = 0; s < steps; s++) {
                    double t = (double)s / steps;
                    level.sendParticles(ParticleTypes.END_ROD, center.getX()+0.5+a.x()+(b.x()-a.x())*t,
                            center.getY()+0.04, center.getZ()+0.5+a.z()+(b.z()-a.z())*t, 1, 0, 0, 0, 0);
                }
            }
        }
        player.displayClientMessage(Component.literal(design.label + " preview — click again to inscribe."), true);
        return InteractionResult.CONSUME;
    }
    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Design: " + selected(stack).label));
        tooltip.add(Component.literal("Sneak + right-click floor: cycle design"));
        tooltip.add(Component.literal("Right-click floor: preview; click again to inscribe"));
    }
}
